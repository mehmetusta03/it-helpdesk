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
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.sql.init.mode=never")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RateLimitFilterTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        if (userRepository.findByUsername("testuser").isEmpty()) {
            User testUser = new User("testuser", passwordEncoder.encode("pass"), "Test User", Role.EMPLOYEE);
            userRepository.save(testUser);
        }
    }

    @Test
    void normalRequestsAreAllowed() throws Exception {
        mockMvc.perform(get("/dashboard")
                        .with(user("testuser").roles("EMPLOYEE")))
                .andExpect(status().isOk());
    }

    @Test
    void multipleRequestsWithinLimitAreAllowed() throws Exception {
        for (int i = 0; i < 10; i++) {
            mockMvc.perform(get("/dashboard")
                            .with(user("testuser").roles("EMPLOYEE")))
                    .andExpect(status().isOk());
        }
    }
}
