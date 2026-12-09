package com.university.supervision.controller.admin;

import com.university.supervision.dto.UserCreateForm;
import com.university.supervision.repository.*;
import com.university.supervision.security.CustomUserDetails;
import com.university.supervision.service.AuditLogService;
import com.university.supervision.service.SystemSettingService;
import com.university.supervision.service.UserService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserService userService;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final DepartmentRepository departmentRepository;
    private final AcademicProgramRepository programRepository;
    private final AcademicYearRepository academicYearRepository;
    private final SemesterRepository semesterRepository;
    private final ProjectRepository projectRepository;
    private final ProjectTeamRepository teamRepository;
    private final SystemSettingService settingService;
    private final AuditLogService auditLogService;

    public AdminController(UserService userService,
                           UserRepository userRepository,
                           RoleRepository roleRepository,
                           DepartmentRepository departmentRepository,
                           AcademicProgramRepository programRepository,
                           AcademicYearRepository academicYearRepository,
                           SemesterRepository semesterRepository,
                           ProjectRepository projectRepository,
                           ProjectTeamRepository teamRepository,
                           SystemSettingService settingService,
                           AuditLogService auditLogService) {
        this.userService = userService;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.departmentRepository = departmentRepository;
        this.programRepository = programRepository;
        this.academicYearRepository = academicYearRepository;
        this.semesterRepository = semesterRepository;
        this.projectRepository = projectRepository;
        this.teamRepository = teamRepository;
        this.settingService = settingService;
        this.auditLogService = auditLogService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("totalUsers", userRepository.count());
        model.addAttribute("activeUsers", userRepository.countByActiveTrue());
        model.addAttribute("totalDepartments", departmentRepository.count());
        model.addAttribute("totalTeams", teamRepository.count());
        model.addAttribute("totalProjects", projectRepository.count());
        model.addAttribute("departments", departmentRepository.findAllByOrderByNameAsc());
        model.addAttribute("recentAuditLogs", auditLogService.searchLogs(null, 0, 8).getContent());
        model.addAttribute("deptCounts", departmentRepository.findAllByOrderByNameAsc().stream()
                .map(d -> projectRepository.countByDepartmentId(d.getId())).toList());
        model.addAttribute("deptNames", departmentRepository.findAllByOrderByNameAsc().stream()
                .map(d -> d.getCode()).toList());
        model.addAttribute("pageTitle", "System Administration");
        model.addAttribute("pageSubtitle", "College-wide user governance, departments, academic calendar, and audit logs");
        return "admin/dashboard";
    }

    @GetMapping("/users")
    public String users(@RequestParam(required = false) String q,
                        @RequestParam(required = false) String role,
                        @RequestParam(required = false) Long departmentId,
                        @RequestParam(defaultValue = "0") int page,
                        Model model) {
        model.addAttribute("usersPage", userService.searchUsers(q, role, departmentId, page, 12));
        model.addAttribute("roles", roleRepository.findAll());
        model.addAttribute("departments", departmentRepository.findAllByOrderByNameAsc());
        model.addAttribute("programs", programRepository.findAllByOrderByNameAsc());
        model.addAttribute("q", q);
        model.addAttribute("selectedRole", role);
        model.addAttribute("selectedDepartmentId", departmentId);
        if (!model.containsAttribute("userForm")) {
            model.addAttribute("userForm", new UserCreateForm());
        }
        model.addAttribute("pageTitle", "User & Role Management");
        model.addAttribute("pageSubtitle", "Create accounts, assign roles, and control user activation across all 5 departments");
        return "admin/users";
    }

    @PostMapping("/users")
    public String createUser(@Valid @ModelAttribute("userForm") UserCreateForm form,
                             BindingResult bindingResult,
                             @AuthenticationPrincipal CustomUserDetails actor,
                             RedirectAttributes ra,
                             Model model) {
        if (bindingResult.hasErrors()) {
            ra.addFlashAttribute("org.springframework.validation.BindingResult.userForm", bindingResult);
            ra.addFlashAttribute("userForm", form);
            ra.addFlashAttribute("errorMessage", bindingResult.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/admin/users";
        }
        userService.createUser(form, actor.getUserId(), actor.getUsername());
        ra.addFlashAttribute("successMessage", "User account created successfully for " + form.getEmail());
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/toggle-active")
    public String toggleActive(@PathVariable Long id,
                               @AuthenticationPrincipal CustomUserDetails actor,
                               RedirectAttributes ra) {
        userService.toggleUserActive(id, actor.getUserId(), actor.getUsername());
        ra.addFlashAttribute("successMessage", "User account status updated.");
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/role")
    public String updateRole(@PathVariable Long id,
                             @RequestParam String roleName,
                             @AuthenticationPrincipal CustomUserDetails actor,
                             RedirectAttributes ra) {
        userService.assignRole(id, roleName, actor.getUserId(), actor.getUsername());
        ra.addFlashAttribute("successMessage", "User role updated to " + roleName + ".");
        return "redirect:/admin/users";
    }

    @GetMapping("/departments")
    public String departments(Model model) {
        model.addAttribute("departments", departmentRepository.findAllByOrderByNameAsc());
        model.addAttribute("programs", programRepository.findAllByOrderByNameAsc());
        model.addAttribute("pageTitle", "Departments & Academic Programs");
        model.addAttribute("pageSubtitle", "Configure Debre Berhan University College of Computing's 5 departments and BSc programs");
        return "admin/departments";
    }

    @PostMapping("/departments/{id}")
    public String updateDepartment(@PathVariable Long id,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate teamFormationDeadline,
                                   @RequestParam(defaultValue = "false") boolean active,
                                   @AuthenticationPrincipal CustomUserDetails actor,
                                   RedirectAttributes ra) {
        userService.updateDepartmentSettings(id, teamFormationDeadline, active, actor.getUserId(), actor.getUsername());
        ra.addFlashAttribute("successMessage", "Department configuration saved.");
        return "redirect:/admin/departments";
    }

    @PostMapping("/programs")
    public String createProgram(@RequestParam Long departmentId,
                                @RequestParam String code,
                                @RequestParam String name,
                                @RequestParam(defaultValue = "BSc") String degreeLevel,
                                @RequestParam(defaultValue = "4") Integer durationYears,
                                @AuthenticationPrincipal CustomUserDetails actor,
                                RedirectAttributes ra) {
        userService.createProgram(departmentId, code, name, degreeLevel, durationYears, actor.getUserId(), actor.getUsername());
        ra.addFlashAttribute("successMessage", "Academic program added.");
        return "redirect:/admin/departments";
    }

    @GetMapping("/academic-years")
    public String academicYears(Model model) {
        model.addAttribute("academicYears", academicYearRepository.findAllByOrderByStartDateDesc());
        model.addAttribute("semesters", semesterRepository.findAllByOrderByStartDateDesc());
        model.addAttribute("pageTitle", "Academic Years & Semesters");
        model.addAttribute("pageSubtitle", "Manage active academic cycles and semester boundaries");
        return "admin/academic-years";
    }

    @PostMapping("/academic-years")
    public String createAcademicYear(@RequestParam String yearCode,
                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                                     @RequestParam(defaultValue = "false") boolean currentYear,
                                     @AuthenticationPrincipal CustomUserDetails actor,
                                     RedirectAttributes ra) {
        userService.createAcademicYear(yearCode, startDate, endDate, currentYear, actor.getUserId(), actor.getUsername());
        ra.addFlashAttribute("successMessage", "Academic year created.");
        return "redirect:/admin/academic-years";
    }

    @PostMapping("/academic-years/{id}/activate")
    public String activateAcademicYear(@PathVariable Long id,
                                       @AuthenticationPrincipal CustomUserDetails actor,
                                       RedirectAttributes ra) {
        userService.setCurrentAcademicYear(id, actor.getUserId(), actor.getUsername());
        ra.addFlashAttribute("successMessage", "Active academic year updated.");
        return "redirect:/admin/academic-years";
    }

    @PostMapping("/semesters")
    public String createSemester(@RequestParam Long academicYearId,
                                 @RequestParam String name,
                                 @RequestParam Integer semesterNumber,
                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                                 @RequestParam(defaultValue = "false") boolean currentSemester,
                                 @AuthenticationPrincipal CustomUserDetails actor,
                                 RedirectAttributes ra) {
        userService.createSemester(academicYearId, name, semesterNumber, startDate, endDate, currentSemester, actor.getUserId(), actor.getUsername());
        ra.addFlashAttribute("successMessage", "Semester created.");
        return "redirect:/admin/academic-years";
    }

    @GetMapping("/settings")
    public String settings(Model model) {
        model.addAttribute("settings", settingService.findAll());
        model.addAttribute("pageTitle", "System Policy Settings");
        model.addAttribute("pageSubtitle", "Configure institutional team sizes, plagiarism thresholds, and supervision parameters");
        return "admin/settings";
    }

    @PostMapping("/settings")
    public String updateSetting(@RequestParam String settingKey,
                                @RequestParam String settingValue,
                                @AuthenticationPrincipal CustomUserDetails actor,
                                RedirectAttributes ra) {
        settingService.updateSetting(settingKey, settingValue, actor.getUserId(), actor.getUsername());
        ra.addFlashAttribute("successMessage", "Updated policy setting '" + settingKey + "'.");
        return "redirect:/admin/settings";
    }

    @GetMapping("/audit-logs")
    public String auditLogs(@RequestParam(required = false) String q,
                            @RequestParam(defaultValue = "0") int page,
                            Model model) {
        model.addAttribute("logsPage", auditLogService.searchLogs(q, page, 20));
        model.addAttribute("q", q);
        model.addAttribute("pageTitle", "Security & Academic Audit Logs");
        model.addAttribute("pageSubtitle", "Immutable ledger of authentication, assignment, evaluation, and administrative events");
        return "admin/audit-logs";
    }
}
