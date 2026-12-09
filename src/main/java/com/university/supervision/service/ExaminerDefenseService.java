package com.university.supervision.service;

import com.university.supervision.dto.WorkflowDtos.DefenseDto;
import com.university.supervision.dto.WorkflowDtos.ExaminerAssignmentDto;
import com.university.supervision.entity.*;
import com.university.supervision.enums.*;
import com.university.supervision.exception.BusinessException;
import com.university.supervision.exception.ConflictException;
import com.university.supervision.exception.ResourceNotFoundException;
import com.university.supervision.exception.UnauthorizedAccessException;
import com.university.supervision.mapper.DtoMapper;
import com.university.supervision.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
public class ExaminerDefenseService {

    private final ExaminerRepository examinerRepository;
    private final ExaminerAssignmentRepository examinerAssignmentRepository;
    private final DefenseQualificationRepository qualificationRepository;
    private final DefenseRoomRepository roomRepository;
    private final DefenseRepository defenseRepository;
    private final ProjectRepository projectRepository;
    private final AdvisorRepository advisorRepository;
    private final TeamMembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final DtoMapper dtoMapper;

    public ExaminerDefenseService(ExaminerRepository examinerRepository,
                                  ExaminerAssignmentRepository examinerAssignmentRepository,
                                  DefenseQualificationRepository qualificationRepository,
                                  DefenseRoomRepository roomRepository,
                                  DefenseRepository defenseRepository,
                                  ProjectRepository projectRepository,
                                  AdvisorRepository advisorRepository,
                                  TeamMembershipRepository membershipRepository,
                                  UserRepository userRepository,
                                  NotificationService notificationService,
                                  AuditLogService auditLogService,
                                  DtoMapper dtoMapper) {
        this.examinerRepository = examinerRepository;
        this.examinerAssignmentRepository = examinerAssignmentRepository;
        this.qualificationRepository = qualificationRepository;
        this.roomRepository = roomRepository;
        this.defenseRepository = defenseRepository;
        this.projectRepository = projectRepository;
        this.advisorRepository = advisorRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.dtoMapper = dtoMapper;
    }

    @Transactional(readOnly = true)
    public Examiner getExaminerByUserId(Long userId) {
        return examinerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Examiner profile not found."));
    }

    @Transactional(readOnly = true)
    public List<Examiner> getAvailableExaminers() {
        return examinerRepository.findByAvailableTrueOrderByUserFullNameAsc();
    }

    @Transactional(readOnly = true)
    public long getExaminerWorkload(Long examinerId) {
        return examinerAssignmentRepository.countByExaminerIdAndActiveTrue(examinerId);
    }

    @Transactional(readOnly = true)
    public List<ExaminerAssignmentDto> getProjectExaminersConfidential(Long projectId) {
        return examinerAssignmentRepository.findByProjectIdAndActiveTrueOrderByAssignedAtAsc(projectId)
                .stream().map(dtoMapper::toExaminerAssignmentDto).toList();
    }

    @Transactional(readOnly = true)
    public List<ExaminerAssignmentDto> getExaminerAssignedProjects(Long examinerId) {
        return examinerAssignmentRepository.findByExaminerIdAndActiveTrueOrderByAssignedAtDesc(examinerId)
                .stream().map(dtoMapper::toExaminerAssignmentDto).toList();
    }

