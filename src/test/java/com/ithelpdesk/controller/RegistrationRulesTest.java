package com.ithelpdesk.controller;

import com.ithelpdesk.model.Role;
import com.ithelpdesk.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** The public registration page must not hand out privileges or weak passwords. */
@SpringBootTest(properties = "spring.sql.init.mode=never")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RegistrationRulesTest {

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;

    private MockHttpServletRequestBuilder registration(String password) {
        return post("/register").with(csrf()).param("username", "new.user")
                .param("password", password).param("fullName", "New User");
    }

    @Test
    void registrationWithoutARoleCreatesAnEmployee() throws Exception {
        mvc.perform(registration("12345678")).andExpect(redirectedUrl("/login"));

        assertThat(users.findByUsername("new.user")).get()
                .satisfies(user -> assertThat(user.getRole()).isEqualTo(Role.EMPLOYEE));
    }

    @Test
    void aForgedRoleParameterIsRejected() throws Exception {
        for (Role role : new Role[]{Role.MANAGER, Role.TECHNICIAN}) {
            String username = "forged." + role.name().toLowerCase();
            mvc.perform(registration("12345678").param("role", role.name())
                    .with(request -> { request.setParameter("username", username); return request; }))
                    .andExpect(redirectedUrl("/register")).andExpect(flash().attributeExists("error"));

            assertThat(users.findByUsername(username)).isEmpty();
        }
    }

    @Test
    void passwordShorterThanEightCharactersIsRejectedOnTheServer() throws Exception {
        mvc.perform(registration("1234567").param("role", "EMPLOYEE"))
                .andExpect(redirectedUrl("/register"))
                .andExpect(flash().attributeExists("error"));

        assertThat(users.findByUsername("new.user")).isEmpty();
    }

    @Test
    void registrationFormDoesNotOfferRoles() throws Exception {
        mvc.perform(get("/register")).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("name=\"role\""))));
    }
}
