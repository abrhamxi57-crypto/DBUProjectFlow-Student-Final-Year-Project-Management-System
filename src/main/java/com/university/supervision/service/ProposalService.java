package com.university.supervision.service;

import com.university.supervision.dto.ProposalForm;
import com.university.supervision.dto.ProposalForm.ProposalDto;
import com.university.supervision.entity.*;
import com.university.supervision.enums.*;
import com.university.supervision.exception.BusinessException;
import com.university.supervision.exception.ResourceNotFoundException;
import com.university.supervision.exception.UnauthorizedAccessException;
import com.university.supervision.mapper.DtoMapper;
import com.university.supervision.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ProposalService {

    private final ProjectProposalRepository proposalRepository;
    private final ProposalVersionRepository versionRepository;
    private final ProposalReviewRepository reviewRepository;
    private final ProjectRepository projectRepository;
    private final StudentRepository studentRepository;
    private final TeamMembershipRepository membershipRepository;
    private final ProjectMilestoneRepository milestoneRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final DtoMapper dtoMapper;

    public ProposalService(ProjectProposalRepository proposalRepository,
                           ProposalVersionRepository versionRepository,
                           ProposalReviewRepository reviewRepository,
                           ProjectRepository projectRepository,
                           StudentRepository studentRepository,
                           TeamMembershipRepository membershipRepository,
                           ProjectMilestoneRepository milestoneRepository,
                           UserRepository userRepository,
                           NotificationService notificationService,
                           AuditLogService auditLogService,
                           DtoMapper dtoMapper) {
        this.proposalRepository = proposalRepository;
        this.versionRepository = versionRepository;
        this.reviewRepository = reviewRepository;
        this.projectRepository = projectRepository;
        this.studentRepository = studentRepository;
        this.membershipRepository = membershipRepository;
        this.milestoneRepository = milestoneRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.dtoMapper = dtoMapper;
    }

    @Transactional(readOnly = true)
    public List<ProposalDto> getProjectProposals(Long projectId) {
        return proposalRepository.findByProjectIdOrderByVersionNumberDesc(projectId)
                .stream().map(dtoMapper::toProposalDto).toList();
    }

    @Transactional(readOnly = true)
    public List<ProposalDto> getDepartmentProposals(Long departmentId) {
        return proposalRepository.findByProjectDepartmentIdOrderByUpdatedAtDesc(departmentId)
                .stream().map(dtoMapper::toProposalDto).toList();
    }

    @Transactional(readOnly = true)
    public List<ProposalDto> getAdvisorProposals(Long advisorId) {
        return proposalRepository.findByProjectAssignedAdvisorIdOrderByUpdatedAtDesc(advisorId)
                .stream().map(dtoMapper::toProposalDto).toList();
    }

    @Transactional(readOnly = true)
    public ProposalDto getProposal(Long proposalId) {
        ProjectProposal p = proposalRepository.findById(proposalId)
                .orElseThrow(() -> new ResourceNotFoundException("Proposal not found."));
        return dtoMapper.toProposalDto(p);
    }

    @Transactional(readOnly = true)
    public List<ProposalVersion> getProposalVersions(Long proposalId) {
        return versionRepository.findByProposalIdOrderByVersionNumberDesc(proposalId);
    }

    @Transactional(readOnly = true)
    public List<ProposalReview> getProposalReviews(Long proposalId) {
        return reviewRepository.findByProposalIdOrderByReviewedAtDesc(proposalId);
    }

    @Transactional
    public ProposalDto saveOrUpdateProposal(Long studentUserId, Long projectId, ProposalForm form, boolean submitNow) {
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found."));
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found."));
        membershipRepository.findByTeamIdAndStudentId(project.getTeam().getId(), student.getId())
                .filter(TeamMembership::isActive)
                .orElseThrow(() -> new UnauthorizedAccessException("You are not an active member of this project team."));

        ProjectTeam team = project.getTeam();
        if (submitNow && team.getStatus() != TeamStatus.APPROVED) {
            long count = membershipRepository.countByTeamIdAndActiveTrue(team.getId());
            if (count < 3) {
                throw new BusinessException("Team must have at least 3 active members and departmental approval before submitting a proposal.");
            }
        }

        ProjectProposal proposal;
        boolean creatingNew = (form.getId() == null);
        if (creatingNew) {
            // Check if latest proposal was rejected -> require new title
            proposalRepository.findTopByProjectIdOrderByVersionNumberDesc(project.getId()).ifPresent(prev -> {
                if (prev.getStatus() == ProposalStatus.APPROVED) {
                    throw new BusinessException("This project already has an approved proposal.");
                }
                if (prev.getStatus() == ProposalStatus.SUBMITTED || prev.getStatus() == ProposalStatus.UNDER_REVIEW) {
                    throw new BusinessException("A proposal is already under review. Wait for review decision before creating another.");
                }
                if (prev.getStatus() == ProposalStatus.REJECTED && prev.getTitle().trim().equalsIgnoreCase(form.getTitle().trim())) {
                    throw new BusinessException("Rejected proposals require selecting and submitting a different project title.");
                }
            });
            proposal = new ProjectProposal();
            proposal.setProject(project);
            proposal.setTeam(team);
            int nextVer = proposalRepository.findByProjectIdOrderByVersionNumberDesc(project.getId()).size() + 1;
            proposal.setVersionNumber(nextVer);
            proposal.setStatus(ProposalStatus.DRAFT);
        } else {
            proposal = proposalRepository.findById(form.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Proposal not found."));
            if (!proposal.getProject().getId().equals(project.getId())) {
                throw new UnauthorizedAccessException("Proposal does not belong to your team.");
            }
            if (proposal.getStatus() != ProposalStatus.DRAFT && proposal.getStatus() != ProposalStatus.REVISION_REQUIRED) {
                throw new BusinessException("Submitted or approved proposals cannot be edited unless revision is requested.");
            }
            if (proposal.getStatus() == ProposalStatus.REVISION_REQUIRED) {
                proposal.setVersionNumber(proposal.getVersionNumber() + 1);
            }
        }

        // Approved project title cannot be changed without authorization
        if (project.getStatus() != ProjectStatus.PROPOSAL_STAGE && !project.getTitle().equals(form.getTitle().trim())) {
            throw new BusinessException("An approved project title cannot be changed without departmental authorization.");
        }

        proposal.setTitle(form.getTitle().trim());
        proposal.setAbstractText(form.getAbstractText().trim());
        proposal.setBackground(form.getBackground().trim());
        proposal.setProblemStatement(form.getProblemStatement().trim());
        proposal.setGeneralObjectives(form.getGeneralObjectives().trim());
        proposal.setSpecificObjectives(form.getSpecificObjectives().trim());
        proposal.setScope(form.getScope().trim());
        proposal.setMethodology(form.getMethodology().trim());
        proposal.setExpectedOutcomes(form.getExpectedOutcomes().trim());
        proposal.setReferencesText(form.getReferencesText().trim());

        User actor = student.getUser();
        if (submitNow) {
            proposal.setStatus(ProposalStatus.SUBMITTED);
            proposal.setSubmittedByUser(actor);
            proposal.setSubmittedAt(LocalDateTime.now());
            project.setTitle(proposal.getTitle());
            projectRepository.save(project);
        }

        proposal = proposalRepository.save(proposal);
        saveSnapshot(proposal, actor, form.getChangeNote() != null && !form.getChangeNote().isBlank()
                ? form.getChangeNote() : (submitNow ? "Submitted proposal v" + proposal.getVersionNumber() : "Saved draft v" + proposal.getVersionNumber()));

        if (submitNow) {
            if (project.getAssignedAdvisor() != null) {
                notificationService.notifyUser(project.getAssignedAdvisor().getUser(),
                        "Proposal Submitted: " + project.getProjectCode(),
                        "Team " + team.getTeamName() + " submitted proposal '" + proposal.getTitle() + "' for review.",
                        NotificationCategory.PROPOSAL,
                        "/advisor/proposals");
            }
            auditLogService.log(actor.getId(), actor.getEmail(), "PROPOSAL_SUBMITTED",
                    "ProjectProposal", String.valueOf(proposal.getId()),
                    "Submitted v" + proposal.getVersionNumber() + ": " + proposal.getTitle());
        }

        return dtoMapper.toProposalDto(proposal);
    }

    @Transactional
    public void reviewProposal(Long proposalId, ProposalDecision decision, String comments, Long reviewerUserId) {
        ProjectProposal proposal = proposalRepository.findById(proposalId)
                .orElseThrow(() -> new ResourceNotFoundException("Proposal not found."));
        User reviewer = userRepository.findById(reviewerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Reviewer not found."));

        if (proposal.getStatus() != ProposalStatus.SUBMITTED && proposal.getStatus() != ProposalStatus.UNDER_REVIEW) {
            throw new BusinessException("Only submitted or under-review proposals can be reviewed.");
        }
        if (comments == null || comments.isBlank()) {
            throw new BusinessException("Review comments are required.");
        }

        ProposalReview review = new ProposalReview();
        review.setProposal(proposal);
        review.setReviewerUser(reviewer);
        review.setDecision(decision);
        review.setComments(comments.trim());
        reviewRepository.save(review);

        Project project = proposal.getProject();
        switch (decision) {
            case MARK_UNDER_REVIEW -> proposal.setStatus(ProposalStatus.UNDER_REVIEW);
            case APPROVE -> {
                proposal.setStatus(ProposalStatus.APPROVED);
                proposal.setReviewedAt(LocalDateTime.now());
                project.setTitle(proposal.getTitle());
                project.setStatus(ProjectStatus.ACTIVE_SUPERVISION);
                projectRepository.save(project);
                initializeDefaultMilestonesIfEmpty(project);
            }
            case REQUEST_REVISION -> {
                proposal.setStatus(ProposalStatus.REVISION_REQUIRED);
                proposal.setReviewedAt(LocalDateTime.now());
            }
            case REJECT -> {
                proposal.setStatus(ProposalStatus.REJECTED);
                proposal.setReviewedAt(LocalDateTime.now());
            }
        }
        proposalRepository.save(proposal);

        List<User> teamUsers = membershipRepository.findByTeamIdAndActiveTrueOrderByJoinedAtAsc(project.getTeam().getId())
                .stream().map(m -> m.getStudent().getUser()).toList();
        notificationService.notifyUsers(teamUsers,
                "Proposal Decision: " + proposal.getStatus().name(),
                "Your proposal '" + proposal.getTitle() + "' status changed to " + proposal.getStatus().name() + ". Remarks: " + comments,
                NotificationCategory.PROPOSAL,
                "/student/proposals");
        auditLogService.log(reviewer.getId(), reviewer.getEmail(), "PROPOSAL_" + decision.name(),
                "ProjectProposal", String.valueOf(proposal.getId()), comments);
    }

    @Transactional
    public void initializeDefaultMilestonesIfEmpty(Project project) {
        if (!milestoneRepository.findByProjectIdOrderBySequenceOrderAsc(project.getId()).isEmpty()) {
            return;
        }
        List<String> defaultTitles = List.of(
                "Topic Selection",
                "Proposal Development",
                "Proposal Approval",
                "Requirements Analysis",
                "System Design",
                "Implementation",
                "Testing",
                "Documentation",
                "Final Submission",
                "Defense Preparation"
        );
        LocalDate baseDate = LocalDate.now();
        for (int i = 0; i < defaultTitles.size(); i++) {
            ProjectMilestone m = new ProjectMilestone();
            m.setProject(project);
            m.setTitle(defaultTitles.get(i));
            m.setDescription("Standard Computing College milestone: " + defaultTitles.get(i));
            m.setSequenceOrder(i + 1);
            m.setWeightPercentage(10.0);
            m.setDueDate(baseDate.plusWeeks((long) (i + 1) * 2));
            if (i < 3) {
                m.setStatus(MilestoneStatus.COMPLETED);
                m.setCompletedAt(LocalDateTime.now());
                m.setAdvisorFeedback("Completed during proposal approval workflow.");
            } else {
                m.setStatus(MilestoneStatus.NOT_STARTED);
            }
            milestoneRepository.save(m);
        }
        project.setProgressPercentage(30.0);
        projectRepository.save(project);
    }

    private void saveSnapshot(ProjectProposal proposal, User actor, String note) {
        ProposalVersion ver = new ProposalVersion();
        ver.setProposal(proposal);
        ver.setVersionNumber(proposal.getVersionNumber());
        ver.setTitle(proposal.getTitle());
        ver.setAbstractText(proposal.getAbstractText());
        ver.setBackground(proposal.getBackground());
        ver.setProblemStatement(proposal.getProblemStatement());
        ver.setGeneralObjectives(proposal.getGeneralObjectives());
        ver.setSpecificObjectives(proposal.getSpecificObjectives());
        ver.setScope(proposal.getScope());
        ver.setMethodology(proposal.getMethodology());
        ver.setExpectedOutcomes(proposal.getExpectedOutcomes());
        ver.setReferencesText(proposal.getReferencesText());
        ver.setStatusAtSnapshot(proposal.getStatus().name());
        ver.setChangedByUser(actor);
        ver.setChangeNote(note);
        versionRepository.save(ver);
    }
}
