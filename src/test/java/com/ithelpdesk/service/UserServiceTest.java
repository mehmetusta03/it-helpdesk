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

    @Test
    @DisplayName("getById throws for non-existent user")
    void getById_notFound_throws() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> userService.getById(999L));
    }
}
