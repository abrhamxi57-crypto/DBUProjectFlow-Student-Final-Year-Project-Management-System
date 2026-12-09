package com.university.supervision.controller;

import com.university.supervision.dto.WorkflowDtos.NotificationDto;
import com.university.supervision.security.CustomUserDetails;
import com.university.supervision.service.NotificationService;
import com.university.supervision.service.SystemSettingService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.Collections;
import java.util.List;

@ControllerAdvice
public class GlobalModelAttributes {

    private final NotificationService notificationService;
    private final SystemSettingService settingService;

    public GlobalModelAttributes(NotificationService notificationService, SystemSettingService settingService) {
        this.notificationService = notificationService;
        this.settingService = settingService;
    }

    @ModelAttribute("currentUser")
    public CustomUserDetails currentUser(@AuthenticationPrincipal CustomUserDetails user) {
        return user;
    }

    @ModelAttribute("unreadNotificationCount")
    public long unreadNotificationCount(@AuthenticationPrincipal CustomUserDetails user) {
        if (user == null) return 0L;
        return notificationService.getUnreadCount(user.getUserId());
    }

    @ModelAttribute("recentNotifications")
    public List<NotificationDto> recentNotifications(@AuthenticationPrincipal CustomUserDetails user) {
        if (user == null) return Collections.emptyList();
        return notificationService.getRecentNotifications(user.getUserId());
    }

    @ModelAttribute("institutionName")
    public String institutionName() {
        return settingService.getString("institution.name", "Debre Berhan University — College of Computing");
    }
}
