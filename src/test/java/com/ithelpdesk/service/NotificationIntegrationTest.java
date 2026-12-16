package com.ithelpdesk.service;

import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:notifications",
        "spring.sql.init.mode=never",
        "helpdesk.mail.enabled=true",
        "helpdesk.mail.from=helpdesk@example.org"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationIntegrationTest {
    @Autowired NotificationService notifications;
    @Autowired UserRepository users;
    @Autowired TransactionTemplate transaction;
    @Autowired MockMvc mvc;
    @MockBean JavaMailSender sender;

    private User subscribe(String username) {
        User user = new User(username, "pass", "Test User", Role.EMPLOYEE);
        user.setNotificationEmail(username + "@example.org");
        return users.save(user);
    }

    private void comment(User recipient) {
        notifications.createNotification(NotificationType.COMMENT_ADDED,
                "Yorum", "Gizli içerik", recipient, null);
    }

    @Test
    void sendsOnlyAfterCommitAndOmitsPrivateContent() {
        User user = subscribe("commit");
        transaction.executeWithoutResult(status -> {
            comment(user);
            verifyNoInteractions(sender);
        });
        ArgumentCaptor<SimpleMailMessage> mail = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender).send(mail.capture());
        assertThat(mail.getValue().getTo()).containsExactly("commit@example.org");
        assertThat(mail.getValue().getFrom()).isEqualTo("helpdesk@example.org");
        assertThat(mail.getValue().getText()).contains("Yeni yorum").doesNotContain("Gizli içerik");
        assertThat(notifications.getUnreadCount(user)).isOne();
    }

    @Test
    void rollbackCancelsBothChannels() {
        User user = subscribe("rollback");
        transaction.executeWithoutResult(status -> {
            comment(user);
            status.setRollbackOnly();
        });
        verifyNoInteractions(sender);
        assertThat(notifications.getUnreadCount(user)).isZero();
    }

    @Test
    void mailFailurePreservesInAppNotification() {
        User user = subscribe("failure");
        doThrow(new MailSendException("offline")).when(sender).send(any(SimpleMailMessage.class));
        comment(user);
        verify(sender).send(any(SimpleMailMessage.class));
        assertThat(notifications.getUnreadCount(user)).isOne();
    }

    @Test
    @WithMockUser("preferences")
    void preferencesValidateAddressAndAllowOptOut() throws Exception {
        User user = users.save(new User("preferences", "pass", "Test User", Role.EMPLOYEE));
        comment(user);
        verifyNoInteractions(sender);
        mvc.perform(post("/notifications/email").with(csrf()).param("email", "test@example.org"))
                .andExpect(redirectedUrl("/notifications"));
        mvc.perform(get("/notifications")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("test@example.org")));
        mvc.perform(post("/notifications/email").with(csrf()).param("email", "invalid"))
                .andExpect(flash().attributeExists("error"));
        assertThat(users.findById(user.getId()).orElseThrow().getNotificationEmail()).isEqualTo("test@example.org");
        mvc.perform(post("/notifications/email").with(csrf()).param("email", ""))
                .andExpect(flash().attributeExists("success"));
        comment(users.findById(user.getId()).orElseThrow());
        verifyNoInteractions(sender);
        assertThat(notifications.getUnreadCount(user)).isEqualTo(2);
    }
}
