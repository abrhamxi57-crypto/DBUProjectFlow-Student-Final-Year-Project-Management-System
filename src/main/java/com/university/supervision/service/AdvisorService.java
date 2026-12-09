package com.university.supervision.service;

import com.university.supervision.dto.AdvisorWorkloadDto;
import com.university.supervision.dto.AdvisorWorkloadDto.AssignmentHistoryDto;
import com.university.supervision.dto.ProjectDto;
import com.university.supervision.entity.*;
import com.university.supervision.enums.NotificationCategory;
import com.university.supervision.exception.BusinessException;
import com.university.supervision.exception.ResourceNotFoundException;
import com.university.supervision.exception.UnauthorizedAccessException;
import com.university.supervision.mapper.DtoMapper;
import com.university.supervision.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AdvisorService {

    private final AdvisorRepository advisorRepository;
    private final ProjectRepository projectRepository;
    private final AdvisorAssignmentRepository assignmentRepository;
    private final TeamMembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final DtoMapper dtoMapper;

    public AdvisorService(AdvisorRepository advisorRepository,
                          ProjectRepository projectRepository,
                          AdvisorAssignmentRepository assignmentRepository,
                          TeamMembershipRepository membershipRepository,
                          UserRepository userRepository,
                          NotificationService notificationService,
                          AuditLogService auditLogService,
                          DtoMapper dtoMapper) {
        this.advisorRepository = advisorRepository;
        this.projectRepository = projectRepository;
        this.assignmentRepository = assignmentRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.dtoMapper = dtoMapper;
    }

    @Transactional(readOnly = true)
    public Advisor getAdvisorByUserId(Long userId) {
        return advisorRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Advisor profile not found."));
    }

    @Transactional(readOnly = true)
    public List<AdvisorWorkloadDto> getDepartmentAdvisorWorkloads(Long departmentId) {
        return advisorRepository.findByDepartmentIdOrderByUserFullNameAsc(departmentId)
                .stream()
                .map(a -> new AdvisorWorkloadDto(
                        a.getId(),
                        a.getUser().getId(),
                        a.getEmployeeId(),
                        a.getUser().getFullName(),
                        a.getUser().getEmail(),
                        a.getDepartment().getCode(),
                        a.getDepartment().getName(),
                        a.getSpecialization(),
                        a.getAcademicRank(),
                        a.getTeachingCreditHours(),
                        a.getMaxTeamCapacity(),
                        projectRepository.countByAssignedAdvisorId(a.getId()),
                        a.isAvailable()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProjectDto> getAdvisorProjects(Long advisorId) {
        return projectRepository.findByAssignedAdvisorIdOrderByCreatedAtDesc(advisorId)
                .stream().map(dtoMapper::toProjectDto).toList();
    }

    @Transactional(readOnly = true)
    public List<AssignmentHistoryDto> getAssignmentHistory(Long projectId) {
        return assignmentRepository.findByProjectIdOrderByAssignedAtDesc(projectId)
                .stream()
                .map(aa -> new AssignmentHistoryDto(
                        aa.getId(),
                        aa.getProject().getProjectCode(),
                        aa.getProject().getTitle(),
                        aa.getAdvisor().getUser().getFullName(),
                        aa.getAssignedByUser().getFullName(),
                        aa.isActive(),
                        aa.getRationale(),
                        aa.getAssignedAt(),
                        aa.getUnassignedAt()
                ))
                .toList();
    }

    @Transactional
    public void assignAdvisorToProject(Long projectId, Long advisorId, String rationale,
                                       Long deptHeadUserId, Long deptHeadDeptId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found."));
        Advisor advisor = advisorRepository.findById(advisorId)
                .orElseThrow(() -> new ResourceNotFoundException("Advisor not found."));
        User deptHead = userRepository.findById(deptHeadUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Department head not found."));

        if (deptHeadDeptId != null && !project.getDepartment().getId().equals(deptHeadDeptId)) {
            throw new UnauthorizedAccessException("Cannot assign advisors for projects outside your department.");
        }
        if (!advisor.isAvailable()) {
            throw new BusinessException("Selected advisor is currently marked unavailable.");
        }

        // If already assigned to this advisor, no-op
        if (project.getAssignedAdvisor() != null && project.getAssignedAdvisor().getId().equals(advisorId)) {
            throw new BusinessException("This advisor is already assigned to project " + project.getProjectCode() + ".");
        }

        long currentLoad = projectRepository.countByAssignedAdvisorId(advisor.getId());
        if (currentLoad >= advisor.getMaxTeamCapacity()) {
            throw new BusinessException("Advisor " + advisor.getUser().getFullName() + " has reached maximum supervision capacity ("
                    + currentLoad + "/" + advisor.getMaxTeamCapacity() + ").");
        }

        // Deactivate prior active assignment if reassigning
        assignmentRepository.findByProjectIdAndActiveTrue(project.getId()).ifPresent(prev -> {
            prev.setActive(false);
            prev.setUnassignedAt(LocalDateTime.now());
            assignmentRepository.save(prev);
        });

        AdvisorAssignment assignment = new AdvisorAssignment();
        assignment.setProject(project);
        assignment.setAdvisor(advisor);
        assignment.setAssignedByUser(deptHead);
        assignment.setActive(true);
        assignment.setRationale(rationale != null && !rationale.isBlank() ? rationale.trim() : "Assigned by Department Head");
        assignmentRepository.save(assignment);

        project.setAssignedAdvisor(advisor);
        projectRepository.save(project);

        notificationService.notifyUser(advisor.getUser(),
                "New Supervision Assignment: " + project.getProjectCode(),
                "You have been assigned as academic advisor for '" + project.getTitle() + "' (" + project.getTeam().getTeamName() + ").",
                NotificationCategory.ADVISOR,
                "/advisor/teams");

        List<User> teamUsers = membershipRepository.findByTeamIdAndActiveTrueOrderByJoinedAtAsc(project.getTeam().getId())
                .stream().map(m -> m.getStudent().getUser()).toList();
        notificationService.notifyUsers(teamUsers,
                "Academic Advisor Assigned",
                advisor.getUser().getFullName() + " (" + advisor.getSpecialization() + ") has been assigned to your project.",
                NotificationCategory.ADVISOR,
                "/student/dashboard");

        auditLogService.log(deptHead.getId(), deptHead.getEmail(), "ADVISOR_ASSIGNED",
                "Project", String.valueOf(project.getId()),
                "Assigned advisor " + advisor.getEmployeeId() + " (" + advisor.getUser().getFullName() + ")");
    }
}
