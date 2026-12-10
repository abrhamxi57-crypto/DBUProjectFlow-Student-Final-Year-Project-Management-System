package com.university.supervision.controller;

import com.university.supervision.entity.AcademicProgram;
import com.university.supervision.repository.AcademicProgramRepository;
import com.university.supervision.repository.DepartmentRepository;
import com.university.supervision.service.RegistrationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.stream.Collectors;

@Controller
public class RegistrationController {

    private final RegistrationService registrationService;
    private final DepartmentRepository departmentRepository;
    private final AcademicProgramRepository programRepository;

    public RegistrationController(
            RegistrationService registrationService,
            DepartmentRepository departmentRepository,
            AcademicProgramRepository programRepository) {
        this.registrationService = registrationService;
        this.departmentRepository = departmentRepository;
        this.programRepository = programRepository;
    }

    private void loadFormData(Model model) {
        model.addAttribute("departments",
                departmentRepository.findByActiveTrueOrderByNameAsc());

        model.addAttribute("programs",
                programRepository.findAllByOrderByNameAsc().stream()
                        .filter(AcademicProgram::isActive)
                        .collect(Collectors.toList()));
    }

    @GetMapping("/register")
    public String registrationPage(Model model) {
        loadFormData(model);
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(
            @RequestParam String actorType,
            @RequestParam String fullName,
            @RequestParam String email,
            @RequestParam(required = false) String phone,
            @RequestParam String password,
            @RequestParam String confirmPassword,
            @RequestParam Long departmentId,
            @RequestParam(required = false) String studentIdNumber,
            @RequestParam(required = false) String employeeId,
            @RequestParam(required = false) String specialization,
            @RequestParam(required = false) Long programId,
            @RequestParam(required = false) Double cgpa,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", "Passwords do not match.");
            loadFormData(model);
            return "auth/register";
        }

        try {
            registrationService.registerActor(
                    actorType,
                    fullName,
                    email,
                    phone,
                    password,
                    studentIdNumber,
                    employeeId,
                    specialization,
                    departmentId,
                    programId,
                    cgpa
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Your registration request was submitted. Verify your email and wait for the required approval before logging in.");

            return "redirect:/registration-success";

        } catch (IllegalArgumentException | IllegalStateException ex) {
            model.addAttribute("error", ex.getMessage());
            loadFormData(model);
            return "auth/register";
        }
    }

    @GetMapping("/verify-email")
    public String verifyEmail(
            @RequestParam(required = false) String token,
            Model model) {

        boolean verified = registrationService.verifyEmail(token);
        model.addAttribute("verified", verified);

        return "auth/verification-result";
    }

    @GetMapping("/registration-success")
    public String registrationSuccess() {
        return "auth/registration-success";
    }
}