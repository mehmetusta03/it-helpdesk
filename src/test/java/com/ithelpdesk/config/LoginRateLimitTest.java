package com.ithelpdesk.config;

import com.ithelpdesk.model.Role;
import com.ithelpdesk.model.User;
import com.ithelpdesk.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** KAN-49: sign-in attempts are limited, and a client cannot avoid the limit with X-Forwarded-For. */
@SpringBootTest(properties = {
        "spring.sql.init.mode=never",
        "helpdesk.rate-limit.max-requests=20",
        "helpdesk.rate-limit.login-attempts=3",
        "helpdesk.rate-limit.trusted-proxies=10.49.0.100"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class LoginRateLimitTest {
    private static final String PROXY = "10.49.0.100";

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;

    @BeforeEach
    void setUp() {
        users.save(new User("limit.user", encoder.encode("right-pass"), "Limit User", Role.EMPLOYEE));
    }

    private int send(MockHttpServletRequestBuilder request, String address, String forwardedFor) throws Exception {
        if (forwardedFor != null) {
            request.header("X-Forwarded-For", forwardedFor);
        }
        return mvc.perform(request.with(r -> { r.setRemoteAddr(address); return r; }))
                .andReturn().getResponse().getStatus();
    }

    private int signIn(String address, String forwardedFor, String password) throws Exception {
        return send(post("/login").with(csrf()).param("username", "limit.user").param("password", password),
                address, forwardedFor);
    }

    @Test
    void attemptAboveTheLimitGets429() throws Exception {
        for (int i = 1; i <= 3; i++) {
            assertThat(signIn("10.49.0.1", null, "wrong")).as("attempt " + i).isEqualTo(302);
        }
        assertThat(signIn("10.49.0.1", null, "wrong")).isEqualTo(429);
        // Guessing the password after the limit does not help either
        assertThat(signIn("10.49.0.1", null, "right-pass")).isEqualTo(429);
    }

    @Test
    void changingTheHeaderDoesNotResetTheLimit() throws Exception {
        for (int i = 1; i <= 3; i++) {
            signIn("10.49.0.2", "1.1.1." + i, "wrong");
        }
        assertThat(signIn("10.49.0.2", "1.1.1.4", "wrong")).isEqualTo(429);
    }

    @Test
    void changingTheHeaderDoesNotResetTheGeneralLimit() throws Exception {
        for (int i = 1; i <= 20; i++) {
            assertThat(send(get("/login"), "10.49.0.3", "2.2.2." + i)).as("request " + i).isEqualTo(200);
        }
        assertThat(send(get("/login"), "10.49.0.3", "2.2.2.21")).isEqualTo(429);
    }

    @Test
    void clientsBehindATrustedProxyAreCountedSeparately() throws Exception {
        for (int i = 1; i <= 3; i++) {
            signIn(PROXY, "3.3.3.1", "wrong");
        }
        assertThat(signIn(PROXY, "3.3.3.1", "wrong")).isEqualTo(429);
        assertThat(signIn(PROXY, "3.3.3.2", "wrong")).isEqualTo(302);
    }

    /** A proxy appends the real address, so only the last entry can be trusted. */
    @Test
    void entriesAddedByTheClientBeforeTheProxyAreIgnored() throws Exception {
        for (int i = 1; i <= 3; i++) {
            signIn(PROXY, "9.9.9." + i + ", 4.4.4.4", "wrong");
        }
        assertThat(signIn(PROXY, "9.9.9.9, 4.4.4.4", "wrong")).isEqualTo(429);
    }

    @Test
    void styleSheetsAndScriptsAreNotCounted() throws Exception {
        for (int i = 1; i <= 25; i++) {
            assertThat(send(get(i % 2 == 0 ? "/css/style.css" : "/js/app.js"), "10.49.0.5", null)).isEqualTo(200);
        }
        assertThat(send(get("/login"), "10.49.0.5", null)).isEqualTo(200);
    }

    @Test
    void openingTheLoginPageIsNotAnAttempt() throws Exception {
        for (int i = 1; i <= 5; i++) {
            assertThat(send(get("/login"), "10.49.0.4", null)).isEqualTo(200);
        }
        assertThat(signIn("10.49.0.4", null, "right-pass")).isEqualTo(302);
    }
}
