package com.ithelpdesk.service;

import com.ithelpdesk.model.Role;
import com.ithelpdesk.model.User;
import com.ithelpdesk.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserService - Registration and Lookup")
class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    @DisplayName("register creates user with encoded password")
    void register_success() {
        when(userRepository.findByUsername("test")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("pass123")).thenReturn("$encoded$");
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        User result = userService.register("test", "pass123", "Test User", Role.EMPLOYEE);

        assertEquals("test", result.getUsername());
        assertEquals("$encoded$", result.getPassword());
        assertEquals(Role.EMPLOYEE, result.getRole());
        verify(passwordEncoder).encode("pass123");
    }

    @Test
    @DisplayName("register throws for duplicate username")
    void register_duplicateUsername_throws() {
        when(userRepository.findByUsername("existing")).thenReturn(Optional.of(new User()));

        assertThrows(IllegalArgumentException.class, () ->
                userService.register("existing", "pass", "Name", Role.EMPLOYEE));

        verify(userRepository, never()).save(any());
    }

    private User existing(String encodedPassword) {
        User user = new User("ali", encodedPassword, "Ali Veli", Role.EMPLOYEE);
        when(userRepository.findByUsername("ali")).thenReturn(Optional.of(user));
        return user;
    }

    @Test
    @DisplayName("updateProfile stores name, email and toggle")
    void updateProfile_updatesFields() {
        User user = existing("$old$");

        userService.updateProfile("ali", "Ali Yeni", "ali@example.org", false);

        assertEquals("Ali Yeni", user.getFullName());
        assertEquals("ali@example.org", user.getNotificationEmail());
        assertFalse(user.isEmailNotificationsEnabled());
    }

    @Test
    @DisplayName("updateProfile clears empty email")
    void updateProfile_emptyEmail_clears() {
        User user = existing("$old$");
        user.setNotificationEmail("old@example.org");

        userService.updateProfile("ali", "Ali Veli", "", true);

        assertNull(user.getNotificationEmail());
    }

    @Test
    @DisplayName("email notifications default to enabled for existing accounts")
    void emailNotifications_defaultEnabled() {
        assertTrue(new User().isEmailNotificationsEnabled());
    }

    @Test
    @DisplayName("changePassword encodes new password when current matches")
    void changePassword_success() {
        User user = existing("$old$");
        when(passwordEncoder.matches("current1", "$old$")).thenReturn(true);
        when(passwordEncoder.matches("newpass12", "$old$")).thenReturn(false);
        when(passwordEncoder.encode("newpass12")).thenReturn("$new$");

        userService.changePassword("ali", "current1", "newpass12", "newpass12");

        assertEquals("$new$", user.getPassword());
    }

    @Test
    @DisplayName("changePassword rejects wrong current password")
    void changePassword_wrongCurrent_throws() {
        User user = existing("$old$");
        when(passwordEncoder.matches("wrong", "$old$")).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () ->
                userService.changePassword("ali", "wrong", "newpass12", "newpass12"));
        assertEquals("$old$", user.getPassword());
    }

    @Test
    @DisplayName("changePassword rejects short, mismatched or unchanged passwords")
    void changePassword_invalidNewPassword_throws() {
        User user = existing("$old$");
        when(passwordEncoder.matches("current1", "$old$")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () ->
                userService.changePassword("ali", "current1", "short", "short"));
        assertThrows(IllegalArgumentException.class, () ->
                userService.changePassword("ali", "current1", "newpass12", "newpass13"));
        assertThrows(IllegalArgumentException.class, () ->
                userService.changePassword("ali", "current1", "current1", "current1"));

        assertEquals("$old$", user.getPassword());
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    @DisplayName("getById throws for non-existent user")
    void getById_notFound_throws() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> userService.getById(999L));
    }
}
