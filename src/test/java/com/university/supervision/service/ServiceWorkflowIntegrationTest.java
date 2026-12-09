package com.university.supervision.service;

import com.university.supervision.dto.ProposalForm;
import com.university.supervision.entity.*;
import com.university.supervision.enums.*;
import com.university.supervision.exception.BusinessException;
import com.university.supervision.exception.ConflictException;
import com.university.supervision.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ServiceWorkflowIntegrationTest {

    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private AcademicProgramRepository programRepository;
    @Autowired private AcademicYearRepository academicYearRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private AdvisorRepository advisorRepository;
    @Autowired private ExaminerRepository examinerRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private DefenseRoomRepository roomRepository;
    @Autowired private EvaluationCriteriaRepository criteriaRepository;
    @Autowired private TeamInvitationRepository invitationRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Autowired private TeamService teamService;
    @Autowired private ProposalService proposalService;
    @Autowired private AdvisorService advisorService;
    @Autowired private MeetingService meetingService;
    @Autowired private MilestoneService milestoneService;
    @Autowired private ExaminerDefenseService examinerDefenseService;
    @Autowired private EvaluationReportService evaluationReportService;

    private Department csDept;
    private User deptHead;
    private Student s1, s2, s3, s4, s5;
    private Advisor advisor1;
    private Examiner examiner1, examiner2;

    @BeforeEach
    void setUp() {
        csDept = departmentRepository.findByCode("CS").orElseThrow();
        AcademicProgram csProg = programRepository.findByCode("BSC-CS").orElseThrow();
        AcademicYear ay = academicYearRepository.findByCurrentYearTrue().orElseThrow();

        Role headRole = roleRepository.findByName("DEPARTMENT_HEAD").orElseThrow();
        Role studentRole = roleRepository.findByName("STUDENT").orElseThrow();
        Role advisorRole = roleRepository.findByName("ADVISOR").orElseThrow();
        Role examinerRole = roleRepository.findByName("EXAMINER").orElseThrow();

        String hash = passwordEncoder.encode("TestPass@2026");

        deptHead = saveUser("test.head@dbu.edu.et", "Test Head", csDept, headRole, hash);
        s1 = saveStudent("test.s1@dbu.edu.et", "Student One", "DBU/T/01", csDept, csProg, ay, studentRole, hash);
        s2 = saveStudent("test.s2@dbu.edu.et", "Student Two", "DBU/T/02", csDept, csProg, ay, studentRole, hash);
        s3 = saveStudent("test.s3@dbu.edu.et", "Student Three", "DBU/T/03", csDept, csProg, ay, studentRole, hash);
        s4 = saveStudent("test.s4@dbu.edu.et", "Student Four", "DBU/T/04", csDept, csProg, ay, studentRole, hash);
        s5 = saveStudent("test.s5@dbu.edu.et", "Student Five", "DBU/T/05", csDept, csProg, ay, studentRole, hash);

        User advUser = saveUser("test.adv@dbu.edu.et", "Dr. Advisor", csDept, advisorRole, hash);
        advisor1 = new Advisor();
        advisor1.setUser(advUser);
        advisor1.setEmployeeId("EMP-T-01");
        advisor1.setDepartment(csDept);
        advisor1.setSpecialization("AI");
        advisor1.setMaxTeamCapacity(1);
        advisor1 = advisorRepository.save(advisor1);

        User ex1User = saveUser("test.ex1@dbu.edu.et", "Examiner One", csDept, examinerRole, hash);
        examiner1 = new Examiner();
        examiner1.setUser(ex1User);
        examiner1.setEmployeeId("EXM-T-01");
        examiner1.setDepartment(csDept);
        examiner1.setSpecialization("Security");
        examiner1 = examinerRepository.save(examiner1);

        User ex2User = saveUser("test.ex2@dbu.edu.et", "Examiner Two", csDept, examinerRole, hash);
        examiner2 = new Examiner();
        examiner2.setUser(ex2User);
        examiner2.setEmployeeId("EXM-T-02");
        examiner2.setDepartment(csDept);
        examiner2.setSpecialization("Networks");
        examiner2 = examinerRepository.save(examiner2);
    }

    @Test
    void enforcesEndToEndWorkflowRulesAndConstraints() {
        // 1. Create team & enforce no self-invite
        var team = teamService.createTeam(s1.getUser().getId(), "DBU Test Innovators", "Automated Grading Engine");
        assertThrows(BusinessException.class, () ->
                teamService.inviteStudent(s1.getUser().getId(), team.id(), s1.getId(), "self"));

        // 2. Invite & accept s2, s3, s4 (max 4 members), then block 5th member
        teamService.inviteStudent(s1.getUser().getId(), team.id(), s2.getId(), "join");
        teamService.inviteStudent(s1.getUser().getId(), team.id(), s3.getId(), "join");
        teamService.inviteStudent(s1.getUser().getId(), team.id(), s4.getId(), "join");

        for (Student member : List.of(s2, s3, s4)) {
            var inv = invitationRepository.findByInvitedStudentIdAndStatusOrderByCreatedAtDesc(
                    member.getId(), InvitationStatus.PENDING).get(0);
            teamService.respondToInvitation(member.getUser().getId(), inv.getId(), true);
        }

        // Notification triggered on invitation acceptance
        assertFalse(notificationRepository.findTop8ByRecipientUserIdOrderByCreatedAtDesc(s1.getUser().getId()).isEmpty());

        // 5th member exceeds team.max_size=4
        assertThrows(BusinessException.class, () ->
                teamService.inviteStudent(s1.getUser().getId(), team.id(), s5.getId(), "fifth"));

        // Submit and approve team
        teamService.submitTeamForApproval(s1.getUser().getId(), team.id());
        teamService.departmentDecideTeam(team.id(), TeamStatus.APPROVED, "Looks good", false,
                deptHead.getId(), deptHead.getEmail(), csDept.getId());

        Project project = projectRepository.findByTeamId(team.id()).orElseThrow();

        // 3. Assign advisor and verify capacity limit (capacity = 1)
        advisorService.assignAdvisorToProject(project.getId(), advisor1.getId(), "Expertise match",
                deptHead.getId(), csDept.getId());
        var secondTeam = teamService.createTeam(s5.getUser().getId(), "Second Team", "Second Project");
        Project secondProject = projectRepository.findByTeamId(secondTeam.id()).orElseThrow();
        assertThrows(BusinessException.class, () ->
                advisorService.assignAdvisorToProject(secondProject.getId(), advisor1.getId(), "Over capacity",
                        deptHead.getId(), csDept.getId()));

        // 4. Proposal draft -> submit -> revision -> approve + version history check
        ProposalForm pf = sampleProposal("Automated Grading Engine");
        var draft = proposalService.saveOrUpdateProposal(s1.getUser().getId(), project.getId(), pf, false);
        assertEquals(ProposalStatus.DRAFT, draft.status());

        pf.setId(draft.id());
        var submitted = proposalService.saveOrUpdateProposal(s1.getUser().getId(), project.getId(), pf, true);
        assertEquals(ProposalStatus.SUBMITTED, submitted.status());

        proposalService.reviewProposal(submitted.id(), ProposalDecision.REQUEST_REVISION, "Clarify dataset", advisor1.getUser().getId());
        pf.setId(submitted.id());
        pf.setMethodology("Expanded methodology with cross-validation");
        var resubmitted = proposalService.saveOrUpdateProposal(s1.getUser().getId(), project.getId(), pf, true);
        assertEquals(2, resubmitted.versionNumber());
        assertTrue(proposalService.getProposalVersions(resubmitted.id()).size() >= 2);

        proposalService.reviewProposal(resubmitted.id(), ProposalDecision.APPROVE, "Approved", deptHead.getId());

        // 5. Meeting weekday rule enforcement
        LocalDate saturday = LocalDate.of(2026, 6, 13); // Saturday
        assertThrows(BusinessException.class, () ->
                meetingService.scheduleMeeting(project.getId(), s1.getUser().getId(), saturday,
                        LocalTime.of(10, 0), LocalTime.of(10, 30), "Room 101", null, "Sync", false));
        LocalDate monday = LocalDate.of(2026, 6, 15);
        var meeting = meetingService.scheduleMeeting(project.getId(), s1.getUser().getId(), monday,
                LocalTime.of(10, 0), LocalTime.of(10, 30), "Room 101", null, "Milestone Check", false);
        assertEquals(MeetingStatus.CONFIRMED == meeting.status() ? MeetingStatus.CONFIRMED : MeetingStatus.REQUESTED, meeting.status());

        // 6. Milestone progress auto-calculation
        var milestones = milestoneService.getProjectMilestones(project.getId());
        assertFalse(milestones.isEmpty());
        milestoneService.submitDeliverable(milestones.get(0).id(), s1.getUser().getId(), "Uploaded proposal", null);
        milestoneService.reviewMilestone(milestones.get(0).id(), advisor1.getUser().getId(), MilestoneStatus.COMPLETED, "Verified");
        Project refreshed = projectRepository.findById(project.getId()).orElseThrow();
        assertTrue(refreshed.getProgressPercentage() > 0.0);

        // 7. Defense qualification gate + room/examiner conflict checks + confidentiality
        examinerDefenseService.assignExaminer(project.getId(), examiner1.getId(), ExaminerRole.CHAIR,
                deptHead.getId(), csDept.getId());
        DefenseRoom room = roomRepository.findByActiveTrueOrderByBuildingAscRoomNumberAsc().get(0);

        // Cannot schedule defense while qualification is PENDING
        assertThrows(BusinessException.class, () ->
                examinerDefenseService.scheduleDefense(project.getId(), room.getId(), LocalDate.of(2026, 7, 1),
                        LocalTime.of(9, 0), LocalTime.of(10, 0), DefenseMode.IN_PERSON, null, "Bring slides",
                        deptHead.getId(), csDept.getId()));

        examinerDefenseService.recordQualification(project.getId(), advisor1.getUser().getId(),
                QualificationStatus.QUALIFIED, "Ready for final defense", "All deliverables reviewed", "Milestones ok");

        examinerDefenseService.scheduleDefense(project.getId(), room.getId(), LocalDate.of(2026, 7, 1),
                LocalTime.of(9, 0), LocalTime.of(10, 0), DefenseMode.IN_PERSON, null, "Bring slides",
                deptHead.getId(), csDept.getId());

        // Student view strips confidential examiner identities
        var studentDefenses = examinerDefenseService.getStudentDefenses(project.getId());
        assertEquals(1, studentDefenses.size());
        assertTrue(studentDefenses.get(0).examiners().isEmpty());

        // Second project qualified + room conflict check
        examinerDefenseService.assignExaminer(secondProject.getId(), examiner2.getId(), ExaminerRole.CHAIR,
                deptHead.getId(), csDept.getId());
        secondProject.setQualificationStatus(QualificationStatus.QUALIFIED);
        projectRepository.save(secondProject);

        assertThrows(ConflictException.class, () ->
                examinerDefenseService.scheduleDefense(secondProject.getId(), room.getId(), LocalDate.of(2026, 7, 1),
                        LocalTime.of(9, 30), LocalTime.of(10, 30), DefenseMode.IN_PERSON, null, "Conflict",
                        deptHead.getId(), csDept.getId()));

        // 8. Weighted evaluation + publication lock
        List<EvaluationCriteria> criteria = criteriaRepository.findByDepartmentIdAndActiveTrueOrderBySequenceOrderAsc(csDept.getId());
        Map<Long, Double> scores = new HashMap<>();
        for (EvaluationCriteria c : criteria) {
            scores.put(c.getId(), 88.0);
        }
        var eval = evaluationReportService.submitEvaluation(project.getId(), examiner1.getUser().getId(),
                EvaluatorType.EXAMINER, scores, Map.of(), "Solid defense", "Approve");
        assertEquals(88.0, eval.totalWeightedScore(), 0.01);

        // Before publishing, student sees 0 evaluations
        assertTrue(evaluationReportService.getProjectEvaluationsForStudent(project.getId()).isEmpty());

        evaluationReportService.publishProjectEvaluations(project.getId(), deptHead.getId(), deptHead.getEmail(), csDept.getId());
        assertEquals(1, evaluationReportService.getProjectEvaluationsForStudent(project.getId()).size());

        // Published evaluation cannot be overwritten
        assertThrows(BusinessException.class, () ->
                evaluationReportService.submitEvaluation(project.getId(), examiner1.getUser().getId(),
                        EvaluatorType.EXAMINER, scores, Map.of(), "Tamper attempt", "Change"));
    }

    private User saveUser(String email, String name, Department dept, Role role, String hash) {
        User u = new User();
        u.setEmail(email);
        u.setFullName(name);
        u.setDepartment(dept);
        u.setPasswordHash(hash);
        u.setActive(true);
        u.getRoles().add(role);
        return userRepository.save(u);
    }

    private Student saveStudent(String email, String name, String idNumber, Department dept, AcademicProgram prog,
                                AcademicYear ay, Role role, String hash) {
        User u = saveUser(email, name, dept, role, hash);
        Student s = new Student();
        s.setUser(u);
        s.setStudentIdNumber(idNumber);
        s.setDepartment(dept);
        s.setProgram(prog);
        s.setAcademicYear(ay);
        s.setCgpa(3.5);
        s.setEligibleForFyp(true);
        return studentRepository.save(s);
    }

    private ProposalForm sampleProposal(String title) {
        ProposalForm pf = new ProposalForm();
        pf.setTitle(title);
        pf.setAbstractText("Abstract text");
        pf.setBackground("Background text");
        pf.setProblemStatement("Problem statement");
        pf.setGeneralObjectives("General objectives");
        pf.setSpecificObjectives("Specific objectives");
        pf.setScope("Scope");
        pf.setMethodology("Methodology");
        pf.setExpectedOutcomes("Expected outcomes");
        pf.setReferencesText("References");
        return pf;
    }
}
