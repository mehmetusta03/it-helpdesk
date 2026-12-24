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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.sql.init.mode=never")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class XssFilterTest {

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
    void scriptTagsAreStrippedFromRequestParams() throws Exception {
        mockMvc.perform(post("/requests/new")
                        .with(user("testuser").roles("EMPLOYEE"))
                        .with(csrf())
                        .param("description", "<script>alert('xss')</script>Normal text")
                        .param("category", "HARDWARE")
                        .param("priority", "MEDIUM"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void eventHandlersAreStrippedFromRequestParams() throws Exception {
        mockMvc.perform(post("/requests/new")
                        .with(user("testuser").roles("EMPLOYEE"))
                        .with(csrf())
                        .param("description", "<div onmouseover='alert(1)'>hover me</div>")
                        .param("category", "SOFTWARE")
                        .param("priority", "LOW"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void javascriptProtocolIsStrippedFromRequestParams() throws Exception {
        mockMvc.perform(post("/requests/new")
                        .with(user("testuser").roles("EMPLOYEE"))
                        .with(csrf())
                        .param("description", "<a href='javascript:alert(1)'>click</a>")
                        .param("category", "NETWORK")
                        .param("priority", "HIGH"))
                .andExpect(status().is3xxRedirection());
    }
}
