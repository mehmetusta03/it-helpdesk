package com.ithelpdesk.controller;

import com.ithelpdesk.config.SecurityConfig;
import com.ithelpdesk.model.Role;
import com.ithelpdesk.service.CustomUserDetailsService;
import com.ithelpdesk.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.arrayContaining;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {
    @Autowired MockMvc mvc;
    @MockBean UserService users;
    @MockBean CustomUserDetailsService userDetails;

    private MockHttpServletRequestBuilder registration() {
        return post("/register").param("username", "sam").param("password", "test-pass")
                .param("fullName", "Sam Doe").param("role", "EMPLOYEE");
    }

    @Test
    void registrationFormOffersTheSupportedRoles() throws Exception {
        mvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attribute("roles", arrayContaining(Role.EMPLOYEE, Role.TECHNICIAN)));
    }

    @Test
    void validRegistrationRedirectsToLogin() throws Exception {
        mvc.perform(registration().with(csrf()))
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attributeExists("success"));
        verify(users).register("sam", "test-pass", "Sam Doe", Role.EMPLOYEE);
    }

    @Test
    void duplicateUsernameReturnsToFormWithError() throws Exception {
        when(users.register("sam", "test-pass", "Sam Doe", Role.EMPLOYEE))
                .thenThrow(new IllegalArgumentException("Username already exists: sam"));

        mvc.perform(registration().with(csrf()))
                .andExpect(redirectedUrl("/register"))
                .andExpect(flash().attribute("error", "Username already exists: sam"));
    }

    @Test
    void missingCsrfTokenPreventsRegistration() throws Exception {
        mvc.perform(registration()).andExpect(status().isForbidden());
        verifyNoInteractions(users);
    }
}
