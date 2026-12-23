package com.ithelpdesk.controller;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.sql.init.mode=never")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        User employee = new User("testuser", passwordEncoder.encode("pass123"), "Test User", Role.EMPLOYEE);
        userRepository.save(employee);
    }

    // --- Authentication Tests ---

    @Test
    void unauthenticatedUserIsRedirectedToLogin() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void loginPageIsAccessible() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk());
    }

    @Test
    void registerPageIsAccessible() throws Exception {
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk());
    }

    @Test
    void authenticatedUserCanAccessDashboard() throws Exception {
        mockMvc.perform(get("/dashboard")
                        .with(user("testuser").roles("EMPLOYEE")))
                .andExpect(status().isOk());
    }

    // --- CSRF Tests ---

    @Test
    void postWithoutCsrfTokenIsForbidden() throws Exception {
        mockMvc.perform(post("/requests/new")
                        .with(user("testuser").roles("EMPLOYEE"))
                        .param("description", "Test request")
                        .param("category", "HARDWARE")
                        .param("priority", "MEDIUM"))
                .andExpect(status().isForbidden());
    }

    @Test
    void postWithCsrfTokenIsAccepted() throws Exception {
        mockMvc.perform(post("/requests/new")
                        .with(user("testuser").roles("EMPLOYEE"))
                        .with(csrf())
                        .param("description", "Test request")
                        .param("category", "HARDWARE")
                        .param("priority", "MEDIUM"))
                .andExpect(status().is3xxRedirection());
    }

    // --- Security Header Tests ---

    @Test
    void securityHeadersArePresent() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-XSS-Protection", "1; mode=block"))
                .andExpect(header().string("X-Frame-Options", "SAMEORIGIN"));
    }

    // --- Role-Based Access Tests ---

    @Test
    void employeeCannotAccessManagerEndpoints() throws Exception {
        mockMvc.perform(get("/manager/reports")
                        .with(user("testuser").roles("EMPLOYEE")))
                .andExpect(status().isForbidden());
    }

    @Test
    void managerCanAccessManagerEndpoints() throws Exception {
        User manager = new User("manager", passwordEncoder.encode("pass123"), "Manager User", Role.MANAGER);
        userRepository.save(manager);

        mockMvc.perform(get("/manager/reports")
                        .with(user("manager").roles("MANAGER")))
                .andExpect(status().isOk());
    }

    // --- Static Resources ---

    @Test
    void staticResourcesAreAccessibleWithoutAuth() throws Exception {
        mockMvc.perform(get("/css/style.css"))
                .andExpect(status().isOk());
    }
}
