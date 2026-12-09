package com.university.supervision.service;

import com.university.supervision.entity.Notification;
import com.university.supervision.entity.User;
import com.university.supervision.enums.NotificationCategory;
import com.university.supervision.exception.UnauthorizedAccessException;
import com.university.supervision.mapper.DtoMapper;
import com.university.supervision.repository.NotificationRepository;
import com.university.supervision.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceMockitoTest {

    @Mock private NotificationRepository notificationRepository;
    @Mock private UserRepository userRepository;
    @Mock private EmailNotificationService emailNotificationService;
    @Mock private DtoMapper dtoMapper;

    @InjectMocks private NotificationService notificationService;

    @Test
    void persistsNotificationAndDispatchesEmailHook() {
        User recipient = new User();
        recipient.setEmail("abebe.t@dbu.edu.et");

        notificationService.notifyUser(recipient, "Proposal Approved", "Your proposal is approved.",
                NotificationCategory.PROPOSAL, "/student/proposals");

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertEquals("Proposal Approved", captor.getValue().getTitle());
        assertEquals(NotificationCategory.PROPOSAL, captor.getValue().getCategory());
        verify(emailNotificationService).sendEmailIfConfigured(
                eq("abebe.t@dbu.edu.et"),
                contains("Proposal Approved"),
                eq("Your proposal is approved."));
    }

    @Test
    void preventsUserFromMarkingAnotherUsersNotificationAsRead() {
        User owner = new User() {
            @Override
            public Long getId() { return 10L; }
        };
        Notification n = new Notification();
        n.setRecipientUser(owner);
        when(notificationRepository.findById(5L)).thenReturn(Optional.of(n));

        assertThrows(UnauthorizedAccessException.class, () -> notificationService.markAsRead(5L, 99L));
    }
}
