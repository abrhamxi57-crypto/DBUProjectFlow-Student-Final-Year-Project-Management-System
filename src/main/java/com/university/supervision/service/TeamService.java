package com.university.supervision.service;

import com.university.supervision.dto.TeamDto;
import com.university.supervision.dto.WorkflowDtos.InvitationDto;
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
import java.util.Optional;

@Service
public class TeamService {

    private final StudentRepository studentRepository;
    private final ProjectTeamRepository teamRepository;
    private final TeamMembershipRepository membershipRepository;
    private final TeamInvitationRepository invitationRepository;
    private final ProjectRepository projectRepository;
    private final AcademicYearRepository academicYearRepository;
    private final SemesterRepository semesterRepository;
    private final SystemSettingService settingService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final DtoMapper dtoMapper;

    public TeamService(StudentRepository studentRepository,
                       ProjectTeamRepository teamRepository,
                       TeamMembershipRepository membershipRepository,
                       TeamInvitationRepository invitationRepository,
                       ProjectRepository projectRepository,
                       AcademicYearRepository academicYearRepository,
                       SemesterRepository semesterRepository,
                       SystemSettingService settingService,
                       NotificationService notificationService,
                       AuditLogService auditLogService,
                       DtoMapper dtoMapper) {
        this.studentRepository = studentRepository;
        this.teamRepository = teamRepository;
        this.membershipRepository = membershipRepository;
        this.invitationRepository = invitationRepository;
        this.projectRepository = projectRepository;
        this.academicYearRepository = academicYearRepository;
        this.semesterRepository = semesterRepository;
        this.settingService = settingService;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.dtoMapper = dtoMapper;
    }

    @Transactional(readOnly = true)
    public Student getStudentByUserId(Long userId) {
        return studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found."));
    }

    @Transactional(readOnly = true)
    public Optional<TeamDto> getActiveTeamForStudent(Long userId) {
        Student student = getStudentByUserId(userId);
        AcademicYear currentYear = academicYearRepository.findByCurrentYearTrue().orElse(null);
        Optional<TeamMembership> membership = currentYear != null
                ? membershipRepository.findActiveByStudentAndAcademicYear(student.getId(), currentYear.getId())
                : membershipRepository.findActiveByStudentId(student.getId()).stream().findFirst();

        return membership.map(tm -> toTeamDto(tm.getTeam()));
    }

    @Transactional(readOnly = true)
    public TeamDto getTeamDto(Long teamId) {
        ProjectTeam team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Project team not found."));
        return toTeamDto(team);
    }

    @Transactional(readOnly = true)
    public List<TeamDto> getDepartmentTeams(Long departmentId) {
        return teamRepository.findByDepartmentIdOrderByCreatedAtDesc(departmentId)
                .stream().map(this::toTeamDto).toList();
    }

