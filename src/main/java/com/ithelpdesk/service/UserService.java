package com.ithelpdesk.service;

import com.ithelpdesk.model.Role;
import com.ithelpdesk.model.User;
import com.ithelpdesk.repository.UserRepository;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.validation.annotation.Validated;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Validated
@Transactional
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    public static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** Self-registration never grants a privileged role; a manager changes roles afterwards. */
    public User register(String username, String password, String fullName) {
        return createUser(username, password, fullName, Role.EMPLOYEE);
    }

    public User createManager(String username, String password) {
        return createUser(username, password, username, Role.MANAGER);
    }

    public boolean hasManager() {
        return !userRepository.findByRole(Role.MANAGER).isEmpty();
    }

    /** Managers cannot change their own role, so at least one manager always remains. */
    public User changeRole(Long userId, Role role, String managerUsername) {
        User user = getById(userId);
        if (user.getUsername().equals(managerUsername)) {
            throw new IllegalArgumentException("Kendi rolünüzü değiştiremezsiniz.");
        }
        log.info("role changed userId={} from={} to={}", userId, user.getRole(), role);
        user.setRole(role);
        return user;
    }

    private User createUser(String username, String password, String fullName, Role role) {
        requireLongEnough(password, "Şifre");
        if (userRepository.findByUsername(username).isPresent()) {
            throw new IllegalArgumentException("Username already exists: " + username);
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setFullName(fullName);
        user.setRole(role);

        return userRepository.save(user);
    }

    public void updateNotificationEmail(String username, @Email @Size(max = 254) String email) {
        User user = userRepository.findByUsername(username).orElseThrow();
        user.setNotificationEmail(email.isEmpty() ? null : email);
    }

    public void updateProfile(String username, @NotBlank @Size(max = 100) String fullName,
                              @Email @Size(max = 254) String email, boolean emailNotificationsEnabled) {
        User user = userRepository.findByUsername(username).orElseThrow();
        user.setFullName(fullName);
        user.setNotificationEmail(email.isEmpty() ? null : email);
        user.setEmailNotificationsEnabled(emailNotificationsEnabled);
    }

    public void changePassword(String username, String currentPassword, String newPassword, String confirmPassword) {
        User user = userRepository.findByUsername(username).orElseThrow();
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new IllegalArgumentException("Mevcut şifre hatalı.");
        }
        requireLongEnough(newPassword, "Yeni şifre");
        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("Yeni şifreler eşleşmiyor.");
        }
        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new IllegalArgumentException("Yeni şifre mevcut şifreden farklı olmalıdır.");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
    }

    private void requireLongEnough(String password, String label) {
        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(label + " en az " + MIN_PASSWORD_LENGTH + " karakter olmalıdır.");
        }
    }

    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public User getById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + id));
    }

    public List<User> getTechnicians() {
        return userRepository.findByRole(Role.TECHNICIAN);
    }

    public List<User> getAll() {
        return userRepository.findAll();
    }
}
