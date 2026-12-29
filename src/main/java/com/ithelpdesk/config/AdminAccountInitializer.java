package com.ithelpdesk.config;

import com.ithelpdesk.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Creates the first MANAGER from HELPDESK_ADMIN_USERNAME and HELPDESK_ADMIN_PASSWORD, because
 * registration only creates employees and production has no demo users. Does nothing once any
 * manager exists, so a later restart never resets a password.
 */
@Component
public class AdminAccountInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminAccountInitializer.class);

    private final UserService userService;
    private final String username;
    private final String password;

    public AdminAccountInitializer(UserService userService,
                                   @Value("${helpdesk.admin.username:}") String username,
                                   @Value("${helpdesk.admin.password:}") String password) {
        this.userService = userService;
        this.username = username.strip();
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (userService.hasManager()) {
            return;
        }
        if (username.isEmpty() || password.isEmpty()) {
            log.warn("No MANAGER account exists. Set HELPDESK_ADMIN_USERNAME and HELPDESK_ADMIN_PASSWORD and restart.");
        } else if (userService.findByUsername(username).isPresent()) {
            // Anyone can register a name, so an existing account must not become manager by itself.
            log.warn("No MANAGER account exists and HELPDESK_ADMIN_USERNAME is already taken. Choose another username.");
        } else {
            try {
                userService.createManager(username, password);
            } catch (IllegalArgumentException e) {
                throw new IllegalStateException("HELPDESK_ADMIN_PASSWORD: " + e.getMessage(), e);
            }
            log.info("First MANAGER account created from configuration.");
        }
    }
}
