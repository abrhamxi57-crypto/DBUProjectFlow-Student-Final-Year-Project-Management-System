package com.university.supervision.service;

import com.university.supervision.dto.WorkflowDtos.MeetingDto;
import com.university.supervision.entity.*;
import com.university.supervision.enums.AttendanceStatus;
import com.university.supervision.enums.MeetingStatus;
import com.university.supervision.enums.NotificationCategory;
import com.university.supervision.exception.BusinessException;
import com.university.supervision.exception.ResourceNotFoundException;
import com.university.supervision.exception.UnauthorizedAccessException;
import com.university.supervision.mapper.DtoMapper;
import com.university.supervision.repository.*;
import com.university.supervision.util.AcademicCalculationUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@Service
public class MeetingService {

    private final SupervisionMeetingRepository meetingRepository;
    private final MeetingAttendanceRepository attendanceRepository;
    private final ProjectRepository projectRepository;
    private final TeamMembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final SystemSettingService settingService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final DtoMapper dtoMapper;

    public MeetingService(SupervisionMeetingRepository meetingRepository,
                          MeetingAttendanceRepository attendanceRepository,
                          ProjectRepository projectRepository,
                          TeamMembershipRepository membershipRepository,
                          UserRepository userRepository,
                          SystemSettingService settingService,
                          NotificationService notificationService,
                          AuditLogService auditLogService,
                          DtoMapper dtoMapper) {
        this.meetingRepository = meetingRepository;
        this.attendanceRepository = attendanceRepository;
        this.projectRepository = projectRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.settingService = settingService;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.dtoMapper = dtoMapper;
    }