    @Transactional(readOnly = true)
    public List<Student> getEligibleInviteCandidates(Long studentUserId) {
        Student me = getStudentByUserId(studentUserId);
        return studentRepository.findByDepartmentIdAndAcademicYearIdOrderByUserFullNameAsc(
                        me.getDepartment().getId(), me.getAcademicYear().getId())
                .stream()
                .filter(s -> !s.getId().equals(me.getId()) && s.isEligibleForFyp())
                .filter(s -> membershipRepository.findActiveByStudentAndAcademicYear(s.getId(), me.getAcademicYear().getId()).isEmpty())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<InvitationDto> getPendingInvitationsForStudent(Long userId) {
        Student student = getStudentByUserId(userId);
        return invitationRepository.findByInvitedStudentIdAndStatusOrderByCreatedAtDesc(student.getId(), InvitationStatus.PENDING)
                .stream().map(dtoMapper::toInvitationDto).toList();
    }

    @Transactional(readOnly = true)
    public List<InvitationDto> getTeamInvitations(Long teamId) {
        return invitationRepository.findByTeamIdOrderByCreatedAtDesc(teamId)
                .stream().map(dtoMapper::toInvitationDto).toList();
    }

    @Transactional
    public TeamDto createTeam(Long leaderUserId, String teamName, String initialProjectTitle) {
        Student leader = getStudentByUserId(leaderUserId);
        if (!leader.isEligibleForFyp()) {
            throw new BusinessException("You are currently marked ineligible for Final-Year Project registration.");
        }
        Department dept = leader.getDepartment();
        enforceFormationDeadline(dept);

        AcademicYear currentYear = academicYearRepository.findByCurrentYearTrue()
                .orElseThrow(() -> new BusinessException("No active academic year found."));
        Semester currentSemester = semesterRepository.findByCurrentSemesterTrue()
                .orElseThrow(() -> new BusinessException("No active semester found."));

        if (membershipRepository.findActiveByStudentAndAcademicYear(leader.getId(), currentYear.getId()).isPresent()) {
            throw new BusinessException("You already belong to an active project team in " + currentYear.getYearCode() + ".");
        }
        if (teamName == null || teamName.trim().length() < 3) {
            throw new BusinessException("Team name must be at least 3 characters.");
        }

        long seq = teamRepository.countByDepartmentId(dept.getId()) + 1;
        String yearSuffix = currentYear.getYearCode().substring(0, 4);
        String code = String.format("DBU-%s-%s-%03d", dept.getCode(), yearSuffix, seq);
        while (teamRepository.existsByTeamCode(code)) {
            seq++;
            code = String.format("DBU-%s-%s-%03d", dept.getCode(), yearSuffix, seq);
        }

        ProjectTeam team = new ProjectTeam();
        team.setTeamCode(code);
        team.setTeamName(teamName.trim());
        team.setDepartment(dept);
        team.setAcademicYear(currentYear);
        team.setSemester(currentSemester);
        team.setLeaderStudent(leader);
        team.setStatus(TeamStatus.FORMING);
        team = teamRepository.save(team);

        TeamMembership membership = new TeamMembership();
        membership.setTeam(team);
        membership.setStudent(leader);
        membership.setActive(true);
        membershipRepository.save(membership);

        Project project = new Project();
        project.setProjectCode(code.replace("DBU-", "PRJ-"));
        project.setTeam(team);
        project.setDepartment(dept);
        project.setAcademicYear(currentYear);
        project.setTitle((initialProjectTitle != null && !initialProjectTitle.isBlank())
                ? initialProjectTitle.trim() : team.getTeamName() + " — Final-Year Project");
        project.setStatus(ProjectStatus.PROPOSAL_STAGE);
        project.setProgressPercentage(0.0);
        project.setQualificationStatus(QualificationStatus.PENDING);
        projectRepository.save(project);

        auditLogService.log(leaderUserId, leader.getUser().getEmail(), "TEAM_CREATED",
                "ProjectTeam", String.valueOf(team.getId()), "Created team " + team.getTeamCode());
        return toTeamDto(team);
    }

    @Transactional
    public void inviteStudent(Long inviterUserId, Long teamId, Long invitedStudentId, String message) {
        Student inviter = getStudentByUserId(inviterUserId);
        ProjectTeam team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found."));

        if (!team.getLeaderStudent().getId().equals(inviter.getId())) {
            throw new UnauthorizedAccessException("Only the team leader can send team invitations.");
        }
        enforceFormationDeadline(team.getDepartment());

        if (inviter.getId().equals(invitedStudentId)) {
            throw new BusinessException("You cannot invite yourself to your own team.");
        }
        Student target = studentRepository.findById(invitedStudentId)
                .orElseThrow(() -> new ResourceNotFoundException("Invited student not found."));
        if (!target.isEligibleForFyp()) {
            throw new BusinessException("Selected student is not eligible for Final-Year Project registration.");
        }
        if (!target.getDepartment().getId().equals(team.getDepartment().getId())) {
            throw new BusinessException("Students can only join teams within their own department.");
        }
        int maxMembers = settingService.getInt("team.max_size", 4);
        long activeCount = membershipRepository.countByTeamIdAndActiveTrue(team.getId());
        if (activeCount >= maxMembers) {
            throw new BusinessException("Team has reached the maximum limit of " + maxMembers + " members.");
        }
        if (membershipRepository.findActiveByStudentAndAcademicYear(target.getId(), team.getAcademicYear().getId()).isPresent()) {
            throw new BusinessException(target.getUser().getFullName() + " already belongs to an active project team.");
        }
        if (invitationRepository.existsByTeamIdAndInvitedStudentIdAndStatus(team.getId(), target.getId(), InvitationStatus.PENDING)) {
            throw new BusinessException("An active invitation has already been sent to this student.");
        }

        TeamInvitation inv = new TeamInvitation();
        inv.setTeam(team);
        inv.setInvitedStudent(target);
        inv.setInvitedByStudent(inviter);
        inv.setStatus(InvitationStatus.PENDING);
        inv.setMessage(message);
        invitationRepository.save(inv);

        notificationService.notifyUser(target.getUser(),
                "Project Team Invitation: " + team.getTeamName(),
                inviter.getUser().getFullName() + " invited you to join team " + team.getTeamCode() + ".",
                NotificationCategory.TEAM,
                "/student/team");
    }

    @Transactional
    public void respondToInvitation(Long studentUserId, Long invitationId, boolean accept) {
        Student student = getStudentByUserId(studentUserId);
        TeamInvitation inv = invitationRepository.findById(invitationId)
                .orElseThrow(() -> new ResourceNotFoundException("Invitation not found."));
        if (!inv.getInvitedStudent().getId().equals(student.getId())) {
            throw new UnauthorizedAccessException("You cannot respond to another student's invitation.");
        }
        if (inv.getStatus() != InvitationStatus.PENDING) {
            throw new BusinessException("This invitation has already been responded to.");
        }

        ProjectTeam team = inv.getTeam();
        if (accept) {
            enforceFormationDeadline(team.getDepartment());
            if (membershipRepository.findActiveByStudentAndAcademicYear(student.getId(), team.getAcademicYear().getId()).isPresent()) {
                throw new BusinessException("You are already an active member of another team this academic year.");
            }
            int maxMembers = settingService.getInt("team.max_size", 4);
            if (membershipRepository.countByTeamIdAndActiveTrue(team.getId()) >= maxMembers) {
                throw new BusinessException("This team has already reached the maximum size of " + maxMembers + " members.");
            }
            TeamMembership membership = membershipRepository.findByTeamIdAndStudentId(team.getId(), student.getId())
                    .orElseGet(TeamMembership::new);
            membership.setTeam(team);
            membership.setStudent(student);
            membership.setActive(true);
            membership.setJoinedAt(LocalDateTime.now());
            membership.setLeftAt(null);
            membershipRepository.save(membership);

            inv.setStatus(InvitationStatus.ACCEPTED);
            inv.setRespondedAt(LocalDateTime.now());
            invitationRepository.save(inv);

            notificationService.notifyUser(team.getLeaderStudent().getUser(),
                    "Team Invitation Accepted",
                    student.getUser().getFullName() + " joined team " + team.getTeamCode() + ".",
                    NotificationCategory.TEAM,
                    "/student/team");
        } else {
            inv.setStatus(InvitationStatus.REJECTED);
            inv.setRespondedAt(LocalDateTime.now());
            invitationRepository.save(inv);

            notificationService.notifyUser(team.getLeaderStudent().getUser(),
                    "Team Invitation Declined",
                    student.getUser().getFullName() + " declined the invitation to team " + team.getTeamCode() + ".",
                    NotificationCategory.TEAM,
                    "/student/team");
        }
    }

    @Transactional
    public void changeTeamLeader(Long requesterUserId, Long teamId, Long newLeaderStudentId) {
        Student requester = getStudentByUserId(requesterUserId);
        ProjectTeam team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found."));
        if (!team.getLeaderStudent().getId().equals(requester.getId())) {
            throw new UnauthorizedAccessException("Only the current team leader can transfer team leadership.");
        }
        TeamMembership membership = membershipRepository.findByTeamIdAndStudentId(teamId, newLeaderStudentId)
                .filter(TeamMembership::isActive)
                .orElseThrow(() -> new BusinessException("Selected student is not an active member of this team."));
        team.setLeaderStudent(membership.getStudent());
        teamRepository.save(team);

        auditLogService.log(requesterUserId, requester.getUser().getEmail(), "TEAM_LEADER_CHANGED",
                "ProjectTeam", String.valueOf(team.getId()),
                "Transferred leadership to " + membership.getStudent().getUser().getFullName());
    }

    @Transactional
    public void submitTeamForApproval(Long requesterUserId, Long teamId) {
        Student requester = getStudentByUserId(requesterUserId);
        ProjectTeam team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found."));
        if (!team.getLeaderStudent().getId().equals(requester.getId())) {
            throw new UnauthorizedAccessException("Only the team leader can submit the team for departmental approval.");
        }
        int minMembers = settingService.getInt("team.min_size", 3);
        int maxMembers = settingService.getInt("team.max_size", 4);
        long count = membershipRepository.countByTeamIdAndActiveTrue(team.getId());
        if (count < minMembers || count > maxMembers) {
            throw new BusinessException("A team must have between " + minMembers + " and " + maxMembers + " active members before submission (current: " + count + ").");
        }
        team.setStatus(TeamStatus.PENDING_APPROVAL);
        teamRepository.save(team);
        auditLogService.log(requesterUserId, requester.getUser().getEmail(), "TEAM_SUBMITTED_FOR_APPROVAL",
                "ProjectTeam", String.valueOf(team.getId()), "Submitted team " + team.getTeamCode());
    }

    @Transactional
    public void departmentDecideTeam(Long teamId, TeamStatus decision, String remarks, boolean allowException,
                                     Long deptHeadUserId, String deptHeadEmail, Long deptHeadDeptId) {
        ProjectTeam team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found."));
        if (deptHeadDeptId != null && !team.getDepartment().getId().equals(deptHeadDeptId)) {
            throw new UnauthorizedAccessException("Cannot manage teams outside your department.");
        }
        if (decision == TeamStatus.APPROVED && !allowException) {
            int minMembers = settingService.getInt("team.min_size", 3);
            int maxMembers = settingService.getInt("team.max_size", 4);
            long count = membershipRepository.countByTeamIdAndActiveTrue(team.getId());
            if (count < minMembers || count > maxMembers) {
                throw new BusinessException("Team has " + count + " members. Enable exceptional override or require " + minMembers + "–" + maxMembers + " members.");
            }
        }
        team.setStatus(decision);
        team.setDepartmentRemarks(remarks);
        teamRepository.save(team);

        List<User> members = membershipRepository.findByTeamIdAndActiveTrueOrderByJoinedAtAsc(team.getId())
                .stream().map(m -> m.getStudent().getUser()).toList();
        notificationService.notifyUsers(members,
                "Team Status Updated: " + decision.name(),
                "Department review for " + team.getTeamCode() + ": " + (remarks != null ? remarks : decision.name()),
                NotificationCategory.TEAM,
                "/student/team");
        auditLogService.log(deptHeadUserId, deptHeadEmail, "TEAM_" + decision.name(),
                "ProjectTeam", String.valueOf(team.getId()),
                "Remarks: " + remarks + " | Exceptional override: " + allowException);
    }

    private void enforceFormationDeadline(Department dept) {
        if (dept.getTeamFormationDeadline() != null && LocalDate.now().isAfter(dept.getTeamFormationDeadline())) {
            throw new BusinessException("Team formation closed on " + dept.getTeamFormationDeadline() + " for " + dept.getName() + ".");
        }
    }

    private TeamDto toTeamDto(ProjectTeam t) {
        List<TeamMembership> activeMembers = membershipRepository.findByTeamIdAndActiveTrueOrderByJoinedAtAsc(t.getId());
        return dtoMapper.toTeamDto(t, activeMembers);
    }
}
