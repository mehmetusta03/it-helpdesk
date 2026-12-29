package com.ithelpdesk.tdd;

import com.ithelpdesk.config.SecurityConfig;
import com.ithelpdesk.controller.AuthController;
import com.ithelpdesk.model.Role;
import com.ithelpdesk.service.CustomUserDetailsService;
import com.ithelpdesk.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * TDD Cycle #3 — Manager Role Self-Registration Block (Utku Yüksel)
 *
 * RED:   Test expects POST /register with role=MANAGER to redirect with error
 * GREEN: AuthController blocks MANAGER role in register()
 * REFACTOR: Extract SELF_REGISTRATION_ROLES constant, remove MANAGER from dropdown
 */
@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
@DisplayName("TDD #3: MANAGER role blocked from self-registration")
class ManagerRoleRegistrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    @DisplayName("RED → POST /register with MANAGER role should redirect with error")
    void registerAsManager_shouldBeBlocked() throws Exception {
        mockMvc.perform(post("/register")
                        .param("username", "hacker")
                        .param("password", "pass123")
                        .param("fullName", "Hacker Test")
                        .param("role", "MANAGER")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/register"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    @DisplayName("GREEN → POST /register with EMPLOYEE role should succeed")
    void registerAsEmployee_shouldSucceed() throws Exception {
        mockMvc.perform(post("/register")
                        .param("username", "newuser")
                        .param("password", "pass123")
                        .param("fullName", "New User")
                        .param("role", "EMPLOYEE")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    @DisplayName("GREEN → GET /register should not offer MANAGER")
    @WithMockUser
    void registerPage_shouldExcludeManagerRole() throws Exception {
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("MANAGER"))));
    }
}
