package com.university.supervision.service;

import com.university.supervision.entity.*;
import com.university.supervision.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class RegistrationService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final DepartmentRepository departmentRepository;
    private final AcademicProgramRepository programRepository;
    private final AcademicYearRepository academicYearRepository;
    private final StudentRepository studentRepository;
    private final AdvisorRepository advisorRepository;
    private final ExaminerRepository examinerRepository;
    private final EmailVerificationTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailNotificationService emailService;
    private final String baseUrl;

    public RegistrationService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            DepartmentRepository departmentRepository,
            AcademicProgramRepository programRepository,
            AcademicYearRepository academicYearRepository,
            StudentRepository studentRepository,
            AdvisorRepository advisorRepository,
            ExaminerRepository examinerRepository,
            EmailVerificationTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            EmailNotificationService emailService,
            @Value("${app.base-url:http://localhost:3000}") String baseUrl) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.departmentRepository = departmentRepository;
        this.programRepository = programRepository;
        this.academicYearRepository = academicYearRepository;
        this.studentRepository = studentRepository;
        this.advisorRepository = advisorRepository;
        this.examinerRepository = examinerRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.baseUrl = baseUrl;
    }

    @Transactional
    public void registerStudent(
            String fullName,
            String email,
            String phone,
            String password,
            String studentIdNumber,
            Long departmentId,
            Long programId,
            Double cgpa) {

        registerActor(
                "STUDENT", fullName, email, phone, password,
                studentIdNumber, null, null,
                departmentId, programId, cgpa);
    }

    @Transactional
    public void registerActor(
            String actorType,
            String fullName,
            String email,
            String phone,
            String password,
            String studentIdNumber,
            String employeeId,
            String specialization,
            Long departmentId,
            Long programId,
            Double cgpa) {

        String roleName = actorType == null
                ? ""
                : actorType.trim().toUpperCase(Locale.ROOT);

        if (!Set.of("STUDENT", "DEPARTMENT_HEAD", "ADVISOR", "EXAMINER")
                .contains(roleName)) {
            throw new IllegalArgumentException("Please select a valid account type.");
        }

        if (fullName == null || fullName.isBlank()
                || email == null || email.isBlank()
                || password == null || password.length() < 8
                || departmentId == null) {
            throw new IllegalArgumentException(
                    "Please complete all required fields. Password must have at least 8 characters.");
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new IllegalArgumentException(
                    "This email address is already registered.");
        }

        Department department = departmentRepository.findById(departmentId)
                .filter(Department::isActive)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Selected department is unavailable."));

        AcademicProgram program = null;
        AcademicYear academicYear = null;

        if ("STUDENT".equals(roleName)) {
            if (studentIdNumber == null || studentIdNumber.isBlank()
                    || programId == null || cgpa == null
                    || cgpa < 0 || cgpa > 4) {
                throw new IllegalArgumentException(
                        "Enter your student ID, academic program, and CGPA between 0 and 4.");
            }

            String normalizedStudentId = studentIdNumber.trim();

            if (studentRepository.findByStudentIdNumber(normalizedStudentId).isPresent()) {
                throw new IllegalArgumentException(
                        "This student ID is already registered.");
            }

            program = programRepository.findById(programId)
                    .filter(AcademicProgram::isActive)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Selected academic program is unavailable."));

            if (program.getDepartment() == null
                    || !program.getDepartment().getId().equals(department.getId())) {
                throw new IllegalArgumentException(
                        "The selected program does not belong to your department.");
            }

            academicYear = academicYearRepository.findByCurrentYearTrue()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "No current academic year is configured."));
        }

        if ("ADVISOR".equals(roleName) || "EXAMINER".equals(roleName)) {
            if (employeeId == null || employeeId.isBlank()
                    || specialization == null || specialization.isBlank()) {
                throw new IllegalArgumentException(
                        "Employee ID and specialization are required for this staff account.");
            }

            String normalizedEmployeeId = employeeId.trim();

            if (advisorRepository.findByEmployeeId(normalizedEmployeeId).isPresent()
                    || examinerRepository.findByEmployeeId(normalizedEmployeeId).isPresent()) {
                throw new IllegalArgumentException(
                        "This employee ID is already registered.");
            }
        }

        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalStateException(
                        "The " + roleName + " role is missing from the database."));

        User user = new User();
        user.setFullName(fullName.trim());
        user.setEmail(normalizedEmail);
        user.setPhone(phone == null || phone.isBlank() ? null : phone.trim());

        user.setPasswordHash(passwordEncoder.encode(password));
        user.setDepartment(department);
        user.setActive(true);
        user.setEmailVerified(false);
        user.setApprovalStatus("PENDING");
        user.setRoles(Set.of(role));

        user = userRepository.save(user);

        if ("STUDENT".equals(roleName)) {
            Student student = new Student();
            student.setUser(user);
            student.setStudentIdNumber(studentIdNumber.trim());
            student.setDepartment(department);
            student.setProgram(program);
            student.setAcademicYear(academicYear);
            student.setCgpa(cgpa);
            student.setEligibleForFyp(true);
            studentRepository.save(student);

        } else if ("ADVISOR".equals(roleName)) {
            Advisor advisor = new Advisor();
            advisor.setUser(user);
            advisor.setEmployeeId(employeeId.trim());
            advisor.setDepartment(department);
            advisor.setSpecialization(specialization.trim());
            advisorRepository.save(advisor);

        } else if ("EXAMINER".equals(roleName)) {
            Examiner examiner = new Examiner();
            examiner.setUser(user);
            examiner.setEmployeeId(employeeId.trim());
            examiner.setDepartment(department);
            examiner.setSpecialization(specialization.trim());
            examinerRepository.save(examiner);
        }

        EmailVerificationToken verificationToken = new EmailVerificationToken();
        verificationToken.setUser(user);
        verificationToken.setToken(UUID.randomUUID().toString());
        verificationToken.setExpiresAt(LocalDateTime.now().plusHours(24));
        tokenRepository.save(verificationToken);

        String verificationLink = baseUrl
                + "/verify-email?token=" + verificationToken.getToken();

        String approvalAuthority = "STUDENT".equals(roleName)
                ? "your Department Head"
                : "an Administrator";

        emailService.sendEmailIfConfigured(
                normalizedEmail,
                "Verify your DBU ProjectFlow account",
                "Hello " + user.getFullName() + ",\n\n"
                        + "Thank you for requesting a " + roleName.replace('_', ' ')
                        + " account with DBU ProjectFlow.\n\n"
                        + "Verify your email using this link:\n"
                        + verificationLink + "\n\n"
                        + "This link expires in 24 hours. Your account will remain pending "
                        + "until your email is verified and " + approvalAuthority
                        + " approves your registration.\n\n"
                        + "DBU ProjectFlow"
        );
    }

    @Transactional
    public boolean verifyEmail(String token) {

        if (token == null || token.isBlank()) {
            return false;
        }

        EmailVerificationToken verificationToken = tokenRepository.findByToken(token)
                .orElse(null);

        if (verificationToken == null
                || verificationToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            return false;
        }

        User user = verificationToken.getUser();
        user.setEmailVerified(true);

        userRepository.save(user);
        tokenRepository.delete(verificationToken);

        return true;
    }
}
