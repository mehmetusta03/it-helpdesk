package com.ithelpdesk.config;

import com.ithelpdesk.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Creates the first manager from HELPDESK_ADMIN_USERNAME and HELPDESK_ADMIN_PASSWORD.
 * Does nothing once a manager exists, so the settings never overwrite an account.
 */
@Component
public class FirstManagerInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(FirstManagerInitializer.class);

    private final UserService userService;
    private final String username;
    private final String password;

    public FirstManagerInitializer(UserService userService,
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
        if (username.isEmpty()) {
            log.warn("No manager account exists. Set HELPDESK_ADMIN_USERNAME and HELPDESK_ADMIN_PASSWORD and restart.");
            return;
        }
        userService.createFirstManager(username, password);
        log.info("First manager account created");
    }
}
