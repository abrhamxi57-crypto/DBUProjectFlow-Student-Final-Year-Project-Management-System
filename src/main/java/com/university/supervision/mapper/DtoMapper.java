package com.university.supervision.mapper;

import com.university.supervision.dto.*;
import com.university.supervision.dto.ProposalForm.ProposalDto;
import com.university.supervision.dto.WorkflowDtos.*;
import com.university.supervision.entity.*;
import com.university.supervision.enums.MilestoneStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

@Component
public class DtoMapper {

    public UserDto toUserDto(User u) {
        return new UserDto(
                u.getId(),
                u.getEmail(),
                u.getFullName(),
                u.getPhone(),
                u.isActive(),
                u.getDepartment() != null ? u.getDepartment().getId() : null,
                u.getDepartment() != null ? u.getDepartment().getCode() : null,
                u.getDepartment() != null ? u.getDepartment().getName() : "College-Wide",
                u.getRoles().stream().map(Role::getName).sorted().toList(),
                u.getLastLoginAt(),
                u.getCreatedAt()
        );
    }

    public TeamDto toTeamDto(ProjectTeam t, List<TeamMembership> activeMembers) {
        List<TeamDto.TeamMemberDto> members = activeMembers.stream()
                .map(m -> new TeamDto.TeamMemberDto(
                        m.getStudent().getId(),
                        m.getStudent().getUser().getId(),
                        m.getStudent().getStudentIdNumber(),
                        m.getStudent().getUser().getFullName(),
                        m.getStudent().getUser().getEmail(),
                        m.getStudent().getProgram().getName(),
                        m.getStudent().getCgpa(),
                        m.getStudent().getId().equals(t.getLeaderStudent().getId())
                ))
                .toList();

        return new TeamDto(
                t.getId(),
                t.getTeamCode(),
                t.getTeamName(),
                t.getDepartment().getId(),
                t.getDepartment().getCode(),
                t.getDepartment().getName(),
                t.getAcademicYear().getYearCode(),
                t.getSemester().getName(),
                t.getLeaderStudent().getId(),
                t.getLeaderStudent().getUser().getFullName(),
                t.getStatus(),
                t.getDepartmentRemarks(),
                members.size(),
                members,
                t.getCreatedAt()
        );
    }

    public ProjectDto toProjectDto(Project p) {
        Advisor adv = p.getAssignedAdvisor();
        return new ProjectDto(
                p.getId(),
                p.getProjectCode(),
                p.getTeam().getId(),
                p.getTeam().getTeamCode(),
                p.getTeam().getTeamName(),
                p.getDepartment().getId(),
                p.getDepartment().getCode(),
                p.getDepartment().getName(),
                p.getAcademicYear().getYearCode(),
                p.getTitle(),
                p.getStatus(),
                p.getProgressPercentage(),
                adv != null ? adv.getId() : null,
                adv != null ? adv.getUser().getFullName() : null,
                adv != null ? adv.getUser().getEmail() : null,
                adv != null ? adv.getSpecialization() : null,
                p.getQualificationStatus(),
                p.getCreatedAt(),
                p.getUpdatedAt()
        );
    }

    public ProposalDto toProposalDto(ProjectProposal pr) {
        return new ProposalDto(
                pr.getId(),
                pr.getProject().getId(),
                pr.getProject().getProjectCode(),
                pr.getTeam().getId(),
                pr.getTeam().getTeamCode(),
                pr.getTeam().getTeamName(),
                pr.getVersionNumber(),
                pr.getTitle(),
                pr.getAbstractText(),
                pr.getBackground(),
                pr.getProblemStatement(),
                pr.getGeneralObjectives(),
                pr.getSpecificObjectives(),
                pr.getScope(),
                pr.getMethodology(),
                pr.getExpectedOutcomes(),
                pr.getReferencesText(),
                pr.getStatus(),
                pr.getSubmittedByUser() != null ? pr.getSubmittedByUser().getFullName() : null,
                pr.getSubmittedAt(),
                pr.getReviewedAt(),
                pr.getUpdatedAt()
        );
    }

