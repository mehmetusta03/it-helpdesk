package com.ithelpdesk.service;

import com.ithelpdesk.model.NotificationType;

// Only pass non-sensitive details beyond the database transaction.
public record EmailNotification(String recipient, NotificationType type, Long requestId) {
    String subject() {
        String event = switch (type) {
            case STATUS_CHANGED -> "Talep durumu değişti";
            case TECHNICIAN_ASSIGNED -> "Teknisyen atandı";
            case SLA_WARNING -> "SLA süresi dolmak üzere";
            case SLA_BREACHED -> "SLA süresi aşıldı";
            case COMMENT_ADDED -> "Yeni yorum eklendi";
            case REQUEST_CREATED -> "Talep oluşturuldu";
            case PRIORITY_ESCALATED -> "Talep önceliği yükseltildi";
        };
        return requestId == null ? event : "Talep #" + requestId + " — " + event;
    }

    String body() {
        return """
                %s

                Ayrıntılar için IT Help Desk hesabınıza giriş yapıp Bildirimler sayfasını açın.
                E-posta tercihinizi aynı sayfadan değiştirebilirsiniz.
                """.formatted(subject());
    }
}
