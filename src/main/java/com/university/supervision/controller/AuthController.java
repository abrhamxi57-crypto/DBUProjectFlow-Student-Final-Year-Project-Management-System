package com.university.supervision.controller;

import com.university.supervision.repository.DepartmentRepository;
import com.university.supervision.security.CustomUserDetails;
import com.university.supervision.security.RoleAuthenticationSuccessHandler;
import com.university.supervision.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

@Controller
public class AuthController {

    private final DepartmentRepository departmentRepository;
    private final UserService userService;

    public AuthController(DepartmentRepository departmentRepository, UserService userService) {
        this.departmentRepository = departmentRepository;
        this.userService = userService;
    }

    @GetMapping("/")
    public String landing(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        if (user != null) {
            return "redirect:" + RoleAuthenticationSuccessHandler.resolveDashboardUrl(user);
        }
        model.addAttribute("departments", departmentRepository.findByActiveTrueOrderByNameAsc());
        return "auth/landing";
    }

    @GetMapping("/login")
    public String loginPage(@AuthenticationPrincipal CustomUserDetails user) {
        if (user != null) {
            return "redirect:" + RoleAuthenticationSuccessHandler.resolveDashboardUrl(user);
        }
        return "auth/login";
    }

    @GetMapping("/dashboard")
    public String roleRedirect(@AuthenticationPrincipal CustomUserDetails user) {
        if (user == null) {
            return "redirect:/login";
        }
        return "redirect:" + RoleAuthenticationSuccessHandler.resolveDashboardUrl(user);
    }

    @GetMapping("/forgot-password")
    public String forgotPasswordPage() {
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String processForgotPassword(@RequestParam String email, RedirectAttributes ra) {
        Optional<String> token = userService.initiatePasswordReset(email);
        if (token.isPresent()) {
            ra.addFlashAttribute("successMessage", "If an active institutional account matches that email, reset instructions have been issued.");
        } else {
            ra.addFlashAttribute("successMessage", "If an active institutional account matches that email, reset instructions have been issued.");
        }
        return "redirect:/forgot-password";
    }

    @GetMapping("/reset-password")
    public String resetPasswordPage(@RequestParam(required = false) String token, Model model) {
        model.addAttribute("token", token != null ? token : "");
        return "auth/reset-password";
    }

    @PostMapping("/reset-password")
    public String processResetPassword(@RequestParam String token,
                                       @RequestParam String newPassword,
                                       @RequestParam String confirmPassword,
                                       RedirectAttributes ra) {
        userService.resetPasswordWithToken(token, newPassword, confirmPassword);
        ra.addFlashAttribute("successMessage", "Password updated successfully. You may now sign in.");
        return "redirect:/login";
    }

    @GetMapping("/access-denied")
    public String accessDenied(Model model) {
        model.addAttribute("statusCode", 403);
        model.addAttribute("errorTitle", "Access Denied");
        model.addAttribute("errorMessage", "Your current role does not authorize access to the requested resource.");
        return "error/error";
    }

    @GetMapping("/account/profile")
    public String profilePage(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        model.addAttribute("userDto", userService.getUserDto(user.getUserId()));
        model.addAttribute("pageTitle", "Account Profile");
        model.addAttribute("pageSubtitle", "Manage your institutional contact details and password security");
        return "auth/profile";
    }

    @PostMapping("/account/profile")
    public String updateProfile(@AuthenticationPrincipal CustomUserDetails user,
                                @RequestParam String fullName,
                                @RequestParam(required = false) String phone,
                                RedirectAttributes ra) {
        userService.updateProfile(user.getUserId(), fullName, phone);
        ra.addFlashAttribute("successMessage", "Profile information updated.");
        return "redirect:/account/profile";
    }

    @PostMapping("/account/password")
    public String changePassword(@AuthenticationPrincipal CustomUserDetails user,
                                 @RequestParam String currentPassword,
                                 @RequestParam String newPassword,
                                 @RequestParam String confirmPassword,
                                 RedirectAttributes ra) {
        userService.changePassword(user.getUserId(), currentPassword, newPassword, confirmPassword);
        ra.addFlashAttribute("successMessage", "Account password updated.");
        return "redirect:/account/profile";
    }
}
