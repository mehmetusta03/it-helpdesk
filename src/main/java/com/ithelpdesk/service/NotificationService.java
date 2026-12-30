package com.ithelpdesk.service;

import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.NotificationRepository;
import com.ithelpdesk.web.UiLabels;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class NotificationService {

    private static final UiLabels LABELS = UiLabels.defaults();

    private final NotificationRepository notificationRepository;

    private final ApplicationEventPublisher events;

    public NotificationService(NotificationRepository notificationRepository, ApplicationEventPublisher events) {
        this.notificationRepository = notificationRepository;
        this.events = events;
    }

    // --- Create Notifications ---

    public Notification createNotification(NotificationType type, String title, String message,
                                            User recipient, ServiceRequest relatedRequest) {
        Notification notification = new Notification();
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setRecipient(recipient);
        notification.setRelatedRequest(relatedRequest);
        notification.setRead(false);
        notification.setCreatedAt(LocalDateTime.now());
        Notification saved = notificationRepository.save(notification);
        String email = recipient.getNotificationEmail();
        if (recipient.isEmailNotificationsEnabled() && email != null && !email.isBlank()) {
            events.publishEvent(new EmailNotification(email, type,
                    relatedRequest == null ? null : relatedRequest.getId()));
        }
        return saved;
    }

    // --- Event-based notification creation ---

    public void notifyStatusChange(ServiceRequest request, RequestStatus oldStatus, RequestStatus newStatus) {
        String title = "Talep #" + request.getId() + " durumu değişti";
        String message = "Talep durumu " + LABELS.label(oldStatus) + " → " + LABELS.label(newStatus) + " olarak güncellendi.";

        // Notify requester
        if (request.getRequester() != null) {
            createNotification(NotificationType.STATUS_CHANGED, title, message,
                    request.getRequester(), request);
        }

        // Notify assigned technician if exists and is not the requester
        if (request.getAssignedTechnician() != null &&
                !request.getAssignedTechnician().equals(request.getRequester())) {
            createNotification(NotificationType.STATUS_CHANGED, title, message,
                    request.getAssignedTechnician(), request);
        }
    }

    public void notifyAssignment(ServiceRequest request, User technician) {
        String title = "Yeni görev atandı: Talep #" + request.getId();
        String message = "Size \"" + request.getDescription() + "\" talebi atanmıştır. Öncelik: " + LABELS.label(request.getPriority());
        createNotification(NotificationType.TECHNICIAN_ASSIGNED, title, message, technician, request);

        // Notify requester that a technician has been assigned
        if (request.getRequester() != null) {
            String requesterTitle = "Talep #" + request.getId() + " için teknisyen atandı";
            String requesterMessage = technician.getFullName() + " talebinize teknisyen olarak atanmıştır.";
            createNotification(NotificationType.TECHNICIAN_ASSIGNED, requesterTitle, requesterMessage,
                    request.getRequester(), request);
        }
    }

    public void notifySlaWarning(ServiceRequest request) {
        String title = "SLA uyarısı: Talep #" + request.getId();
        String message = "Talep #" + request.getId() + " SLA süresine yaklaşıyor. Öncelik: " + LABELS.label(request.getPriority());

        if (request.getAssignedTechnician() != null) {
            createNotification(NotificationType.SLA_WARNING, title, message,
                    request.getAssignedTechnician(), request);
        }
    }

    public void notifySlaBreach(ServiceRequest request) {
        String title = "SLA ihlali: Talep #" + request.getId();
        String message = "Talep #" + request.getId() + " SLA süresini aşmıştır! Acil müdahale gerekiyor.";

        if (request.getAssignedTechnician() != null) {
            createNotification(NotificationType.SLA_BREACHED, title, message,
                    request.getAssignedTechnician(), request);
        }
    }

    public void notifyPriorityEscalation(ServiceRequest request, Priority oldPriority, Priority newPriority) {
        String title = "Öncelik yükseltildi: Talep #" + request.getId();
        String message = "Talep önceliği " + LABELS.label(oldPriority) + " → " + LABELS.label(newPriority) + " olarak yükseltildi.";

        if (request.getAssignedTechnician() != null) {
            createNotification(NotificationType.PRIORITY_ESCALATED, title, message,
                    request.getAssignedTechnician(), request);
        }

        if (request.getRequester() != null) {
            createNotification(NotificationType.PRIORITY_ESCALATED, title, message,
                    request.getRequester(), request);
        }
    }

    // --- Read Operations ---

    public List<Notification> getNotificationsForUser(User user) {
        return notificationRepository.findByRecipientOrderByCreatedAtDesc(user);
    }

    public Page<Notification> getNotificationsForUserPaged(User user, Pageable pageable) {
        return notificationRepository.findByRecipientOrderByCreatedAtDesc(user, pageable);
    }

    public List<Notification> getUnreadNotifications(User user) {
        return notificationRepository.findByRecipientAndReadFalseOrderByCreatedAtDesc(user);
    }

    public long getUnreadCount(User user) {
        return notificationRepository.countByRecipientAndReadFalse(user);
    }

    // --- Mark as Read ---

    public Notification markAsRead(Long notificationId, User recipient) {
        Notification notification = ownedNotification(notificationId, recipient);
        notification.setRead(true);
        notification.setReadAt(LocalDateTime.now());
        return notificationRepository.save(notification);
    }

    public void markAllAsRead(User user) {
        List<Notification> unread = notificationRepository.findByRecipientAndReadFalseOrderByCreatedAtDesc(user);
        for (Notification notification : unread) {
            notification.setRead(true);
            notification.setReadAt(LocalDateTime.now());
        }
        notificationRepository.saveAll(unread);
    }

    // --- Delete ---

    public void deleteNotification(Long notificationId, User recipient) {
        notificationRepository.delete(ownedNotification(notificationId, recipient));
    }

    private Notification ownedNotification(Long notificationId, User recipient) {
        return notificationRepository.findByIdAndRecipient(notificationId, recipient)
                .orElseThrow(() -> new IllegalArgumentException("Bildirim bulunamadı."));
    }
}
