package com.university.supervision.security;

import com.university.supervision.entity.*;
import com.university.supervision.enums.*;
import com.university.supervision.repository.*;
import com.university.supervision.service.TeamService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityAndRoleMockMvcTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private AcademicProgramRepository programRepository;
    @Autowired private AcademicYearRepository academicYearRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private AdvisorRepository advisorRepository;
    @Autowired private ExaminerRepository examinerRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private ExaminerAssignmentRepository examinerAssignmentRepository;
    @Autowired private DefenseRoomRepository roomRepository;
    @Autowired private DefenseRepository defenseRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private CustomUserDetailsService userDetailsService;
    @Autowired private TeamService teamService;

    private User adminUser, headUser, studentUser, inactiveUser;
    private CustomUserDetails adminDetails, headDetails, studentDetails, advisorDetails, examinerDetails;

    @BeforeEach
    void setUp() {
        Department csDept = departmentRepository.findByCode("CS").orElseThrow();
        AcademicProgram csProg = programRepository.findByCode("BSC-CS").orElseThrow();
        AcademicYear ay = academicYearRepository.findByCurrentYearTrue().orElseThrow();
        String hash = passwordEncoder.encode("Secret@2026");

        adminUser = saveUser("sec.admin@dbu.edu.et", "Sec Admin", null, "ADMIN", true, hash);
        headUser = saveUser("sec.head@dbu.edu.et", "Sec Head", csDept, "DEPARTMENT_HEAD", true, hash);
        studentUser = saveUser("sec.student@dbu.edu.et", "Sec Student", csDept, "STUDENT", true, hash);
        User advUser = saveUser("sec.advisor@dbu.edu.et", "Sec Advisor", csDept, "ADVISOR", true, hash);
        User exUser = saveUser("sec.examiner@dbu.edu.et", "Confidential Examiner Name", csDept, "EXAMINER", true, hash);
        inactiveUser = saveUser("sec.disabled@dbu.edu.et", "Disabled User", csDept, "STUDENT", false, hash);

        Student st = new Student();
        st.setUser(studentUser);
        st.setStudentIdNumber("DBU/SEC/001");
        st.setDepartment(csDept);
        st.setProgram(csProg);
        st.setAcademicYear(ay);
        st.setEligibleForFyp(true);
        studentRepository.save(st);

        Advisor adv = new Advisor();
        adv.setUser(advUser);
        adv.setEmployeeId("ADV-SEC-01");
        adv.setDepartment(csDept);
        adv.setSpecialization("Software Engineering");
        advisorRepository.save(adv);

        Examiner ex = new Examiner();
        ex.setUser(exUser);
        ex.setEmployeeId("EXM-SEC-01");
        ex.setDepartment(csDept);
        ex.setSpecialization("Cybersecurity");
        ex = examinerRepository.save(ex);

        // Form a team + confidential examiner assignment + scheduled defense for student confidentiality test
        var team = teamService.createTeam(studentUser.getId(), "Sec Team", "Zero Trust Architecture");
        Project proj = projectRepository.findByTeamId(team.id()).orElseThrow();
        proj.setQualificationStatus(QualificationStatus.QUALIFIED);
        projectRepository.save(proj);

        ExaminerAssignment ea = new ExaminerAssignment();
        ea.setProject(proj);
        ea.setExaminer(ex);
        ea.setExaminerRole(ExaminerRole.CHAIR);
        ea.setAssignedByUser(headUser);
        ea.setActive(true);
        examinerAssignmentRepository.save(ea);

        DefenseRoom room = roomRepository.findByActiveTrueOrderByBuildingAscRoomNumberAsc().get(0);
        Defense def = new Defense();
        def.setProject(proj);
        def.setDefenseRoom(room);
        def.setDefenseDate(LocalDate.now().plusDays(3));
        def.setStartTime(LocalTime.of(10, 0));
        def.setEndTime(LocalTime.of(11, 0));
        def.setDefenseMode(DefenseMode.IN_PERSON);
        def.setStatus(DefenseStatus.SCHEDULED);
        def.setScheduledByUser(headUser);
        defenseRepository.save(def);

        adminDetails = (CustomUserDetails) userDetailsService.loadUserByUsername(adminUser.getEmail());
        headDetails = (CustomUserDetails) userDetailsService.loadUserByUsername(headUser.getEmail());
        studentDetails = (CustomUserDetails) userDetailsService.loadUserByUsername(studentUser.getEmail());
        advisorDetails = (CustomUserDetails) userDetailsService.loadUserByUsername(advUser.getEmail());
        examinerDetails = (CustomUserDetails) userDetailsService.loadUserByUsername(exUser.getEmail());
    }

    @Test
    void unauthenticatedRequestsRedirectToLogin() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        mockMvc.perform(get("/student/dashboard"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void authenticatesActiveUserWithBcryptAndBlocksInactiveUser() throws Exception {
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", studentUser.getEmail())
                        .param("password", "Secret@2026"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/dashboard"));

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", inactiveUser.getEmail())
                        .param("password", "Secret@2026"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=true"));
    }

    @Test
    void enforcesRoleBasedAccessControlAndCsrfProtection() throws Exception {
        // Student allowed on /student/**, blocked from admin, department, advisor, examiner
        mockMvc.perform(get("/student/defense").with(user(studentDetails)))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Confidential Examiner Name"))));

        mockMvc.perform(get("/admin/users").with(user(studentDetails)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/department/examiners").with(user(studentDetails)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/advisor/dashboard").with(user(studentDetails)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/examiner/dashboard").with(user(studentDetails)))
                .andExpect(status().isForbidden());

        // Role dashboards and pages load cleanly for authorized roles
        for (String url : new String[]{"/admin/dashboard", "/admin/users", "/admin/departments", "/admin/academic-years", "/admin/settings", "/admin/audit-logs", "/notifications", "/account/profile"}) {
            mockMvc.perform(get(url).with(user(adminDetails))).andExpect(status().isOk());
        }
        for (String url : new String[]{"/department/dashboard", "/department/teams", "/department/proposals", "/department/advisors", "/department/plagiarism", "/department/examiners", "/department/defenses", "/department/evaluations", "/department/reports"}) {
            mockMvc.perform(get(url).with(user(headDetails))).andExpect(status().isOk());
        }
        mockMvc.perform(get("/department/examiners").with(user(headDetails)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Confidential Examiner Name")));
        for (String url : new String[]{"/student/dashboard", "/student/team", "/student/proposals", "/student/milestones", "/student/meetings", "/student/documents", "/student/defense"}) {
            mockMvc.perform(get(url).with(user(studentDetails))).andExpect(status().isOk());
        }
        for (String url : new String[]{"/advisor/dashboard", "/advisor/teams", "/advisor/proposals", "/advisor/meetings", "/advisor/milestones", "/advisor/qualifications", "/advisor/evaluations"}) {
            mockMvc.perform(get(url).with(user(advisorDetails))).andExpect(status().isOk());
        }
        for (String url : new String[]{"/examiner/dashboard", "/examiner/projects", "/examiner/defenses", "/examiner/evaluations"}) {
            mockMvc.perform(get(url).with(user(examinerDetails))).andExpect(status().isOk());
        }

        // Missing CSRF token is forbidden
        mockMvc.perform(post("/student/team/create")
                        .with(user(studentDetails))
                        .param("teamName", "No CSRF"))
                .andExpect(status().isForbidden());
    }

    private User saveUser(String email, String name, Department dept, String roleName, boolean active, String hash) {
        Role role = roleRepository.findByName(roleName).orElseThrow();
        User u = new User();
        u.setEmail(email);
        u.setFullName(name);
        u.setDepartment(dept);
        u.setPasswordHash(hash);
        u.setActive(active);
        u.getRoles().add(role);
        return userRepository.save(u);
    }
}
