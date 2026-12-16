package com.ithelpdesk.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@ConditionalOnProperty(name = "helpdesk.mail.enabled", havingValue = "true")
public class NotificationEmailService {
    private static final Logger log = LoggerFactory.getLogger(NotificationEmailService.class);
    private final JavaMailSender sender;
    private final String from;

    public NotificationEmailService(JavaMailSender sender, @Value("${helpdesk.mail.from}") String from) {
        if (from.isBlank()) {
            throw new IllegalArgumentException("Set HELPDESK_MAIL_FROM when enabling email");
        }
        this.sender = sender;
        this.from = from;
    }

    @TransactionalEventListener
    public void send(EmailNotification event) {
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(from);
        mail.setTo(event.recipient());
        mail.setSubject(event.subject());
        mail.setText(event.body());
        try {
            sender.send(mail);
        } catch (MailException ex) {
            log.warn("Email delivery failed for {} on request {} ({})",
                    event.type(), event.requestId(), ex.getClass().getSimpleName());
        }
    }
}
