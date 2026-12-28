package com.ithelpdesk.service;

import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private NotificationService notificationService;

    private User employee;
    private User technician;
    private ServiceRequest request;

    @BeforeEach
    void setUp() {
        employee = new User("emp01", "pass", "Ali Veli", Role.EMPLOYEE);
        employee.setId(1L);

        technician = new User("tech01", "pass", "Ahmet Teknisyen", Role.TECHNICIAN);
        technician.setId(2L);

        request = new ServiceRequest();
        request.setId(100L);
        request.setDescription("Yazıcı çalışmıyor");
        request.setCategory(RequestCategory.HARDWARE);
        request.setPriority(Priority.MEDIUM);
        request.setStatus(RequestStatus.OPEN);
        request.setRequester(employee);
        request.setAssignedTechnician(technician);
    }

    @Test
    void createNotification_shouldSaveAndReturn() {
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> {
            Notification n = inv.getArgument(0);
            n.setId(1L);
            return n;
        });

        Notification result = notificationService.createNotification(
                NotificationType.STATUS_CHANGED, "Test title", "Test message", employee, request);

        assertNotNull(result);
        assertEquals(NotificationType.STATUS_CHANGED, result.getType());
        assertEquals("Test title", result.getTitle());
        assertEquals(employee, result.getRecipient());
        assertFalse(result.isRead());
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void notificationTexts_shouldUseTurkishLabels() {
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));
        ArgumentCaptor<Notification> saved = ArgumentCaptor.forClass(Notification.class);

        notificationService.notifyStatusChange(request, RequestStatus.OPEN, RequestStatus.IN_PROGRESS);
        notificationService.notifyPriorityEscalation(request, Priority.MEDIUM, Priority.HIGH);

        verify(notificationRepository, atLeast(3)).save(saved.capture());
        List<String> messages = saved.getAllValues().stream().map(Notification::getMessage).toList();
        assertTrue(messages.contains("Talep durumu Açık → Devam Ediyor olarak güncellendi."), messages.toString());
        assertTrue(messages.contains("Talep önceliği Orta → Yüksek olarak yükseltildi."), messages.toString());
    }

    @Test
    void notifyStatusChange_shouldNotifyRequesterAndTechnician() {
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        notificationService.notifyStatusChange(request, RequestStatus.OPEN, RequestStatus.IN_PROGRESS);

        // Should create 2 notifications: requester + technician
        verify(notificationRepository, times(2)).save(any(Notification.class));
    }

    @Test
    void notifyStatusChange_shouldNotDuplicateIfRequesterIsTechnician() {
        request.setAssignedTechnician(employee); // same person
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        notificationService.notifyStatusChange(request, RequestStatus.OPEN, RequestStatus.IN_PROGRESS);

        // Should create only 1 notification (they're the same user)
        verify(notificationRepository, times(1)).save(any(Notification.class));
    }

    @Test
    void notifyAssignment_shouldNotifyTechnicianAndRequester() {
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        notificationService.notifyAssignment(request, technician);

        // Technician + Requester
        verify(notificationRepository, times(2)).save(any(Notification.class));
    }

    @Test
    void notifySlaWarning_shouldNotifyAssignedTechnician() {
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        notificationService.notifySlaWarning(request);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertEquals(NotificationType.SLA_WARNING, captor.getValue().getType());
        assertEquals(technician, captor.getValue().getRecipient());
    }

    @Test
    void notifySlaBreach_shouldNotifyAssignedTechnician() {
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        notificationService.notifySlaBreach(request);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertEquals(NotificationType.SLA_BREACHED, captor.getValue().getType());
    }

    @Test
    void getUnreadNotifications_shouldReturnOnlyUnread() {
        Notification n1 = new Notification();
        n1.setRead(false);
        Notification n2 = new Notification();
        n2.setRead(false);

        when(notificationRepository.findByRecipientAndReadFalseOrderByCreatedAtDesc(employee))
                .thenReturn(Arrays.asList(n1, n2));

        List<Notification> result = notificationService.getUnreadNotifications(employee);
        assertEquals(2, result.size());
    }

    @Test
    void getUnreadCount_shouldReturnCorrectCount() {
        when(notificationRepository.countByRecipientAndReadFalse(employee)).thenReturn(5L);

        long count = notificationService.getUnreadCount(employee);
        assertEquals(5L, count);
    }

    @Test
    void markAsRead_shouldUpdateReadStatus() {
        Notification notification = new Notification();
        notification.setId(1L);
        notification.setRead(false);

        when(notificationRepository.findByIdAndRecipient(1L, employee)).thenReturn(Optional.of(notification));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        Notification result = notificationService.markAsRead(1L, employee);

        assertTrue(result.isRead());
        assertNotNull(result.getReadAt());
    }

    @Test
    void markAsRead_shouldThrowIfNotFound() {
        when(notificationRepository.findByIdAndRecipient(999L, employee)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> notificationService.markAsRead(999L, employee));
    }

    @Test
    void deleteNotification_shouldDeleteOnlyOwnedRecord() {
        Notification notification = new Notification();
        notification.setId(7L);
        notification.setRecipient(employee);
        when(notificationRepository.findByIdAndRecipient(7L, employee)).thenReturn(Optional.of(notification));

        notificationService.deleteNotification(7L, employee);

        verify(notificationRepository).delete(notification);
    }

    @Test
    void deleteNotification_shouldNotDeleteMissingOrForeignRecord() {
        when(notificationRepository.findByIdAndRecipient(7L, technician)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> notificationService.deleteNotification(7L, technician));
        verify(notificationRepository, never()).delete(any(Notification.class));
        verify(notificationRepository, never()).deleteById(anyLong());
    }

    @Test
    void markAllAsRead_shouldMarkAllUnreadForUser() {
        Notification n1 = new Notification();
        n1.setRead(false);
        Notification n2 = new Notification();
        n2.setRead(false);

        when(notificationRepository.findByRecipientAndReadFalseOrderByCreatedAtDesc(employee))
                .thenReturn(Arrays.asList(n1, n2));

        notificationService.markAllAsRead(employee);

        assertTrue(n1.isRead());
        assertTrue(n2.isRead());
        verify(notificationRepository).saveAll(anyList());
    }

    @Test
    void notifyPriorityEscalation_shouldNotifyTechnicianAndRequester() {
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        notificationService.notifyPriorityEscalation(request, Priority.LOW, Priority.HIGH);

        verify(notificationRepository, times(2)).save(any(Notification.class));
    }
}