    @Transactional(readOnly = true)
    public List<MeetingDto> getProjectMeetings(Long projectId) {
        return meetingRepository.findByProjectIdOrderByMeetingDateDescStartTimeDesc(projectId)
                .stream()
                .map(m -> dtoMapper.toMeetingDto(m, attendanceRepository.findByMeetingId(m.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MeetingDto> getAdvisorMeetings(Long advisorId) {
        return meetingRepository.findByAdvisorIdOrderByMeetingDateDescStartTimeDesc(advisorId)
                .stream()
                .map(m -> dtoMapper.toMeetingDto(m, attendanceRepository.findByMeetingId(m.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MeetingDto> getDepartmentMeetings(Long departmentId) {
        return meetingRepository.findByProjectDepartmentIdOrderByMeetingDateDescStartTimeDesc(departmentId)
                .stream()
                .map(m -> dtoMapper.toMeetingDto(m, attendanceRepository.findByMeetingId(m.getId())))
                .toList();
    }

    @Transactional
    public MeetingDto scheduleMeeting(Long projectId, Long requesterUserId, LocalDate meetingDate,
                                      LocalTime startTime, LocalTime endTime, String location,
                                      String onlineMeetingUrl, String agenda, boolean autoConfirm) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found."));
        if (project.getAssignedAdvisor() == null) {
            throw new BusinessException("An academic advisor must be assigned before scheduling supervision meetings.");
        }
        User requester = userRepository.findById(requesterUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        boolean allowWeekends = settingService.getBoolean("meeting.allow_weekends", false);
        if (!allowWeekends && !AcademicCalculationUtil.isWeekday(meetingDate)) {
            throw new BusinessException("Supervision meetings must take place Monday through Friday.");
        }
        int duration;
        try {
            duration = AcademicCalculationUtil.calculateDurationMinutes(startTime, endTime);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ex.getMessage());
        }
        if (duration < 15 || duration > 120) {
            throw new BusinessException("Meeting duration must be between 15 and 120 minutes (standard is ~30 minutes).");
        }
        if (agenda == null || agenda.isBlank()) {
            throw new BusinessException("Meeting agenda is required.");
        }

        SupervisionMeeting meeting = new SupervisionMeeting();
        meeting.setProject(project);
        meeting.setAdvisor(project.getAssignedAdvisor());
        meeting.setRequestedByUser(requester);
        meeting.setMeetingDate(meetingDate);
        meeting.setStartTime(startTime);
        meeting.setEndTime(endTime);
        meeting.setDurationMinutes(duration);
        meeting.setLocation(location);
        meeting.setOnlineMeetingUrl(onlineMeetingUrl);
        meeting.setAgenda(agenda.trim());
        meeting.setStatus(autoConfirm ? MeetingStatus.CONFIRMED : MeetingStatus.REQUESTED);
        meeting = meetingRepository.save(meeting);

        if (autoConfirm) {
            List<User> members = membershipRepository.findByTeamIdAndActiveTrueOrderByJoinedAtAsc(project.getTeam().getId())
                    .stream().map(m -> m.getStudent().getUser()).toList();
            notificationService.notifyUsers(members,
                    "Supervision Meeting Scheduled",
                    "Meeting confirmed for " + meetingDate + " (" + startTime + "–" + endTime + "): " + agenda,
                    NotificationCategory.MEETING,
                    "/student/meetings");
        } else {
            notificationService.notifyUser(project.getAssignedAdvisor().getUser(),
                    "Meeting Request: " + project.getProjectCode(),
                    requester.getFullName() + " requested a supervision meeting on " + meetingDate + " at " + startTime + ".",
                    NotificationCategory.MEETING,
                    "/advisor/meetings");
        }

        auditLogService.log(requesterUserId, requester.getEmail(), "MEETING_SCHEDULED",
                "SupervisionMeeting", String.valueOf(meeting.getId()),
                "Scheduled for " + meetingDate + " " + startTime + "-" + endTime);

        return dtoMapper.toMeetingDto(meeting, List.of());
    }

    @Transactional
    public void updateMeetingStatusAndNotes(Long meetingId, Long advisorUserId, MeetingStatus newStatus,
                                            LocalDate newDate, LocalTime newStart, LocalTime newEnd,
                                            String meetingNotes, String followUpActions, LocalDate nextMeetingDate,
                                            Map<Long, AttendanceStatus> attendanceByStudentId) {
        SupervisionMeeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new ResourceNotFoundException("Supervision meeting not found."));
        if (!meeting.getAdvisor().getUser().getId().equals(advisorUserId)) {
            throw new UnauthorizedAccessException("Only the assigned advisor can manage this supervision meeting.");
        }

        if (newDate != null && newStart != null && newEnd != null) {
            boolean allowWeekends = settingService.getBoolean("meeting.allow_weekends", false);
            if (!allowWeekends && !AcademicCalculationUtil.isWeekday(newDate)) {
                throw new BusinessException("Supervision meetings must be scheduled Monday through Friday.");
            }
            int duration = AcademicCalculationUtil.calculateDurationMinutes(newStart, newEnd);
            meeting.setMeetingDate(newDate);
            meeting.setStartTime(newStart);
            meeting.setEndTime(newEnd);
            meeting.setDurationMinutes(duration);
        }

        if (newStatus != null) {
            meeting.setStatus(newStatus);
        }
        if (meetingNotes != null) {
            meeting.setMeetingNotes(meetingNotes.trim());
        }
        if (followUpActions != null) {
            meeting.setFollowUpActions(followUpActions.trim());
        }
        if (nextMeetingDate != null) {
            meeting.setNextMeetingDate(nextMeetingDate);
        }
        meetingRepository.save(meeting);

        if (attendanceByStudentId != null && !attendanceByStudentId.isEmpty()) {
            List<TeamMembership> members = membershipRepository.findByTeamIdAndActiveTrueOrderByJoinedAtAsc(
                    meeting.getProject().getTeam().getId());
            for (TeamMembership tm : members) {
                AttendanceStatus status = attendanceByStudentId.get(tm.getStudent().getId());
                if (status != null) {
                    MeetingAttendance att = attendanceRepository.findByMeetingIdAndStudentId(meeting.getId(), tm.getStudent().getId())
                            .orElseGet(() -> {
                                MeetingAttendance ma = new MeetingAttendance();
                                ma.setMeeting(meeting);
                                ma.setStudent(tm.getStudent());
                                return ma;
                            });
                    att.setAttendanceStatus(status);
                    attendanceRepository.save(att);
                }
            }
        }

        List<User> members = membershipRepository.findByTeamIdAndActiveTrueOrderByJoinedAtAsc(
                meeting.getProject().getTeam().getId()).stream().map(m -> m.getStudent().getUser()).toList();
        notificationService.notifyUsers(members,
                "Supervision Meeting Updated: " + meeting.getStatus().name(),
                "Meeting on " + meeting.getMeetingDate() + " was updated to " + meeting.getStatus().name() + ".",
                NotificationCategory.MEETING,
                "/student/meetings");
    }
}