    public InvitationDto toInvitationDto(TeamInvitation inv) {
        return new InvitationDto(
                inv.getId(),
                inv.getTeam().getId(),
                inv.getTeam().getTeamCode(),
                inv.getTeam().getTeamName(),
                inv.getTeam().getDepartment().getName(),
                inv.getInvitedStudent().getUser().getFullName(),
                inv.getInvitedStudent().getStudentIdNumber(),
                inv.getInvitedByStudent().getUser().getFullName(),
                inv.getStatus(),
                inv.getMessage(),
                inv.getCreatedAt(),
                inv.getRespondedAt()
        );
    }

    public MeetingDto toMeetingDto(SupervisionMeeting m, List<MeetingAttendance> attendances) {
        List<AttendanceDto> attDtos = attendances.stream()
                .map(a -> new AttendanceDto(
                        a.getStudent().getId(),
                        a.getStudent().getUser().getFullName(),
                        a.getStudent().getStudentIdNumber(),
                        a.getAttendanceStatus(),
                        a.getRemarks()
                ))
                .toList();
        return new MeetingDto(
                m.getId(),
                m.getProject().getId(),
                m.getProject().getProjectCode(),
                m.getProject().getTitle(),
                m.getProject().getTeam().getTeamName(),
                m.getAdvisor().getUser().getFullName(),
                m.getRequestedByUser().getFullName(),
                m.getMeetingDate(),
                m.getStartTime(),
                m.getEndTime(),
                m.getDurationMinutes(),
                m.getLocation(),
                m.getOnlineMeetingUrl(),
                m.getAgenda(),
                m.getStatus(),
                m.getMeetingNotes(),
                m.getFollowUpActions(),
                m.getNextMeetingDate(),
                attDtos
        );
    }

    public MilestoneDto toMilestoneDto(ProjectMilestone m, List<MilestoneSubmission> submissions) {
        boolean overdue = m.getStatus() != MilestoneStatus.COMPLETED
                && m.getDueDate() != null
                && m.getDueDate().isBefore(LocalDate.now());
        List<SubmissionDto> subDtos = submissions.stream()
                .map(s -> new SubmissionDto(
                        s.getId(),
                        s.getSubmittedByStudent().getUser().getFullName(),
                        s.getSubmissionNote(),
                        s.getDocument() != null ? s.getDocument().getId() : null,
                        s.getDocument() != null ? s.getDocument().getTitle() : null,
                        s.getReviewStatus(),
                        s.getReviewerFeedback(),
                        s.getReviewedByUser() != null ? s.getReviewedByUser().getFullName() : null,
                        s.getSubmittedAt(),
                        s.getReviewedAt()
                ))
                .toList();
        return new MilestoneDto(
                m.getId(),
                m.getProject().getId(),
                m.getProject().getProjectCode(),
                m.getProject().getTitle(),
                m.getTitle(),
                m.getDescription(),
                m.getSequenceOrder(),
                m.getWeightPercentage(),
                m.getDueDate(),
                m.getStatus(),
                overdue,
                m.getAdvisorFeedback(),
                m.getCompletedAt(),
                subDtos
        );
    }

    public DocumentDto toDocumentDto(ProjectDocument doc, List<DocumentVersion> versions) {
        List<DocumentVersionDto> vDtos = versions.stream()
                .map(v -> new DocumentVersionDto(
                        v.getId(),
                        v.getVersionNumber(),
                        v.getOriginalFilename(),
                        v.getContentType(),
                        v.getFileSize(),
                        formatBytes(v.getFileSize()),
                        v.getUploadedByUser().getFullName(),
                        v.getChangeSummary(),
                        v.getUploadedAt()
                ))
                .toList();
        return new DocumentDto(
                doc.getId(),
                doc.getProject().getId(),
                doc.getProject().getProjectCode(),
                doc.getTitle(),
                doc.getCategory(),
                doc.getCurrentVersion(),
                doc.getUploadedByUser().getFullName(),
                doc.getUpdatedAt(),
                vDtos
        );
    }

