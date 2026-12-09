package com.university.supervision.security;

import com.university.supervision.repository.UserRepository;
import com.university.supervision.service.AuditLogService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;

@Component
public class RoleAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public RoleAuthenticationSuccessHandler(UserRepository userRepository, AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        CustomUserDetails principal = (CustomUserDetails) authentication.getPrincipal();
        userRepository.findById(principal.getUserId()).ifPresent(u -> {
            u.setLastLoginAt(LocalDateTime.now());
            userRepository.save(u);
        });
        auditLogService.log(principal.getUserId(), principal.getUsername(), "LOGIN_SUCCESS",
                "User", String.valueOf(principal.getUserId()),
                "Authenticated session established", request.getRemoteAddr());

        String targetUrl = resolveDashboardUrl(principal);
        response.sendRedirect(targetUrl);
    }

    public static String resolveDashboardUrl(CustomUserDetails user) {
        if (user.hasRole("ADMIN")) return "/admin/dashboard";
        if (user.hasRole("DEPARTMENT_HEAD")) return "/department/dashboard";
        if (user.hasRole("ADVISOR")) return "/advisor/dashboard";
        if (user.hasRole("EXAMINER")) return "/examiner/dashboard";
        if (user.hasRole("STUDENT")) return "/student/dashboard";
        return "/";
    }
}
