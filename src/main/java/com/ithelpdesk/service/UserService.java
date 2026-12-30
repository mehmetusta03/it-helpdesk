package com.ithelpdesk.service;

import com.ithelpdesk.exception.UnauthorizedActionException;
import com.ithelpdesk.model.AuditAction;
import com.ithelpdesk.model.RequestStatus;
import com.ithelpdesk.model.Role;
import com.ithelpdesk.model.User;
import com.ithelpdesk.repository.ServiceRequestRepository;
import com.ithelpdesk.repository.UserRepository;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Validated
@Transactional
public class UserService {

    public static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ServiceRequestRepository requestRepository;
    private final AuditLogService auditLogService;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       ServiceRequestRepository requestRepository, AuditLogService auditLogService) {
        this.requestRepository = requestRepository;
        this.auditLogService = auditLogService;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** Registration always creates an EMPLOYEE. Staff roles are given by a manager. */
    public User register(String username, String password, String fullName) {
        return createAccount(username, password, fullName, Role.EMPLOYEE);
    }

    public boolean hasManager() {
        return !userRepository.findByRole(Role.MANAGER).isEmpty();
    }

    /** For an empty system: without a manager nobody could give roles. */
    public User createFirstManager(String username, String password) {
        if (hasManager()) {
            throw new IllegalStateException("A manager already exists");
        }
        return createAccount(username, password, username, Role.MANAGER);
    }

    public User changeRole(Long userId, Role newRole, User manager) {
        if (manager.getRole() != Role.MANAGER) {
            throw new UnauthorizedActionException("Rolleri yalnızca yönetici değiştirebilir.");
        }
        // A manager always remains, because nobody can remove their own manager role.
        if (manager.getId().equals(userId)) {
            throw new IllegalArgumentException("Kendi rolünüzü değiştiremezsiniz.");
        }
        User user = getById(userId);
        if (user.getRole() == Role.TECHNICIAN && newRole != Role.TECHNICIAN
                && requestRepository.existsByAssignedTechnicianAndStatusNot(user, RequestStatus.CLOSED)) {
            throw new IllegalArgumentException(
                    "Bu teknisyene atanmış, kapanmamış talepler var. Önce onları başka bir teknisyene atayın.");
        }
        Role oldRole = user.getRole();
        user.setRole(newRole);
        User saved = userRepository.save(user);
        if (oldRole != newRole) {
            auditLogService.log(AuditAction.ROLE_CHANGED, "User", saved.getId(),
                    oldRole.name(), newRole.name(), null, manager);
        }
        return saved;
    }

    private User createAccount(String username, String password, String fullName, Role role) {
        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Şifre en az " + MIN_PASSWORD_LENGTH + " karakter olmalıdır.");
        }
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
        if (newPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Yeni şifre en az " + MIN_PASSWORD_LENGTH + " karakter olmalıdır.");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("Yeni şifreler eşleşmiyor.");
        }
        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new IllegalArgumentException("Yeni şifre mevcut şifreden farklı olmalıdır.");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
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
        return userRepository.findAll(Sort.by("fullName", "id"));
    }
}
