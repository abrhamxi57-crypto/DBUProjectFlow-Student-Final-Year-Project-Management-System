package com.university.supervision.config;

import com.university.supervision.entity.*;
import com.university.supervision.enums.*;
import com.university.supervision.repository.*;
import com.university.supervision.service.NotificationService;
import com.university.supervision.service.ProposalService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Component
@ConditionalOnProperty(name = "app.seed.demo", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final DepartmentRepository departmentRepository;
    private final AcademicProgramRepository programRepository;
    private final AcademicYearRepository academicYearRepository;
    private final SemesterRepository semesterRepository;
    private final StudentRepository studentRepository;
    private final AdvisorRepository advisorRepository;
    private final ExaminerRepository examinerRepository;
    private final ProjectTeamRepository teamRepository;
    private final TeamMembershipRepository membershipRepository;
    private final ProjectRepository projectRepository;
    private final ProjectProposalRepository proposalRepository;
    private final ProposalReviewRepository proposalReviewRepository;
    private final AdvisorAssignmentRepository advisorAssignmentRepository;
    private final SupervisionMeetingRepository meetingRepository;
    private final PlagiarismCheckRepository plagiarismRepository;
    private final ExaminerAssignmentRepository examinerAssignmentRepository;
    private final DefenseQualificationRepository qualificationRepository;
    private final DefenseRoomRepository roomRepository;
    private final DefenseRepository defenseRepository;
    private final ProposalService proposalService;
    private final NotificationService notificationService;
    private final PasswordEncoder passwordEncoder;

    public DemoDataSeeder(UserRepository userRepository,
                          RoleRepository roleRepository,
                          DepartmentRepository departmentRepository,
                          AcademicProgramRepository programRepository,
                          AcademicYearRepository academicYearRepository,
                          SemesterRepository semesterRepository,
                          StudentRepository studentRepository,
                          AdvisorRepository advisorRepository,
                          ExaminerRepository examinerRepository,
                          ProjectTeamRepository teamRepository,
                          TeamMembershipRepository membershipRepository,
                          ProjectRepository projectRepository,
                          ProjectProposalRepository proposalRepository,
                          ProposalReviewRepository proposalReviewRepository,
                          AdvisorAssignmentRepository advisorAssignmentRepository,
                          SupervisionMeetingRepository meetingRepository,
                          PlagiarismCheckRepository plagiarismRepository,
                          ExaminerAssignmentRepository examinerAssignmentRepository,
                          DefenseQualificationRepository qualificationRepository,
                          DefenseRoomRepository roomRepository,
                          DefenseRepository defenseRepository,
                          ProposalService proposalService,
                          NotificationService notificationService,
                          PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.departmentRepository = departmentRepository;
        this.programRepository = programRepository;
        this.academicYearRepository = academicYearRepository;
        this.semesterRepository = semesterRepository;
        this.studentRepository = studentRepository;
        this.advisorRepository = advisorRepository;
        this.examinerRepository = examinerRepository;
        this.teamRepository = teamRepository;
        this.membershipRepository = membershipRepository;
        this.projectRepository = projectRepository;
        this.proposalRepository = proposalRepository;
        this.proposalReviewRepository = proposalReviewRepository;
        this.advisorAssignmentRepository = advisorAssignmentRepository;
        this.meetingRepository = meetingRepository;
        this.plagiarismRepository = plagiarismRepository;
        this.examinerAssignmentRepository = examinerAssignmentRepository;
        this.qualificationRepository = qualificationRepository;
        this.roomRepository = roomRepository;
        this.defenseRepository = defenseRepository;
        this.proposalService = proposalService;
        this.notificationService = notificationService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        Role adminRole = roleRepository.findByName("ADMIN").orElseThrow();
        Role headRole = roleRepository.findByName("DEPARTMENT_HEAD").orElseThrow();
        Role studentRole = roleRepository.findByName("STUDENT").orElseThrow();
        Role advisorRole = roleRepository.findByName("ADVISOR").orElseThrow();
        Role examinerRole = roleRepository.findByName("EXAMINER").orElseThrow();

        Department csDept = departmentRepository.findByCode("CS").orElseThrow();
        Department seDept = departmentRepository.findByCode("SE").orElseThrow();
        Department itDept = departmentRepository.findByCode("IT").orElseThrow();

        AcademicProgram csProg = programRepository.findByCode("BSC-CS").orElseThrow();
        AcademicProgram seProg = programRepository.findByCode("BSC-SE").orElseThrow();

        AcademicYear currentYear = academicYearRepository.findByCurrentYearTrue().orElseThrow();
        Semester currentSemester = semesterRepository.findByCurrentSemesterTrue().orElseThrow();

        String demoHash = passwordEncoder.encode("Demo@2026!");

        // System Administrator
        User admin = createUser("admin@dbu.edu.et", "Samuel Kebede", "+251-911-000101", null, adminRole, demoHash);

        // Department Heads
        User headCs = createUser("head.cs@dbu.edu.et", "Dr. Tesfaye Worku", "+251-911-000102", csDept, headRole, demoHash);
        createUser("head.se@dbu.edu.et", "Dr. Mulugeta Alemu", "+251-911-000103", seDept, headRole, demoHash);

        // Advisors
        User adv1User = createUser("dr.dawit@dbu.edu.et", "Dr. Dawit Hailu", "+251-911-100201", csDept, advisorRole, demoHash);
        Advisor adv1 = createAdvisor(adv1User, "DBU-ADV-101", csDept, "Distributed Systems & Cloud Computing", "Associate Professor", 9, 4);

        User adv2User = createUser("ms.tigist@dbu.edu.et", "Tigist Bekele", "+251-911-100202", csDept, advisorRole, demoHash);
        Advisor adv2 = createAdvisor(adv2User, "DBU-ADV-102", csDept, "Machine Learning & Amharic NLP", "Lecturer", 12, 3);

        User adv3User = createUser("mr.bereket@dbu.edu.et", "Bereket Tadesse", "+251-911-100203", seDept, advisorRole, demoHash);
        createAdvisor(adv3User, "DBU-ADV-201", seDept, "Enterprise Software Architecture", "Assistant Professor", 10, 4);

        // Examiners
        User ex1User = createUser("dr.selam@dbu.edu.et", "Dr. Selamawit Girma", "+251-911-200301", csDept, examinerRole, demoHash);
        Examiner ex1 = createExaminer(ex1User, "DBU-EXM-301", csDept, "Data Engineering & AI Security", "Associate Professor", 6, false);

        User ex2User = createUser("prof.getachew@dbu.edu.et", "Prof. Getachew Lemma", "+251-911-200302", itDept, examinerRole, demoHash);
        Examiner ex2 = createExaminer(ex2User, "DBU-EXM-302", itDept, "Network Security & Systems", "Professor", 6, true);

        // CS Students (Team 1: 4 members, active supervision & qualified)
        Student s1 = createStudent(createUser("abebe.t@dbu.edu.et", "Abebe Tesfaye", "+251-922-300401", csDept, studentRole, demoHash),
                "DBU/CS/1401/15", csDept, csProg, currentYear, 3.72);
        Student s2 = createStudent(createUser("mekdes.a@dbu.edu.et", "Mekdes Abebe", "+251-922-300402", csDept, studentRole, demoHash),
                "DBU/CS/1402/15", csDept, csProg, currentYear, 3.65);
        Student s3 = createStudent(createUser("yonas.b@dbu.edu.et", "Yonas Berhanu", "+251-922-300403", csDept, studentRole, demoHash),
                "DBU/CS/1403/15", csDept, csProg, currentYear, 3.51);
        Student s4 = createStudent(createUser("sara.g@dbu.edu.et", "Sara Getnet", "+251-922-300404", csDept, studentRole, demoHash),
                "DBU/CS/1404/15", csDept, csProg, currentYear, 3.84);

        // Additional CS students (Team 2 + free candidate for invitations)
        Student s5 = createStudent(createUser("hasset.k@dbu.edu.et", "Hasset Kassahun", "+251-922-300405", csDept, studentRole, demoHash),
                "DBU/CS/1405/15", csDept, csProg, currentYear, 3.60);
        Student s6 = createStudent(createUser("dawit.m@dbu.edu.et", "Dawit Mengistu", "+251-922-300406", csDept, studentRole, demoHash),
                "DBU/CS/1406/15", csDept, csProg, currentYear, 3.44);
        Student s7 = createStudent(createUser("rahel.s@dbu.edu.et", "Rahel Solomon", "+251-922-300407", csDept, studentRole, demoHash),
                "DBU/CS/1407/15", csDept, csProg, currentYear, 3.58);
        createStudent(createUser("nathnael.d@dbu.edu.et", "Nathnael Desta", "+251-922-300408", csDept, studentRole, demoHash),
                "DBU/CS/1408/15", csDept, csProg, currentYear, 3.49);

        // SE student sample
        createStudent(createUser("kaleb.z@dbu.edu.et", "Kaleb Zenebe", "+251-922-400501", seDept, studentRole, demoHash),
                "DBU/SE/1401/15", seDept, seProg, currentYear, 3.68);

        // Team 1 (CS) - Approved, Active Supervision, Qualified & Scheduled Defense
        ProjectTeam team1 = new ProjectTeam();
        team1.setTeamCode("DBU-CS-2026-001");
        team1.setTeamName("Shewa AgriTech AI");
        team1.setDepartment(csDept);
        team1.setAcademicYear(currentYear);
        team1.setSemester(currentSemester);
        team1.setLeaderStudent(s1);
        team1.setStatus(TeamStatus.APPROVED);
        team1.setDepartmentRemarks("Team composition verified and approved by Computer Science Department.");
        team1 = teamRepository.save(team1);

        for (Student m : List.of(s1, s2, s3, s4)) {
            TeamMembership tm = new TeamMembership();
            tm.setTeam(team1);
            tm.setStudent(m);
            tm.setActive(true);
            membershipRepository.save(tm);
        }

        Project p1 = new Project();
        p1.setProjectCode("PRJ-CS-2026-001");
        p1.setTeam(team1);
        p1.setDepartment(csDept);
        p1.setAcademicYear(currentYear);
        p1.setTitle("Amharic Crop Disease Advisory System Using Lightweight Vision Transformers");
        p1.setStatus(ProjectStatus.DEFENSE_READY);
        p1.setAssignedAdvisor(adv1);
        p1.setQualificationStatus(QualificationStatus.QUALIFIED);
        p1 = projectRepository.save(p1);

        AdvisorAssignment aa1 = new AdvisorAssignment();
        aa1.setProject(p1);
        aa1.setAdvisor(adv1);
        aa1.setAssignedByUser(headCs);
        aa1.setActive(true);
        aa1.setRationale("Strong alignment with Dr. Dawit's distributed edge-AI expertise.");
        advisorAssignmentRepository.save(aa1);

        ProjectProposal prop1 = new ProjectProposal();
        prop1.setProject(p1);
        prop1.setTeam(team1);
        prop1.setVersionNumber(1);
        prop1.setTitle(p1.getTitle());
        prop1.setAbstractText("This project designs an offline-capable mobile and web advisory platform that diagnoses highland barley and wheat leaf diseases in North Shewa using quantized vision transformers paired with Amharic voice/text treatment guidance.");
        prop1.setBackground("Smallholder farmers around Debre Berhan face recurring crop yield losses from yellow rust and leaf blotch due to limited rapid diagnostic access.");
        prop1.setProblemStatement("Existing plant disease classifiers require reliable cloud connectivity and provide English-only output unsuitable for local agricultural extension workflows.");
        prop1.setGeneralObjectives("Develop an accurate, low-latency, Amharic-localized crop disease diagnostic and advisory system.");
        prop1.setSpecificObjectives("1) Curate and augment a regional leaf image dataset; 2) Train and quantize a MobileViT classifier; 3) Build an offline-first advisory interface with Amharic guidance.");
        prop1.setScope("Covers highland barley and wheat diseases common in North Shewa Zone with a web dashboard for agricultural extension officers.");
        prop1.setMethodology("Iterative agile engineering, dataset validation with DBU Agriculture Faculty, PyTorch quantization, and field usability evaluation.");
        prop1.setExpectedOutcomes("Validated diagnostic model (>90% F1) and deployable web/mobile advisory prototype.");
        prop1.setReferencesText("1. Dosovitskiy et al., An Image is Worth 16x16 Words (ICLR 2021).\n2. Ethiopian Institute of Agricultural Research Highland Cereal Guidelines.");
        prop1.setStatus(ProposalStatus.APPROVED);
        prop1.setSubmittedByUser(s1.getUser());
        prop1.setSubmittedAt(LocalDateTime.now().minusDays(45));
        prop1.setReviewedAt(LocalDateTime.now().minusDays(40));
        prop1 = proposalRepository.save(prop1);

        ProposalReview rev1 = new ProposalReview();
        rev1.setProposal(prop1);
        rev1.setReviewerUser(headCs);
        rev1.setDecision(ProposalDecision.APPROVE);
        rev1.setComments("Well-structured proposal addressing a high-impact regional problem. Approved for supervision.");
        proposalReviewRepository.save(rev1);

        proposalService.initializeDefaultMilestonesIfEmpty(p1);

        // Sample Supervision Meeting
        SupervisionMeeting meeting1 = new SupervisionMeeting();
        meeting1.setProject(p1);
        meeting1.setAdvisor(adv1);
        meeting1.setRequestedByUser(s1.getUser());
        meeting1.setMeetingDate(LocalDate.now().plusDays(2));
        meeting1.setStartTime(LocalTime.of(10, 0));
        meeting1.setEndTime(LocalTime.of(10, 30));
        meeting1.setDurationMinutes(30);
        meeting1.setLocation("Computing Block Room 304");
        meeting1.setAgenda("Final defense dry-run, test coverage review, and documentation sign-off.");
        meeting1.setStatus(MeetingStatus.CONFIRMED);
        meetingRepository.save(meeting1);

        // Sample Plagiarism Check
        PlagiarismCheck pc1 = new PlagiarismCheck();
        pc1.setProject(p1);
        pc1.setProvider("Manual Institutional Check");
        pc1.setSimilarityPercentage(11.4);
        pc1.setThresholdPercentage(25.0);
        pc1.setStatus(PlagiarismStatus.PASSED);
        pc1.setReportReference("DBU-PLAG-2026-001");
        pc1.setReviewerComments("Similarity index is well within the 25% institutional threshold.");
        pc1.setCheckedByUser(headCs);
        plagiarismRepository.save(pc1);

        // Defense Qualification Record
        DefenseQualification dq1 = new DefenseQualification();
        dq1.setProject(p1);
        dq1.setAdvisor(adv1);
        dq1.setStatus(QualificationStatus.QUALIFIED);
        dq1.setRecommendation("Team has completed implementation, testing, and plagiarism clearance. Recommended for final defense.");
        dq1.setComments("Strong prototype performance and complete documentation.");
        dq1.setSupportingEvidence("Milestones 1-8 verified; Plagiarism index 11.4%.");
        qualificationRepository.save(dq1);

        // Confidential Examiner Assignments
        ExaminerAssignment ea1 = new ExaminerAssignment();
        ea1.setProject(p1);
        ea1.setExaminer(ex1);
        ea1.setExaminerRole(ExaminerRole.CHAIR);
        ea1.setAssignedByUser(headCs);
        ea1.setActive(true);
        examinerAssignmentRepository.save(ea1);

        ExaminerAssignment ea2 = new ExaminerAssignment();
        ea2.setProject(p1);
        ea2.setExaminer(ex2);
        ea2.setExaminerRole(ExaminerRole.EXTERNAL);
        ea2.setAssignedByUser(headCs);
        ea2.setActive(true);
        examinerAssignmentRepository.save(ea2);

        // Defense Schedule
        DefenseRoom roomCs = roomRepository.findAll().stream()
                .filter(r -> r.getRoomNumber().startsWith("CS")).findFirst()
                .orElse(roomRepository.findAll().get(0));
        Defense def1 = new Defense();
        def1.setProject(p1);
        def1.setDefenseRoom(roomCs);
        def1.setDefenseDate(LocalDate.now().plusDays(5));
        def1.setStartTime(LocalTime.of(9, 0));
        def1.setEndTime(LocalTime.of(10, 0));
        def1.setDefenseMode(DefenseMode.IN_PERSON);
        def1.setStatus(DefenseStatus.SCHEDULED);
        def1.setInstructions("Arrive 15 minutes early with presentation slides and live demo backup.");
        def1.setScheduledByUser(headCs);
        defenseRepository.save(def1);

        // Team 2 (CS) - Pending Proposal Review & Advisor Assignment
        ProjectTeam team2 = new ProjectTeam();
        team2.setTeamCode("DBU-CS-2026-002");
        team2.setTeamName("BlueNile Transit");
        team2.setDepartment(csDept);
        team2.setAcademicYear(currentYear);
        team2.setSemester(currentSemester);
        team2.setLeaderStudent(s5);
        team2.setStatus(TeamStatus.APPROVED);
        team2 = teamRepository.save(team2);

        for (Student m : List.of(s5, s6, s7)) {
            TeamMembership tm = new TeamMembership();
            tm.setTeam(team2);
            tm.setStudent(m);
            tm.setActive(true);
            membershipRepository.save(tm);
        }

        Project p2 = new Project();
        p2.setProjectCode("PRJ-CS-2026-002");
        p2.setTeam(team2);
        p2.setDepartment(csDept);
        p2.setAcademicYear(currentYear);
        p2.setTitle("Real-Time Regional Bus Telemetry and Commuter Dispatch Portal");
        p2.setStatus(ProjectStatus.PROPOSAL_STAGE);
        p2.setAssignedAdvisor(adv2);
        p2.setQualificationStatus(QualificationStatus.PENDING);
        p2 = projectRepository.save(p2);

        AdvisorAssignment aa2 = new AdvisorAssignment();
        aa2.setProject(p2);
        aa2.setAdvisor(adv2);
        aa2.setAssignedByUser(headCs);
        aa2.setActive(true);
        aa2.setRationale("Initial assignment for proposal supervision.");
        advisorAssignmentRepository.save(aa2);

        ProjectProposal prop2 = new ProjectProposal();
        prop2.setProject(p2);
        prop2.setTeam(team2);
        prop2.setVersionNumber(1);
        prop2.setTitle(p2.getTitle());
        prop2.setAbstractText("Designs a GPS-enabled transit monitoring and passenger seat reservation platform tailored for Debre Berhan–Addis Ababa intercity routes.");
        prop2.setBackground("Regional bus commuters experience unpredictable departure schedules and lack transparent seat availability updates.");
        prop2.setProblemStatement("Current terminal dispatch logs remain paper-based, preventing real-time arrival estimation.");
        prop2.setGeneralObjectives("Build a resilient bus telemetry, dispatch scheduling, and commuter notification portal.");
        prop2.setSpecificObjectives("1) Implement telemetry ingestion APIs; 2) Build dispatcher console; 3) Deliver low-bandwidth passenger schedule tracking.");
        prop2.setScope("Covers Debre Berhan Main Terminal routes and registered transport cooperatives.");
        prop2.setMethodology("Modular REST + server-rendered dashboard architecture with simulated GPS telemetry testing.");
        prop2.setExpectedOutcomes("Working dispatch system reducing passenger waiting uncertainty.");
        prop2.setReferencesText("1. Federal Transport Authority Digital Dispatch Standards.");
        prop2.setStatus(ProposalStatus.SUBMITTED);
        prop2.setSubmittedByUser(s5.getUser());
        prop2.setSubmittedAt(LocalDateTime.now().minusDays(2));
        proposalRepository.save(prop2);

        // Welcome notifications
        notificationService.notifyUser(headCs,
                "Proposal Pending Review: PRJ-CS-2026-002",
                "BlueNile Transit submitted a new proposal for departmental review.",
                NotificationCategory.PROPOSAL,
                "/department/proposals");
        notificationService.notifyUser(s1.getUser(),
                "Final Defense Scheduled",
                "Your team defense is scheduled in " + roomCs.getBuilding() + " " + roomCs.getRoomNumber() + ".",
                NotificationCategory.DEFENSE,
                "/student/defense");
    }

    private User createUser(String email, String fullName, String phone, Department dept, Role role, String passwordHash) {
        User u = new User();
        u.setEmail(email);
        u.setFullName(fullName);
        u.setPhone(phone);
        u.setDepartment(dept);
        u.setPasswordHash(passwordHash);
        u.setActive(true);
        u.getRoles().add(role);
        return userRepository.save(u);
    }

    private Student createStudent(User user, String idNumber, Department dept, AcademicProgram prog, AcademicYear ay, double cgpa) {
        Student s = new Student();
        s.setUser(user);
        s.setStudentIdNumber(idNumber);
        s.setDepartment(dept);
        s.setProgram(prog);
        s.setAcademicYear(ay);
        s.setCgpa(cgpa);
        s.setEligibleForFyp(true);
        return studentRepository.save(s);
    }

    private Advisor createAdvisor(User user, String empId, Department dept, String spec, String rank, int credits, int maxCap) {
        Advisor a = new Advisor();
        a.setUser(user);
        a.setEmployeeId(empId);
        a.setDepartment(dept);
        a.setSpecialization(spec);
        a.setAcademicRank(rank);
        a.setTeachingCreditHours(credits);
        a.setMaxTeamCapacity(maxCap);
        a.setAvailable(true);
        return advisorRepository.save(a);
    }

    private Examiner createExaminer(User user, String empId, Department dept, String spec, String rank, int maxCap, boolean external) {
        Examiner e = new Examiner();
        e.setUser(user);
        e.setEmployeeId(empId);
        e.setDepartment(dept);
        e.setSpecialization(spec);
        e.setAcademicRank(rank);
        e.setMaxExamCapacity(maxCap);
        e.setExternalExaminer(external);
        e.setAvailable(true);
        return examinerRepository.save(e);
    }
}
