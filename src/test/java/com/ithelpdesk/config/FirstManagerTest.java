package com.ithelpdesk.config;

import com.ithelpdesk.model.Role;
import com.ithelpdesk.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/** KAN-37: production has no demo users, so the first manager comes from the settings. Uses its own database. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:firstmanager;DB_CLOSE_DELAY=-1",
        "helpdesk.admin.username=first.manager",
        "helpdesk.admin.password=first-pass"
})
@ActiveProfiles("test")
class FirstManagerTest {
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;

    @Test
    void firstManagerIsCreatedAtStartup() {
        assertThat(users.findByRole(Role.MANAGER)).singleElement().satisfies(user -> {
            assertThat(user.getUsername()).isEqualTo("first.manager");
            assertThat(encoder.matches("first-pass", user.getPassword())).isTrue();
        });
    }
}
