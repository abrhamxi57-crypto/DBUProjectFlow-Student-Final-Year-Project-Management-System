package com.university.supervision.service;

import com.university.supervision.dto.UserCreateForm;
import com.university.supervision.dto.UserDto;
import com.university.supervision.entity.*;
import com.university.supervision.exception.BusinessException;
import com.university.supervision.exception.ResourceNotFoundException;
import com.university.supervision.mapper.DtoMapper;
import com.university.supervision.repository.*;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final DepartmentRepository departmentRepository;
    private final AcademicProgramRepository programRepository;
    private final AcademicYearRepository academicYearRepository;
    private final SemesterRepository semesterRepository;
    private final StudentRepository studentRepository;
    private final AdvisorRepository advisorRepository;
    private final ExaminerRepository examinerRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailNotificationService emailNotificationService;
    private final AuditLogService auditLogService;
    private final DtoMapper dtoMapper;

    public UserService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       DepartmentRepository departmentRepository,
                       AcademicProgramRepository programRepository,
                       AcademicYearRepository academicYearRepository,
                       SemesterRepository semesterRepository,
                       StudentRepository studentRepository,
                       AdvisorRepository advisorRepository,
                       ExaminerRepository examinerRepository,
                       PasswordResetTokenRepository tokenRepository,
                       PasswordEncoder passwordEncoder,
                       EmailNotificationService emailNotificationService,
                       AuditLogService auditLogService,
                       DtoMapper dtoMapper) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.departmentRepository = departmentRepository;
        this.programRepository = programRepository;
        this.academicYearRepository = academicYearRepository;
        this.semesterRepository = semesterRepository;
        this.studentRepository = studentRepository;
        this.advisorRepository = advisorRepository;
        this.examinerRepository = examinerRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailNotificationService = emailNotificationService;
        this.auditLogService = auditLogService;
        this.dtoMapper = dtoMapper;
    }

    @Transactional(readOnly = true)
    public Page<UserDto> searchUsers(String q, String roleName, Long deptId, int page, int size) {
        String cleanQ = (q != null && !q.isBlank()) ? q.trim().toLowerCase() : null;
        String cleanRole = (roleName != null && !roleName.isBlank()) ? roleName.trim() : null;

        Specification<User> spec = (root, query, cb) -> {
            if (query != null) {
                query.distinct(true);
            }
            List<Predicate> predicates = new ArrayList<>();
            if (cleanQ != null) {
                String pattern = "%" + cleanQ + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("fullName")), pattern),
                        cb.like(cb.lower(root.get("email")), pattern)
                ));
            }
            if (cleanRole != null) {
                Join<User, Role> roleJoin = root.join("roles", JoinType.LEFT);
                predicates.add(cb.equal(roleJoin.get("name"), cleanRole));
            }
            if (deptId != null) {
                Join<User, Department> deptJoin = root.join("department", JoinType.LEFT);
                predicates.add(cb.equal(deptJoin.get("id"), deptId));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return userRepository.findAll(spec,
                        PageRequest.of(Math.max(0, page), size, Sort.by("fullName").ascending()))
                .map(dtoMapper::toUserDto);
    }

    @Transactional(readOnly = true)
    public User getUserEntity(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
    }

    @Transactional(readOnly = true)
    public UserDto getUserDto(Long userId) {
        return dtoMapper.toUserDto(getUserEntity(userId));
    }

    @Transactional
    public UserDto createUser(UserCreateForm form, Long actorUserId, String actorEmail) {
        String email = form.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException("An account with email " + email + " already exists.");
        }
        Role role = roleRepository.findByName(form.getRoleName().trim())
                .orElseThrow(() -> new BusinessException("Invalid role: " + form.getRoleName()));

        Department department = null;
        if (form.getDepartmentId() != null) {
            department = departmentRepository.findById(form.getDepartmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
        } else if (!"ADMIN".equals(role.getName())) {
            throw new BusinessException("Department is required for role " + role.getName());
        }

        User user = new User();
        user.setFullName(form.getFullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(form.getPassword()));
        user.setPhone(form.getPhone());
        user.setDepartment(department);
        user.setActive(true);
        user.getRoles().add(role);
        user = userRepository.save(user);

        if ("STUDENT".equals(role.getName())) {
            AcademicYear currentYear = academicYearRepository.findByCurrentYearTrue()
                    .orElseThrow(() -> new BusinessException("No active academic year configured."));
            Department finalDept = department;
            AcademicProgram program = form.getProgramId() != null
                    ? programRepository.findById(form.getProgramId())
                        .orElseThrow(() -> new ResourceNotFoundException("Program not found."))
                    : programRepository.findByDepartmentIdOrderByNameAsc(finalDept.getId()).stream().findFirst()
                        .orElseThrow(() -> new BusinessException("No academic program configured for department."));

            String studentIdNum = (form.getIdentifierCode() != null && !form.getIdentifierCode().isBlank())
                    ? form.getIdentifierCode().trim()
                    : "DBU/" + finalDept.getCode() + "/" + (1000 + user.getId());
            if (studentRepository.findByStudentIdNumber(studentIdNum).isPresent()) {
                throw new BusinessException("Student ID " + studentIdNum + " already exists.");
            }
            Student student = new Student();
            student.setUser(user);
            student.setStudentIdNumber(studentIdNum);
            student.setDepartment(finalDept);
            student.setProgram(program);
            student.setAcademicYear(currentYear);
            student.setCgpa(form.getCgpa() != null ? form.getCgpa() : 3.25);
            student.setEligibleForFyp(true);
            studentRepository.save(student);
        } else if ("ADVISOR".equals(role.getName())) {
            String empId = (form.getIdentifierCode() != null && !form.getIdentifierCode().isBlank())
                    ? form.getIdentifierCode().trim()
                    : "DBU-ADV-" + user.getId();
            if (advisorRepository.findByEmployeeId(empId).isPresent()) {
                throw new BusinessException("Advisor employee ID " + empId + " already exists.");
            }
            Advisor adv = new Advisor();
            adv.setUser(user);
            adv.setEmployeeId(empId);
            adv.setDepartment(department);
            adv.setSpecialization(form.getSpecialization() != null && !form.getSpecialization().isBlank()
                    ? form.getSpecialization().trim() : "Software & Computing Systems");
            adv.setAcademicRank(form.getAcademicRank() != null ? form.getAcademicRank() : "Lecturer");
            adv.setTeachingCreditHours(form.getTeachingCreditHours() != null ? form.getTeachingCreditHours() : 12);
            adv.setMaxTeamCapacity(form.getMaxCapacity() != null ? form.getMaxCapacity() : 4);
            adv.setAvailable(true);
            advisorRepository.save(adv);
        } else if ("EXAMINER".equals(role.getName())) {
            String empId = (form.getIdentifierCode() != null && !form.getIdentifierCode().isBlank())
                    ? form.getIdentifierCode().trim()
                    : "DBU-EXM-" + user.getId();
            if (examinerRepository.findByEmployeeId(empId).isPresent()) {
                throw new BusinessException("Examiner employee ID " + empId + " already exists.");
            }
            Examiner exm = new Examiner();
            exm.setUser(user);
            exm.setEmployeeId(empId);
            exm.setDepartment(department);
            exm.setSpecialization(form.getSpecialization() != null && !form.getSpecialization().isBlank()
                    ? form.getSpecialization().trim() : "Computer Science & Systems");
            exm.setAcademicRank(form.getAcademicRank() != null ? form.getAcademicRank() : "Assistant Professor");
            exm.setMaxExamCapacity(form.getMaxCapacity() != null ? form.getMaxCapacity() : 6);
            exm.setExternalExaminer(form.isExternalExaminer());
            exm.setAvailable(true);
            examinerRepository.save(exm);
        }

        auditLogService.log(actorUserId, actorEmail, "USER_CREATED", "User",
                String.valueOf(user.getId()), "Created user " + email + " with role " + role.getName());
        return dtoMapper.toUserDto(user);
    }

    @Transactional
    public void toggleUserActive(Long targetUserId, Long actorUserId, String actorEmail) {
        if (targetUserId.equals(actorUserId)) {
            throw new BusinessException("You cannot deactivate your own active session account.");
        }
        User target = getUserEntity(targetUserId);
        target.setActive(!target.isActive());
        userRepository.save(target);
        auditLogService.log(actorUserId, actorEmail,
                target.isActive() ? "USER_ACTIVATED" : "USER_DEACTIVATED",
                "User", String.valueOf(target.getId()),
                "Account status set to active=" + target.isActive());
    }

    @Transactional
    public void assignRole(Long targetUserId, String roleName, Long actorUserId, String actorEmail) {
        User target = getUserEntity(targetUserId);
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new BusinessException("Role not found: " + roleName));
        target.getRoles().clear();
        target.getRoles().add(role);
        userRepository.save(target);
        auditLogService.log(actorUserId, actorEmail, "USER_ROLE_UPDATED",
                "User", String.valueOf(target.getId()), "Assigned role " + roleName);
    }

    @Transactional
    public void updateProfile(Long userId, String fullName, String phone) {
        User user = getUserEntity(userId);
        if (fullName == null || fullName.isBlank()) {
            throw new BusinessException("Full name cannot be blank.");
        }
        user.setFullName(fullName.trim());
        user.setPhone(phone != null ? phone.trim() : null);
        userRepository.save(user);
        auditLogService.log(userId, user.getEmail(), "PROFILE_UPDATED", "User", String.valueOf(userId), "Updated profile details");
    }

    @Transactional
    public void changePassword(Long userId, String currentPassword, String newPassword, String confirmPassword) {
        User user = getUserEntity(userId);
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new BusinessException("Current password is incorrect.");
        }
        if (newPassword == null || newPassword.length() < 8) {
            throw new BusinessException("New password must be at least 8 characters.");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new BusinessException("New password and confirmation do not match.");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        auditLogService.log(userId, user.getEmail(), "PASSWORD_CHANGED", "User", String.valueOf(userId), "User changed account password");
    }

    @Transactional
    public Optional<String> initiatePasswordReset(String email) {
        Optional<User> userOpt = userRepository.findByEmailIgnoreCase(email.trim());
        if (userOpt.isEmpty() || !userOpt.get().isActive()) {
            return Optional.empty();
        }
        User user = userOpt.get();
        String token = UUID.randomUUID().toString();
        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(user);
        resetToken.setToken(token);
        resetToken.setExpiresAt(LocalDateTime.now().plusHours(2));
        tokenRepository.save(resetToken);

        emailNotificationService.sendEmailIfConfigured(user.getEmail(),
                "DBU Computing FYP Portal — Password Reset",
                "Use the following password reset token within 2 hours: " + token);
        auditLogService.log(user.getId(), user.getEmail(), "PASSWORD_RESET_REQUESTED", "User",
                String.valueOf(user.getId()), "Password reset token issued");
        return Optional.of(token);
    }

    @Transactional
    public void resetPasswordWithToken(String token, String newPassword, String confirmPassword) {
        PasswordResetToken reset = tokenRepository.findByToken(token.trim())
                .orElseThrow(() -> new BusinessException("Invalid or unrecognized password reset token."));
        if (reset.isUsed() || reset.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException("This password reset token has expired or already been used.");
        }
        if (newPassword == null || newPassword.length() < 8) {
            throw new BusinessException("Password must be at least 8 characters.");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new BusinessException("Passwords do not match.");
        }
        User user = reset.getUser();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        reset.setUsed(true);
        tokenRepository.save(reset);
        auditLogService.log(user.getId(), user.getEmail(), "PASSWORD_RESET_COMPLETED", "User",
                String.valueOf(user.getId()), "Password reset via token");
    }

    @Transactional
    public void createAcademicYear(String yearCode, LocalDate startDate, LocalDate endDate, boolean setCurrent,
                                   Long actorUserId, String actorEmail) {
        if (!endDate.isAfter(startDate)) {
            throw new BusinessException("Academic year end date must be after start date.");
        }
        if (academicYearRepository.findByYearCode(yearCode.trim()).isPresent()) {
            throw new BusinessException("Academic year " + yearCode + " already exists.");
        }
        if (setCurrent) {
            academicYearRepository.findByCurrentYearTrue().ifPresent(prev -> {
                prev.setCurrentYear(false);
                academicYearRepository.save(prev);
            });
        }
        AcademicYear ay = new AcademicYear();
        ay.setYearCode(yearCode.trim());
        ay.setStartDate(startDate);
        ay.setEndDate(endDate);
        ay.setCurrentYear(setCurrent);
        academicYearRepository.save(ay);
        auditLogService.log(actorUserId, actorEmail, "ACADEMIC_YEAR_CREATED", "AcademicYear",
                String.valueOf(ay.getId()), "Created academic year " + yearCode);
    }

    @Transactional
    public void setCurrentAcademicYear(Long academicYearId, Long actorUserId, String actorEmail) {
        AcademicYear target = academicYearRepository.findById(academicYearId)
                .orElseThrow(() -> new ResourceNotFoundException("Academic year not found."));
        academicYearRepository.findAll().forEach(ay -> {
            ay.setCurrentYear(ay.getId().equals(target.getId()));
            academicYearRepository.save(ay);
        });
        auditLogService.log(actorUserId, actorEmail, "ACADEMIC_YEAR_ACTIVATED", "AcademicYear",
                String.valueOf(target.getId()), "Set active academic year to " + target.getYearCode());
    }

    @Transactional
    public void createSemester(Long academicYearId, String name, Integer semesterNumber,
                               LocalDate startDate, LocalDate endDate, boolean setCurrent,
                               Long actorUserId, String actorEmail) {
        AcademicYear ay = academicYearRepository.findById(academicYearId)
                .orElseThrow(() -> new ResourceNotFoundException("Academic year not found."));
        if (!endDate.isAfter(startDate)) {
            throw new BusinessException("Semester end date must be after start date.");
        }
        if (setCurrent) {
            semesterRepository.findByCurrentSemesterTrue().ifPresent(prev -> {
                prev.setCurrentSemester(false);
                semesterRepository.save(prev);
            });
        }
        Semester sem = new Semester();
        sem.setAcademicYear(ay);
        sem.setName(name.trim());
        sem.setSemesterNumber(semesterNumber);
        sem.setStartDate(startDate);
        sem.setEndDate(endDate);
        sem.setCurrentSemester(setCurrent);
        semesterRepository.save(sem);
        auditLogService.log(actorUserId, actorEmail, "SEMESTER_CREATED", "Semester",
                String.valueOf(sem.getId()), "Created semester " + name + " for " + ay.getYearCode());
    }

    @Transactional
    public void updateDepartmentSettings(Long deptId, LocalDate teamFormationDeadline, boolean active,
                                         Long actorUserId, String actorEmail) {
        Department dept = departmentRepository.findById(deptId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
        dept.setTeamFormationDeadline(teamFormationDeadline);
        dept.setActive(active);
        departmentRepository.save(dept);
        auditLogService.log(actorUserId, actorEmail, "DEPARTMENT_UPDATED", "Department",
                String.valueOf(dept.getId()), "Updated deadline/status for " + dept.getCode());
    }

    @Transactional
    public void createProgram(Long deptId, String code, String name, String degreeLevel, Integer durationYears,
                              Long actorUserId, String actorEmail) {
        Department dept = departmentRepository.findById(deptId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
        if (programRepository.findByCode(code.trim().toUpperCase()).isPresent()) {
            throw new BusinessException("Program code " + code + " already exists.");
        }
        AcademicProgram p = new AcademicProgram();
        p.setDepartment(dept);
        p.setCode(code.trim().toUpperCase());
        p.setName(name.trim());
        p.setDegreeLevel(degreeLevel != null && !degreeLevel.isBlank() ? degreeLevel.trim() : "BSc");
        p.setDurationYears(durationYears != null ? durationYears : 4);
        p.setActive(true);
        programRepository.save(p);
        auditLogService.log(actorUserId, actorEmail, "PROGRAM_CREATED", "AcademicProgram",
                String.valueOf(p.getId()), "Created program " + p.getCode());
    }
}
