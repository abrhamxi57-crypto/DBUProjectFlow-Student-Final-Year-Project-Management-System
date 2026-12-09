package com.university.supervision.controller;

import com.university.supervision.security.CustomUserDetails;
import com.university.supervision.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Controller
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/notifications")
    public String listNotifications(@AuthenticationPrincipal CustomUserDetails user,
                                    @RequestParam(defaultValue = "0") int page,
                                    Model model) {
        model.addAttribute("notificationsPage", notificationService.getNotificationsPage(user.getUserId(), page, 15));
        model.addAttribute("pageTitle", "Notifications");
        model.addAttribute("pageSubtitle", "System alerts, workflow updates, and academic reminders");
        return "fragments/notifications";
    }

    @PostMapping("/notifications/{id}/read")
    public String markRead(@PathVariable Long id,
                           @AuthenticationPrincipal CustomUserDetails user,
                           @RequestParam(required = false) String redirectTo) {
        notificationService.markAsRead(id, user.getUserId());
        if (redirectTo != null && redirectTo.startsWith("/") && !redirectTo.startsWith("//")) {
            return "redirect:" + redirectTo;
        }
        return "redirect:/notifications";
    }

    @PostMapping("/notifications/read-all")
    public String markAllRead(@AuthenticationPrincipal CustomUserDetails user) {
        notificationService.markAllAsRead(user.getUserId());
        return "redirect:/notifications";
    }

    @GetMapping("/api/notifications/unread-count")
    @ResponseBody
    public ResponseEntity<Map<String, Long>> unreadCount(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(Map.of("unreadCount", notificationService.getUnreadCount(user.getUserId())));
    }
}
