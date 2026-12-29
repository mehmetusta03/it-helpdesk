package com.ithelpdesk.controller;

import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.UserRepository;
import com.ithelpdesk.service.ServiceRequestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** KAN-37: nobody gives themselves a staff role; a manager gives it. */
@SpringBootTest(properties = "spring.sql.init.mode=never")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AccountRolesIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired ServiceRequestService requests;

    private User employee, technician, manager;

    @BeforeEach
    void setUp() {
        employee = users.save(new User("roles.employee", "test-pass", "Plain Employee", Role.EMPLOYEE));
        technician = users.save(new User("roles.tech", "test-pass", "Busy Tech", Role.TECHNICIAN));
        manager = users.save(new User("roles.manager", "test-pass", "Team Lead", Role.MANAGER));
    }

    /** An own address keeps the test independent of the shared rate limit. */
    private static MockHttpServletRequest ownAddress(MockHttpServletRequest request) {
        request.setRemoteAddr("10.37.0.1");
        return request;
    }

    private RequestPostProcessor as(User actor) {
        RequestPostProcessor login = user(actor.getUsername()).roles(actor.getRole().name());
        return request -> login.postProcessRequest(ownAddress(request));
    }

    private void register(String username, String password, String role, String expectedUrl) throws Exception {
        mvc.perform(post("/register").with(AccountRolesIntegrationTest::ownAddress).with(csrf())
                        .param("username", username).param("password", password)
                        .param("fullName", "New Person").param("role", role))
                .andExpect(redirectedUrl(expectedUrl));
    }

    private void changeRole(User actor, User target, Role role, String expectedFlash) throws Exception {
        mvc.perform(post("/manager/users/{id}/role", target.getId()).with(as(actor)).with(csrf())
                        .param("role", role.name()))
                .andExpect(redirectedUrl("/manager/users")).andExpect(flash().attributeExists(expectedFlash));
    }

    private Role storedRole(User user) {
        return users.findById(user.getId()).orElseThrow().getRole();
    }

    // --- Registration ---

    @Test
    void everyNewAccountIsAnEmployeeWhateverTheRequestSays() throws Exception {
        for (Role role : Role.values()) {
            String username = "new." + role.name().toLowerCase();
            register(username, "12345678", role.name(), "/login");
            assertThat(users.findByUsername(username).orElseThrow().getRole()).as(role.name()).isEqualTo(Role.EMPLOYEE);
        }
    }

    @Test
    void registrationPageHasNoRoleField() throws Exception {
        String html = mvc.perform(get("/register").with(AccountRolesIntegrationTest::ownAddress))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(html).doesNotContain("name=\"role\"");
    }

    @Test
    void serverRejectsSevenCharacterPasswordAndAcceptsEight() throws Exception {
        register("short.password", "1234567", "EMPLOYEE", "/register");
        assertThat(users.findByUsername("short.password")).isEmpty();
        register("long.password", "12345678", "EMPLOYEE", "/login");
        assertThat(users.findByUsername("long.password")).isPresent();
    }

    // --- Role management ---

    @Test
    void managerSeesAllAccountsAndPromotesAnEmployee() throws Exception {
        String html = mvc.perform(get("/manager/users").with(as(manager)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(html).contains("Plain Employee").contains("Busy Tech");
        changeRole(manager, employee, Role.TECHNICIAN, "success");
        assertThat(storedRole(employee)).isEqualTo(Role.TECHNICIAN);
    }

    @Test
    void onlyManagersMayManageRoles() throws Exception {
        for (User actor : new User[]{employee, technician}) {
            mvc.perform(get("/manager/users").with(as(actor))).andExpect(status().isForbidden());
            mvc.perform(post("/manager/users/{id}/role", actor.getId()).with(as(actor)).with(csrf())
                    .param("role", "MANAGER")).andExpect(status().isForbidden());
        }
        assertThat(storedRole(employee)).isEqualTo(Role.EMPLOYEE);
    }

    @Test
    void managerCannotChangeTheirOwnRole() throws Exception {
        changeRole(manager, manager, Role.EMPLOYEE, "error");
        assertThat(storedRole(manager)).isEqualTo(Role.MANAGER);
    }

    @Test
    void technicianWithUnfinishedRequestsKeepsTheRole() throws Exception {
        Long id = requests.createRequest("Broken screen", RequestCategory.HARDWARE, Priority.LOW, employee).getId();
        requests.assignTechnician(id, technician.getId(), Role.MANAGER, manager);
        changeRole(manager, technician, Role.EMPLOYEE, "error");
        assertThat(storedRole(technician)).isEqualTo(Role.TECHNICIAN);
    }
}
