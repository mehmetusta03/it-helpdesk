package com.ithelpdesk.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.sql.init.mode=never")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RateLimitFilterTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void normalRequestsAreAllowed() throws Exception {
        // A single request should be allowed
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
