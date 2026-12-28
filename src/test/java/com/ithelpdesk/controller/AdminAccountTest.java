package com.ithelpdesk.controller;

import com.ithelpdesk.ItHelpdeskApplication;
import com.ithelpdesk.model.Role;
import com.ithelpdesk.model.User;
import com.ithelpdesk.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Without demo users, the first manager comes from configuration and hands out the other roles. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:adminaccount",
        "helpdesk.admin.username=first.manager",
        "helpdesk.admin.password=first-password"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AdminAccountTest {

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired ObjectProvider<ApplicationRunner> startupTasks;

    private User employee;
    private User manager;

    @BeforeEach
    void setUp() {
        employee = users.save(new User("some.employee", passwordEncoder.encode("employee-pass"), "Some Employee", Role.EMPLOYEE));
        manager = users.save(new User("other.manager", passwordEncoder.encode("manager-pass"), "Other Manager", Role.MANAGER));
    }

    private RequestPostProcessor as(User actor) {
        return user(actor.getUsername()).roles(actor.getRole().name());
    }

    private ResultActions changeRole(User actor, User target, Role role) throws Exception {
        return mvc.perform(post("/manager/users/{id}/role", target.getId()).with(as(actor)).with(csrf())
                .param("role", role.name()));
    }

    private void restart() throws Exception {
        for (ApplicationRunner task : startupTasks) {
            task.run(new DefaultApplicationArguments());
        }
    }

    // --- First manager ---

    @Test
    void configuredManagerCanSignInAfterTheFirstStart() throws Exception {
        assertThat(users.findByUsername("first.manager")).get()
                .satisfies(user -> assertThat(user.getRole()).isEqualTo(Role.MANAGER));
        mvc.perform(formLogin().user("first.manager").password("first-password"))
                .andExpect(redirectedUrl("/dashboard"));
    }

    @Test
    void restartKeepsAChangedPasswordAndAddsNoSecondManager() throws Exception {
        assertThat(users.findByUsername("first.manager")).isPresent();
        User first = users.findByUsername("first.manager").orElseThrow();
        first.setPassword(passwordEncoder.encode("changed-password"));
        long before = users.count();

        restart();

        assertThat(users.count()).isEqualTo(before);
        mvc.perform(formLogin().user("first.manager").password("changed-password"))
                .andExpect(redirectedUrl("/dashboard"));
    }

    @Test
    void restartDoesNotPromoteAnEmployeeWhoTookTheConfiguredName() throws Exception {
        users.findByRole(Role.MANAGER).forEach(existing -> existing.setRole(Role.EMPLOYEE));
        User squatter = users.findByUsername("first.manager")
                .orElseGet(() -> users.save(new User("first.manager", "x", "Squatter", Role.EMPLOYEE)));

        restart();

        assertThat(users.findById(squatter.getId()).orElseThrow().getRole()).isEqualTo(Role.EMPLOYEE);
    }

    @Test
    void applicationRefusesToStartWithAShortManagerPassword() {
        assertThatThrownBy(() -> new SpringApplicationBuilder(ItHelpdeskApplication.class)
                .web(WebApplicationType.SERVLET)
                .run("--spring.profiles.active=test", "--server.port=0", "--management.server.port=0",
                        "--spring.datasource.url=jdbc:h2:mem:shortpassword",
                        "--helpdesk.admin.username=boss", "--helpdesk.admin.password=1234567")
                .close())
                .hasStackTraceContaining("en az 8 karakter");
    }

    // --- Role management ---

    @Test
    void managerSeesTheUserListAndCanMakeAnEmployeeATechnician() throws Exception {
        mvc.perform(get("/manager/users").with(as(manager))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Some Employee")));

        changeRole(manager, employee, Role.TECHNICIAN)
                .andExpect(redirectedUrl("/manager/users")).andExpect(flash().attributeExists("success"));
        assertThat(users.findById(employee.getId()).orElseThrow().getRole()).isEqualTo(Role.TECHNICIAN);
    }

    @Test
    void managerCannotChangeTheirOwnRole() throws Exception {
        changeRole(manager, manager, Role.EMPLOYEE).andExpect(flash().attributeExists("error"));

        assertThat(users.findById(manager.getId()).orElseThrow().getRole()).isEqualTo(Role.MANAGER);
    }

    @Test
    void onlyManagersCanOpenTheUserListOrChangeRoles() throws Exception {
        mvc.perform(get("/manager/users").with(as(employee))).andExpect(status().isForbidden());
        changeRole(employee, employee, Role.MANAGER).andExpect(status().isForbidden());

        assertThat(users.findById(employee.getId()).orElseThrow().getRole()).isEqualTo(Role.EMPLOYEE);
    }

    @Test
    void aRoleChangeEndsTheUsersOpenSessions() throws Exception {
        MockHttpSession session = (MockHttpSession) mvc.perform(
                formLogin().user("other.manager").password("manager-pass")).andReturn().getRequest().getSession();
        mvc.perform(get("/manager/reports").session(session)).andExpect(status().isOk());
        User admin = users.save(new User("third.manager", "x", "Third Manager", Role.MANAGER));

        changeRole(admin, manager, Role.EMPLOYEE);

        mvc.perform(get("/manager/reports").session(session)).andExpect(redirectedUrl("/login?expired"));
    }
}
