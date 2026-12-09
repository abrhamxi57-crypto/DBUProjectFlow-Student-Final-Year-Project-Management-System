package com.university.supervision.service;

import com.university.supervision.dto.WorkflowDtos.NotificationDto;
import com.university.supervision.entity.Notification;
import com.university.supervision.entity.User;
import com.university.supervision.enums.NotificationCategory;
import com.university.supervision.exception.ResourceNotFoundException;
import com.university.supervision.exception.UnauthorizedAccessException;
import com.university.supervision.mapper.DtoMapper;
import com.university.supervision.repository.NotificationRepository;
import com.university.supervision.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final EmailNotificationService emailNotificationService;
    private final DtoMapper dtoMapper;

    public NotificationService(NotificationRepository notificationRepository,
                               UserRepository userRepository,
                               EmailNotificationService emailNotificationService,
                               DtoMapper dtoMapper) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.emailNotificationService = emailNotificationService;
        this.dtoMapper = dtoMapper;
    }

    @Transactional
    public void notifyUser(User recipient, String title, String message, NotificationCategory category, String linkUrl) {
        if (recipient == null) return;
        Notification n = new Notification();
        n.setRecipientUser(recipient);
        n.setTitle(title);
        n.setMessage(message);
        n.setCategory(category);
        n.setLinkUrl(linkUrl);
        notificationRepository.save(n);
        emailNotificationService.sendEmailIfConfigured(recipient.getEmail(), "[DBU Computing FYP] " + title, message);
    }

    @Transactional
    public void notifyUsers(List<User> recipients, String title, String message, NotificationCategory category, String linkUrl) {
        if (recipients == null) return;
        for (User u : recipients) {
            notifyUser(u, title, message, category, linkUrl);
        }
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByRecipientUserIdAndReadFalse(userId);
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> getRecentNotifications(Long userId) {
        return notificationRepository.findTop8ByRecipientUserIdOrderByCreatedAtDesc(userId)
                .stream().map(dtoMapper::toNotificationDto).toList();
    }

    @Transactional(readOnly = true)
    public Page<NotificationDto> getNotificationsPage(Long userId, int page, int size) {
        return notificationRepository.findByRecipientUserIdOrderByCreatedAtDesc(userId, PageRequest.of(Math.max(0, page), size))
                .map(dtoMapper::toNotificationDto);
    }

    @Transactional
    public void markAsRead(Long notificationId, Long userId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
        if (!n.getRecipientUser().getId().equals(userId)) {
            throw new UnauthorizedAccessException("Cannot modify another user's notification.");
        }
        if (!n.isRead()) {
            n.setRead(true);
            n.setReadAt(LocalDateTime.now());
            notificationRepository.save(n);
        }
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        List<Notification> unread = notificationRepository.findByRecipientUserIdAndReadFalse(userId);
        LocalDateTime now = LocalDateTime.now();
        for (Notification n : unread) {
            n.setRead(true);
            n.setReadAt(now);
        }
        notificationRepository.saveAll(unread);
    }
}