    @Transactional
    public void assignExaminer(Long projectId, Long examinerId, ExaminerRole role, Long deptHeadUserId, Long deptHeadDeptId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found."));
        if (deptHeadDeptId != null && !project.getDepartment().getId().equals(deptHeadDeptId)) {
            throw new UnauthorizedAccessException("Cannot assign examiners outside your department.");
        }
        Examiner examiner = examinerRepository.findById(examinerId)
                .orElseThrow(() -> new ResourceNotFoundException("Examiner not found."));
        User deptHead = userRepository.findById(deptHeadUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Department head not found."));

        if (!examiner.isAvailable()) {
            throw new BusinessException("Examiner is currently unavailable.");
        }
        if (project.getAssignedAdvisor() != null && project.getAssignedAdvisor().getUser().getId().equals(examiner.getUser().getId())) {
            throw new BusinessException("A project's assigned advisor cannot be assigned as an independent examiner for the same project.");
        }
        if (examinerAssignmentRepository.findByProjectIdAndExaminerIdAndActiveTrue(projectId, examinerId).isPresent()) {
            throw new BusinessException("This examiner is already assigned to project " + project.getProjectCode() + ".");
        }
        long currentLoad = examinerAssignmentRepository.countByExaminerIdAndActiveTrue(examinerId);
        if (currentLoad >= examiner.getMaxExamCapacity()) {
            throw new BusinessException("Examiner has reached maximum examination capacity (" + currentLoad + "/" + examiner.getMaxExamCapacity() + ").");
        }

        ExaminerAssignment ea = new ExaminerAssignment();
        ea.setProject(project);
        ea.setExaminer(examiner);
        ea.setExaminerRole(role != null ? role : ExaminerRole.INTERNAL);
        ea.setAssignedByUser(deptHead);
        ea.setActive(true);
        examinerAssignmentRepository.save(ea);

        notificationService.notifyUser(examiner.getUser(),
                "Confidential Examination Assignment: " + project.getProjectCode(),
                "You have been assigned as " + ea.getExaminerRole().name() + " examiner for '" + project.getTitle() + "'.",
                NotificationCategory.DEFENSE,
                "/examiner/projects");

        auditLogService.log(deptHead.getId(), deptHead.getEmail(), "EXAMINER_ASSIGNED",
                "ExaminerAssignment", String.valueOf(ea.getId()),
                "Assigned examiner " + examiner.getEmployeeId() + " (" + ea.getExaminerRole() + ") to " + project.getProjectCode());
    }

    @Transactional
    public void removeExaminerAssignment(Long assignmentId, Long deptHeadUserId, String deptHeadEmail, Long deptHeadDeptId) {
        ExaminerAssignment ea = examinerAssignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Examiner assignment not found."));
        if (deptHeadDeptId != null && !ea.getProject().getDepartment().getId().equals(deptHeadDeptId)) {
            throw new UnauthorizedAccessException("Cannot modify assignments outside your department.");
        }
        ea.setActive(false);
        examinerAssignmentRepository.save(ea);
        auditLogService.log(deptHeadUserId, deptHeadEmail, "EXAMINER_UNASSIGNED",
                "ExaminerAssignment", String.valueOf(ea.getId()),
                "Removed examiner " + ea.getExaminer().getEmployeeId() + " from " + ea.getProject().getProjectCode());
    }

    @Transactional
    public void recordQualification(Long projectId, Long advisorUserId, QualificationStatus status,
                                    String recommendation, String comments, String supportingEvidence) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found."));
        Advisor advisor = advisorRepository.findByUserId(advisorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Advisor profile not found."));
        if (project.getAssignedAdvisor() == null || !project.getAssignedAdvisor().getId().equals(advisor.getId())) {
            throw new UnauthorizedAccessException("Only the assigned academic advisor can submit defense qualification.");
        }
        if (recommendation == null || recommendation.isBlank()) {
            throw new BusinessException("Advisor recommendation summary is required.");
        }

        DefenseQualification dq = new DefenseQualification();
        dq.setProject(project);
        dq.setAdvisor(advisor);
        dq.setStatus(status);
        dq.setRecommendation(recommendation.trim());
        dq.setComments(comments);
        dq.setSupportingEvidence(supportingEvidence);
        qualificationRepository.save(dq);

        project.setQualificationStatus(status);
        if (status == QualificationStatus.QUALIFIED && project.getStatus() == ProjectStatus.ACTIVE_SUPERVISION) {
            project.setStatus(ProjectStatus.DEFENSE_READY);
        } else if (status == QualificationStatus.NOT_QUALIFIED && project.getStatus() == ProjectStatus.DEFENSE_READY) {
            project.setStatus(ProjectStatus.ACTIVE_SUPERVISION);
        }
        projectRepository.save(project);

        List<User> members = membershipRepository.findByTeamIdAndActiveTrueOrderByJoinedAtAsc(project.getTeam().getId())
                .stream().map(m -> m.getStudent().getUser()).toList();
        notificationService.notifyUsers(members,
                "Defense Qualification Status: " + status.name(),
                "Your advisor recorded defense qualification status as " + status.name() + ". " + recommendation,
                NotificationCategory.DEFENSE,
                "/student/defense");

        auditLogService.log(advisorUserId, advisor.getUser().getEmail(), "DEFENSE_QUALIFICATION_RECORDED",
                "Project", String.valueOf(project.getId()),
                "Status=" + status + " | Recommendation: " + recommendation);
    }

    @Transactional(readOnly = true)
    public List<DefenseQualification> getQualificationHistory(Long projectId) {
        return qualificationRepository.findByProjectIdOrderByQualifiedAtDesc(projectId);
    }

    @Transactional(readOnly = true)
    public List<DefenseRoom> getAllRooms() {
        return roomRepository.findAllByOrderByBuildingAscRoomNumberAsc();
    }

    @Transactional(readOnly = true)
    public List<DefenseRoom> getActiveRooms() {
        return roomRepository.findByActiveTrueOrderByBuildingAscRoomNumberAsc();
    }

    @Transactional
    public void createRoom(Long departmentId, String building, String roomNumber, Integer capacity, String equipment,
                           Long actorUserId, String actorEmail) {
        if (capacity == null || capacity < 5) {
            throw new BusinessException("Room capacity must be at least 5.");
        }
        DefenseRoom room = new DefenseRoom();
        room.setBuilding(building.trim());
        room.setRoomNumber(roomNumber.trim());
        room.setCapacity(capacity);
        room.setEquipment(equipment);
        room.setActive(true);
        roomRepository.save(room);
        auditLogService.log(actorUserId, actorEmail, "DEFENSE_ROOM_CREATED",
                "DefenseRoom", String.valueOf(room.getId()), building + " " + roomNumber);
    }

    @Transactional(readOnly = true)
    public List<DefenseDto> getDepartmentDefenses(Long departmentId) {
        return defenseRepository.findByProjectDepartmentIdOrderByDefenseDateAscStartTimeAsc(departmentId)
                .stream()
                .map(d -> dtoMapper.toDefenseDto(d,
                        examinerAssignmentRepository.findByProjectIdAndActiveTrueOrderByAssignedAtAsc(d.getProject().getId()),
                        true))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DefenseDto> getStudentDefenses(Long projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found."));
        boolean released = project.getDepartment().isExaminerIdentitiesReleased();
        return defenseRepository.findByProjectIdOrderByDefenseDateDesc(projectId)
                .stream()
                .map(d -> dtoMapper.toDefenseDto(d,
                        released ? examinerAssignmentRepository.findByProjectIdAndActiveTrueOrderByAssignedAtAsc(projectId) : List.of(),
                        released))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DefenseDto> getExaminerDefenses(Long examinerId) {
        List<Long> assignedProjectIds = examinerAssignmentRepository.findByExaminerIdAndActiveTrueOrderByAssignedAtDesc(examinerId)
                .stream().map(ea -> ea.getProject().getId()).toList();
        return assignedProjectIds.stream()
                .flatMap(pid -> defenseRepository.findByProjectIdOrderByDefenseDateDesc(pid).stream())
                .map(d -> dtoMapper.toDefenseDto(d,
                        examinerAssignmentRepository.findByProjectIdAndActiveTrueOrderByAssignedAtAsc(d.getProject().getId()),
                        true))
                .toList();
    }

    @Transactional
    public DefenseDto scheduleDefense(Long projectId, Long roomId, LocalDate defenseDate, LocalTime startTime,
                                      LocalTime endTime, DefenseMode mode, String onlineMeetingUrl,
                                      String instructions, Long deptHeadUserId, Long deptHeadDeptId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found."));
        if (deptHeadDeptId != null && !project.getDepartment().getId().equals(deptHeadDeptId)) {
            throw new UnauthorizedAccessException("Cannot schedule defenses for projects outside your department.");
        }
        if (project.getQualificationStatus() != QualificationStatus.QUALIFIED) {
            throw new BusinessException("Project " + project.getProjectCode() + " cannot be scheduled for final defense until advisor qualification is QUALIFIED (current: " + project.getQualificationStatus() + ").");
        }
        if (!endTime.isAfter(startTime)) {
            throw new BusinessException("Defense end time must be after start time.");
        }
        if ((mode == DefenseMode.ONLINE || mode == DefenseMode.HYBRID) && (onlineMeetingUrl == null || onlineMeetingUrl.isBlank())) {
            throw new BusinessException("Online meeting URL is required for ONLINE or HYBRID defenses.");
        }

        DefenseRoom room = null;
        if (mode != DefenseMode.ONLINE) {
            if (roomId == null) {
                throw new BusinessException("A defense room must be selected for IN_PERSON or HYBRID defenses.");
            }
            room = roomRepository.findById(roomId)
                    .orElseThrow(() -> new ResourceNotFoundException("Defense room not found."));
            List<Defense> roomConflicts = defenseRepository.findConflictingRoomDefenses(room.getId(), defenseDate, startTime, endTime, -1L);
            if (!roomConflicts.isEmpty()) {
                throw new ConflictException("Room conflict detected: " + room.getBuilding() + " " + room.getRoomNumber()
                        + " is already booked on " + defenseDate + " during " + startTime + "–" + endTime + ".");
            }
        }

        List<ExaminerAssignment> assignedExaminers = examinerAssignmentRepository.findByProjectIdAndActiveTrueOrderByAssignedAtAsc(projectId);
        if (assignedExaminers.isEmpty()) {
            throw new BusinessException("At least one examiner must be assigned before scheduling final defense.");
        }
        List<Long> examinerIds = assignedExaminers.stream().map(ea -> ea.getExaminer().getId()).toList();
        List<Defense> examinerConflicts = defenseRepository.findConflictingExaminerDefenses(examinerIds, defenseDate, startTime, endTime, -1L);
        if (!examinerConflicts.isEmpty()) {
            throw new ConflictException("Examiner schedule conflict detected: one or more assigned examiners already have a defense session during "
                    + defenseDate + " " + startTime + "–" + endTime + ".");
        }

        User deptHead = userRepository.findById(deptHeadUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Department head not found."));

        Defense defense = new Defense();
        defense.setProject(project);
        defense.setDefenseRoom(room);
        defense.setDefenseDate(defenseDate);
        defense.setStartTime(startTime);
        defense.setEndTime(endTime);
        defense.setDefenseMode(mode);
        defense.setOnlineMeetingUrl(onlineMeetingUrl);
        defense.setStatus(DefenseStatus.SCHEDULED);
        defense.setInstructions(instructions);
        defense.setScheduledByUser(deptHead);
        defense = defenseRepository.save(defense);

        List<User> members = membershipRepository.findByTeamIdAndActiveTrueOrderByJoinedAtAsc(project.getTeam().getId())
                .stream().map(m -> m.getStudent().getUser()).toList();
        String roomLabel = room != null ? room.getBuilding() + " " + room.getRoomNumber() : "Online Session";
        notificationService.notifyUsers(members,
                "Final Defense Scheduled: " + defenseDate,
                "Your defense is scheduled on " + defenseDate + " (" + startTime + "–" + endTime + ") at " + roomLabel + " [" + mode.name() + "].",
                NotificationCategory.DEFENSE,
                "/student/defense");

        if (project.getAssignedAdvisor() != null) {
            notificationService.notifyUser(project.getAssignedAdvisor().getUser(),
                    "Defense Scheduled: " + project.getProjectCode(),
                    project.getTitle() + " defense scheduled on " + defenseDate + " (" + startTime + "–" + endTime + ").",
                    NotificationCategory.DEFENSE,
                    "/advisor/qualifications");
        }
        for (ExaminerAssignment ea : assignedExaminers) {
            notificationService.notifyUser(ea.getExaminer().getUser(),
                    "Defense Examination Session: " + defenseDate,
                    "Defense for " + project.getProjectCode() + " scheduled on " + defenseDate + " (" + startTime + "–" + endTime + ") at " + roomLabel + ".",
                    NotificationCategory.DEFENSE,
                    "/examiner/defenses");
        }

        auditLogService.log(deptHead.getId(), deptHead.getEmail(), "DEFENSE_SCHEDULED",
                "Defense", String.valueOf(defense.getId()),
                "Project " + project.getProjectCode() + " scheduled on " + defenseDate + " " + startTime + "-" + endTime);

        return dtoMapper.toDefenseDto(defense, assignedExaminers, true);
    }

    @Transactional
    public void updateDefenseOutcome(Long defenseId, DefenseStatus status, String attendanceSummary, Long actorUserId, String actorEmail) {
        Defense defense = defenseRepository.findById(defenseId)
                .orElseThrow(() -> new ResourceNotFoundException("Defense session not found."));
        defense.setStatus(status);
        if (attendanceSummary != null) {
            defense.setAttendanceSummary(attendanceSummary.trim());
        }
        defenseRepository.save(defense);
        if (status == DefenseStatus.COMPLETED) {
            Project p = defense.getProject();
            p.setStatus(ProjectStatus.DEFENDED);
            projectRepository.save(p);
        }
        auditLogService.log(actorUserId, actorEmail, "DEFENSE_UPDATED",
                "Defense", String.valueOf(defense.getId()), "Status=" + status);
    }
}
