package com.ithelpdesk.controller;

import com.ithelpdesk.model.NotificationType;
import com.ithelpdesk.model.Role;
import com.ithelpdesk.model.User;
import com.ithelpdesk.repository.UserRepository;
import com.ithelpdesk.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:profile",
        "spring.sql.init.mode=never",
        "helpdesk.mail.enabled=true",
        "helpdesk.mail.from=helpdesk@example.org"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProfileIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired NotificationService notifications;
    @MockBean JavaMailSender sender;

    private User create(String username) {
        return users.save(new User(username, encoder.encode("password123"), "Profil Kullanıcı", Role.EMPLOYEE));
    }

    private User reload(User user) {
        return users.findById(user.getId()).orElseThrow();
    }

    @Test
    void anonymousUsersAreRedirectedToLogin() throws Exception {
        mvc.perform(get("/profile")).andExpect(status().is3xxRedirection());
    }

    @Test
    @WithMockUser("profile.view")
    void showsProfileDetails() throws Exception {
        create("profile.view");
        mvc.perform(get("/profile"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Profil Kullanıcı")))
                .andExpect(content().string(containsString("@profile.view")))
                .andExpect(content().string(containsString("Şifre Değiştir")));
    }

    @Test
    @WithMockUser("profile.edit")
    void updatesProfileAndRespectsEmailToggle() throws Exception {
        User user = create("profile.edit");

        mvc.perform(post("/profile").with(csrf())
                        .param("fullName", "  Yeni İsim  ")
                        .param("email", "edit@example.org"))
                .andExpect(redirectedUrl("/profile"))
                .andExpect(flash().attributeExists("success"));

        User saved = reload(user);
        assertThat(saved.getFullName()).isEqualTo("Yeni İsim");
        assertThat(saved.getNotificationEmail()).isEqualTo("edit@example.org");
        assertThat(saved.isEmailNotificationsEnabled()).isFalse();

        notifications.createNotification(NotificationType.COMMENT_ADDED, "Yorum", "x", saved, null);
        verifyNoInteractions(sender);
        assertThat(notifications.getUnreadCount(saved)).isOne();

        mvc.perform(post("/profile").with(csrf())
                .param("fullName", "Yeni İsim")
                .param("email", "edit@example.org")
                .param("emailNotificationsEnabled", "true"));
        notifications.createNotification(NotificationType.COMMENT_ADDED, "Yorum", "x", reload(user), null);
        verify(sender).send(any(SimpleMailMessage.class));
    }

    @Test
    @WithMockUser("profile.invalid")
    void rejectsBlankNameAndInvalidEmail() throws Exception {
        User user = create("profile.invalid");

        mvc.perform(post("/profile").with(csrf()).param("fullName", "   ").param("email", ""))
                .andExpect(flash().attributeExists("error"));
        mvc.perform(post("/profile").with(csrf()).param("fullName", "Ad").param("email", "invalid"))
                .andExpect(flash().attributeExists("error"));

        assertThat(reload(user).getFullName()).isEqualTo("Profil Kullanıcı");
    }

    @Test
    @WithMockUser("profile.password")
    void changesPasswordOnlyWithCorrectCurrentPassword() throws Exception {
        User user = create("profile.password");

        mvc.perform(post("/profile/password").with(csrf())
                        .param("currentPassword", "wrong")
                        .param("newPassword", "newpassword1")
                        .param("confirmPassword", "newpassword1"))
                .andExpect(redirectedUrl("/profile#password"))
                .andExpect(flash().attribute("passwordError", "Mevcut şifre hatalı."));
        assertThat(encoder.matches("password123", reload(user).getPassword())).isTrue();

        mvc.perform(post("/profile/password").with(csrf())
                        .param("currentPassword", "password123")
                        .param("newPassword", "newpassword1")
                        .param("confirmPassword", "newpassword1"))
                .andExpect(flash().attributeExists("success"));
        assertThat(encoder.matches("newpassword1", reload(user).getPassword())).isTrue();
    }
}
