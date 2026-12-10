package com.university.supervision.controller;

import com.university.supervision.entity.Role;
import com.university.supervision.entity.User;
import com.university.supervision.repository.UserRepository;
import com.university.supervision.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Controller
public class RegistrationApprovalController {

    private static final Set<String> STAFF_ROLES =
            Set.of("DEPARTMENT_HEAD", "ADVISOR", "EXAMINER");

    private final UserRepository userRepository;

    public RegistrationApprovalController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/admin/registrations")
    public String adminRegistrations(Model model) {
        model.addAttribute("registrations",
                userRepository.findPendingStaffRegistrations("PENDING"));
        return "admin/registrations";
    }

    @GetMapping("/department/registrations")
    public String departmentRegistrations(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            Model model) {

        if (currentUser == null || currentUser.getDepartmentId() == null) {
            model.addAttribute("registrations", List.of());
        } else {
            model.addAttribute("registrations",
                    userRepository.findPendingStudentRegistrationsByDepartment(
                            "PENDING", currentUser.getDepartmentId()));
        }

        return "department/registrations";
    }

    @PostMapping("/admin/registrations/{id}/approve")
    @Transactional
    public String adminApprove(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        return updateApproval(id, null, "APPROVED", redirectAttributes);
    }

    @PostMapping("/department/registrations/{id}/approve")
    @Transactional
    public String departmentApprove(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            RedirectAttributes redirectAttributes) {

        if (currentUser == null || currentUser.getDepartmentId() == null) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", "Your account is not assigned to a department.");
            return "redirect:/department/registrations";
        }

        return updateApproval(
                id, currentUser.getDepartmentId(), "APPROVED", redirectAttributes);
    }

    @PostMapping("/admin/registrations/{id}/reject")
    @Transactional
    public String adminReject(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        return updateApproval(id, null, "REJECTED", redirectAttributes);
    }

    @PostMapping("/department/registrations/{id}/reject")
    @Transactional
    public String departmentReject(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            RedirectAttributes redirectAttributes) {

        if (currentUser == null || currentUser.getDepartmentId() == null) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", "Your account is not assigned to a department.");
            return "redirect:/department/registrations";
        }

        return updateApproval(
                id, currentUser.getDepartmentId(), "REJECTED", redirectAttributes);
    }

    private String updateApproval(
            Long id,
            Long departmentId,
            String status,
            RedirectAttributes redirectAttributes) {

        String redirect = departmentId == null
                ? "redirect:/admin/registrations"
                : "redirect:/department/registrations";

        User user = userRepository.findById(id).orElse(null);

        if (user == null || !"PENDING".equals(user.getApprovalStatus())) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", "Registration not found or already processed.");
            return redirect;
        }

        boolean isStudent = hasRole(user, "STUDENT");
        boolean isStaff = user.getRoles().stream()
                .map(Role::getName)
                .anyMatch(STAFF_ROLES::contains);

        if (departmentId == null && !isStaff) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", "Admin registration approval is only for staff accounts.");
            return redirect;
        }

        if (departmentId != null && !isStudent) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", "Department Heads can only process student registrations.");
            return redirect;
        }

        if (departmentId != null
                && (user.getDepartment() == null
                || !departmentId.equals(user.getDepartment().getId()))) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", "You cannot process a student from another department.");
            return redirect;
        }

        if ("APPROVED".equals(status) && !user.isEmailVerified()) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", "The account email must be verified before approval.");
            return redirect;
        }

        user.setApprovalStatus(status);
        userRepository.save(user);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Registration " + status.toLowerCase() + " successfully.");

        return redirect;
    }

    private boolean hasRole(User user, String roleName) {
        return user.getRoles().stream()
                .anyMatch(role -> roleName.equals(role.getName()));
    }
}