    public PlagiarismDto toPlagiarismDto(PlagiarismCheck pc) {
        return new PlagiarismDto(
                pc.getId(),
                pc.getProject().getId(),
                pc.getProject().getProjectCode(),
                pc.getProject().getTitle(),
                pc.getDocumentVersion() != null ? pc.getDocumentVersion().getDocument().getTitle() : "Full Project Submission",
                pc.getDocumentVersion() != null ? pc.getDocumentVersion().getVersionNumber() : null,
                pc.getProvider(),
                pc.getSimilarityPercentage(),
                pc.getThresholdPercentage(),
                pc.getStatus(),
                pc.getReportReference(),
                pc.getReportStoredFilename() != null && !pc.getReportStoredFilename().isBlank(),
                pc.getReportOriginalFilename(),
                pc.getReviewerComments(),
                pc.getCheckedByUser().getFullName(),
                pc.getCheckedAt()
        );
    }

    public ExaminerAssignmentDto toExaminerAssignmentDto(ExaminerAssignment ea) {
        return new ExaminerAssignmentDto(
                ea.getId(),
                ea.getProject().getId(),
                ea.getProject().getProjectCode(),
                ea.getProject().getTitle(),
                ea.getExaminer().getId(),
                ea.getExaminer().getUser().getFullName(),
                ea.getExaminer().getEmployeeId(),
                ea.getExaminer().getSpecialization(),
                ea.getExaminerRole(),
                ea.getExaminer().isExternalExaminer(),
                ea.getAssignedAt()
        );
    }

    public DefenseDto toDefenseDto(Defense d, List<ExaminerAssignment> examiners, boolean includeExaminers) {
        String roomDisplay = d.getDefenseRoom() != null
                ? d.getDefenseRoom().getBuilding() + " - " + d.getDefenseRoom().getRoomNumber()
                : "Online / Virtual";
        List<ExaminerAssignmentDto> examinerDtos = includeExaminers
                ? examiners.stream().map(this::toExaminerAssignmentDto).toList()
                : Collections.emptyList();
        return new DefenseDto(
                d.getId(),
                d.getProject().getId(),
                d.getProject().getProjectCode(),
                d.getProject().getTitle(),
                d.getProject().getTeam().getTeamName(),
                d.getProject().getAssignedAdvisor() != null ? d.getProject().getAssignedAdvisor().getUser().getFullName() : "Unassigned",
                d.getDefenseRoom() != null ? d.getDefenseRoom().getId() : null,
                roomDisplay,
                d.getDefenseDate(),
                d.getStartTime(),
                d.getEndTime(),
                d.getDefenseMode(),
                d.getOnlineMeetingUrl(),
                d.getStatus(),
                d.getInstructions(),
                d.getAttendanceSummary(),
                examinerDtos
        );
    }

    public EvaluationDto toEvaluationDto(Evaluation e, List<EvaluationScore> scores, boolean maskEvaluatorName) {
        List<ScoreDetailDto> scoreDtos = scores.stream()
                .map(s -> new ScoreDetailDto(
                        s.getCriteria().getId(),
                        s.getCriteria().getName(),
                        s.getCriteria().getWeightPercentage(),
                        s.getScore(),
                        s.getMaxScore(),
                        s.getRemarks()
                ))
                .toList();
        return new EvaluationDto(
                e.getId(),
                e.getProject().getId(),
                e.getProject().getProjectCode(),
                e.getProject().getTitle(),
                maskEvaluatorName ? e.getEvaluatorType().name() + " Panel" : e.getEvaluatorUser().getFullName(),
                e.getEvaluatorType(),
                e.getTotalWeightedScore(),
                e.getLetterGrade(),
                e.getComments(),
                e.getRecommendation(),
                e.getStatus(),
                e.isPublished(),
                e.getSubmittedAt(),
                e.getPublishedAt(),
                scoreDtos
        );
    }

    public NotificationDto toNotificationDto(Notification n) {
        return new NotificationDto(
                n.getId(),
                n.getTitle(),
                n.getMessage(),
                n.getCategory(),
                n.getLinkUrl(),
                n.isRead(),
                n.getCreatedAt()
        );
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.2f MB", bytes / (1024.0 * 1024.0));
    }
}
