package com.university.supervision.service;

import com.university.supervision.dto.WorkflowDtos.MilestoneDto;
import com.university.supervision.entity.*;
import com.university.supervision.enums.MilestoneStatus;
import com.university.supervision.enums.NotificationCategory;
import com.university.supervision.enums.SubmissionReviewStatus;
import com.university.supervision.exception.BusinessException;
import com.university.supervision.exception.ResourceNotFoundException;
import com.university.supervision.exception.UnauthorizedAccessException;
import com.university.supervision.mapper.DtoMapper;
import com.university.supervision.repository.*;
import com.university.supervision.util.AcademicCalculationUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class MilestoneService {

    private final ProjectMilestoneRepository milestoneRepository;
    private final MilestoneSubmissionRepository submissionRepository;
    private final ProjectRepository projectRepository;
    private final ProjectDocumentRepository documentRepository;
    private final StudentRepository studentRepository;
    private final TeamMembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final DtoMapper dtoMapper;

    public MilestoneService(ProjectMilestoneRepository milestoneRepository,
                            MilestoneSubmissionRepository submissionRepository,
                            ProjectRepository projectRepository,
                            ProjectDocumentRepository documentRepository,
                            StudentRepository studentRepository,
                            TeamMembershipRepository membershipRepository,
                            UserRepository userRepository,
                            NotificationService notificationService,
                            AuditLogService auditLogService,
                            DtoMapper dtoMapper) {
        this.milestoneRepository = milestoneRepository;
        this.submissionRepository = submissionRepository;
        this.projectRepository = projectRepository;
        this.documentRepository = documentRepository;
        this.studentRepository = studentRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.dtoMapper = dtoMapper;
    }

    @Transactional(readOnly = true)
    public List<MilestoneDto> getProjectMilestones(Long projectId) {
        return milestoneRepository.findByProjectIdOrderBySequenceOrderAsc(projectId)
                .stream()
                .map(m -> dtoMapper.toMilestoneDto(m, submissionRepository.findByMilestoneIdOrderBySubmittedAtDesc(m.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MilestoneDto> getOverdueDepartmentMilestones(Long departmentId) {
        return milestoneRepository.findByProjectDepartmentIdAndDueDateBeforeAndStatusNot(
                        departmentId, LocalDate.now(), MilestoneStatus.COMPLETED)
                .stream()
                .map(m -> dtoMapper.toMilestoneDto(m, List.of()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MilestoneDto> getOverdueAdvisorMilestones(Long advisorId) {
        return milestoneRepository.findByProjectAssignedAdvisorIdAndDueDateBeforeAndStatusNot(
                        advisorId, LocalDate.now(), MilestoneStatus.COMPLETED)
                .stream()
                .map(m -> dtoMapper.toMilestoneDto(m, List.of()))
                .toList();
    }

    @Transactional
    public void createCustomMilestone(Long projectId, Long actorUserId, String title, String description,
                                      LocalDate dueDate, Double weightPercentage) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found."));
        int nextSeq = milestoneRepository.findByProjectIdOrderBySequenceOrderAsc(projectId).size() + 1;
        ProjectMilestone m = new ProjectMilestone();
        m.setProject(project);
        m.setTitle(title.trim());
        m.setDescription(description);
        m.setSequenceOrder(nextSeq);
        m.setWeightPercentage(weightPercentage != null && weightPercentage > 0 ? weightPercentage : 10.0);
        m.setDueDate(dueDate);
        m.setStatus(MilestoneStatus.NOT_STARTED);
        milestoneRepository.save(m);
        recalculateProgress(project);
    }

    @Transactional
    public void submitDeliverable(Long milestoneId, Long studentUserId, String submissionNote, Long documentId) {
        ProjectMilestone milestone = milestoneRepository.findById(milestoneId)
                .orElseThrow(() -> new ResourceNotFoundException("Milestone not found."));
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found."));
        Project project = milestone.getProject();

        membershipRepository.findByTeamIdAndStudentId(project.getTeam().getId(), student.getId())
                .filter(TeamMembership::isActive)
                .orElseThrow(() -> new UnauthorizedAccessException("You are not a member of this project team."));

        if (submissionNote == null || submissionNote.isBlank()) {
            throw new BusinessException("Submission summary note is required.");
        }

        ProjectDocument doc = null;
        if (documentId != null) {
            doc = documentRepository.findById(documentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Attached document not found."));
            if (!doc.getProject().getId().equals(project.getId())) {
                throw new UnauthorizedAccessException("Document does not belong to this project.");
            }
        }

        MilestoneSubmission sub = new MilestoneSubmission();
        sub.setMilestone(milestone);
        sub.setSubmittedByStudent(student);
        sub.setSubmissionNote(submissionNote.trim());
        sub.setDocument(doc);
        sub.setReviewStatus(SubmissionReviewStatus.PENDING_REVIEW);
        submissionRepository.save(sub);

        milestone.setStatus(MilestoneStatus.SUBMITTED);
        milestoneRepository.save(milestone);
        recalculateProgress(project);

        if (project.getAssignedAdvisor() != null) {
            notificationService.notifyUser(project.getAssignedAdvisor().getUser(),
                    "Milestone Deliverable Submitted",
                    project.getProjectCode() + " submitted deliverable for '" + milestone.getTitle() + "'.",
                    NotificationCategory.MILESTONE,
                    "/advisor/milestones");
        }
        auditLogService.log(studentUserId, student.getUser().getEmail(), "MILESTONE_SUBMITTED",
                "ProjectMilestone", String.valueOf(milestone.getId()), milestone.getTitle());
    }

    @Transactional
    public void reviewMilestone(Long milestoneId, Long advisorUserId, MilestoneStatus newStatus, String feedback) {
        ProjectMilestone milestone = milestoneRepository.findById(milestoneId)
                .orElseThrow(() -> new ResourceNotFoundException("Milestone not found."));
        Project project = milestone.getProject();
        if (project.getAssignedAdvisor() == null || !project.getAssignedAdvisor().getUser().getId().equals(advisorUserId)) {
            throw new UnauthorizedAccessException("Only the assigned advisor can review this milestone.");
        }
        User advisorUser = userRepository.findById(advisorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Advisor not found."));

        milestone.setStatus(newStatus);
        milestone.setAdvisorFeedback(feedback);
        if (newStatus == MilestoneStatus.COMPLETED) {
            milestone.setCompletedAt(LocalDateTime.now());
        }
        milestoneRepository.save(milestone);

        List<MilestoneSubmission> subs = submissionRepository.findByMilestoneIdOrderBySubmittedAtDesc(milestoneId);
        if (!subs.isEmpty()) {
            MilestoneSubmission latest = subs.get(0);
            latest.setReviewStatus(newStatus == MilestoneStatus.COMPLETED
                    ? SubmissionReviewStatus.APPROVED : SubmissionReviewStatus.REVISION_REQUIRED);
            latest.setReviewerFeedback(feedback);
            latest.setReviewedByUser(advisorUser);
            latest.setReviewedAt(LocalDateTime.now());
            submissionRepository.save(latest);
        }

        recalculateProgress(project);

        List<User> members = membershipRepository.findByTeamIdAndActiveTrueOrderByJoinedAtAsc(project.getTeam().getId())
                .stream().map(m -> m.getStudent().getUser()).toList();
        notificationService.notifyUsers(members,
                "Milestone Reviewed: " + milestone.getTitle(),
                "Status updated to " + newStatus.name() + (feedback != null && !feedback.isBlank() ? " — " + feedback : ""),
                NotificationCategory.MILESTONE,
                "/student/milestones");
        auditLogService.log(advisorUserId, advisorUser.getEmail(), "MILESTONE_REVIEWED",
                "ProjectMilestone", String.valueOf(milestone.getId()),
                "Set status=" + newStatus + " | Progress=" + project.getProgressPercentage() + "%");
    }

    @Transactional
    public void recalculateProgress(Project project) {
        List<ProjectMilestone> all = milestoneRepository.findByProjectIdOrderBySequenceOrderAsc(project.getId());
        double progress = AcademicCalculationUtil.calculateProjectProgress(all);
        project.setProgressPercentage(progress);
        projectRepository.save(project);
    }
}
