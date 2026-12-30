package com.ithelpdesk.service;

import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.AuditLogRepository;
import com.ithelpdesk.repository.UserRepository;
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

import java.util.Comparator;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * KAN-46: a manager's role change on /manager/users writes one ROLE_CHANGED audit entry.
 * Rejected changes and choosing the same role again write none.
 * ROLE_CHANGED is compared as text so the test compiles before the enum constant exists.
 */
@SpringBootTest(properties = "spring.sql.init.mode=never")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RoleChangeAuditTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired AuditLogRepository auditLogs;
    @Autowired ServiceRequestService requests;

    private User employee, technician, manager;

    @BeforeEach
    void setUp() {
        employee = users.save(new User("audit.employee", "test-pass", "Audit Employee", Role.EMPLOYEE));
        technician = users.save(new User("audit.tech", "test-pass", "Audit Tech", Role.TECHNICIAN));
        manager = users.save(new User("audit.manager", "test-pass", "Audit Manager", Role.MANAGER));
    }

    /** An own address keeps the test independent of the shared rate limit. */
    private static MockHttpServletRequest ownAddress(MockHttpServletRequest request) {
        request.setRemoteAddr("10.46.0.1");
        return request;
    }

    private RequestPostProcessor as(User actor) {
        RequestPostProcessor login = user(actor.getUsername()).roles(actor.getRole().name());
        return request -> login.postProcessRequest(ownAddress(request));
    }

    private void changeRole(User actor, User target, Role role, String expectedFlash) throws Exception {
        mvc.perform(post("/manager/users/{id}/role", target.getId()).with(as(actor)).with(csrf())
                        .param("role", role.name()))
                .andExpect(redirectedUrl("/manager/users")).andExpect(flash().attributeExists(expectedFlash));
    }

    /** Audit entries about this user account, oldest first. */
    private List<AuditLog> logsFor(User target) {
        return auditLogs.findByEntityTypeAndEntityIdOrderByPerformedAtDesc("User", target.getId()).stream()
                .sorted(Comparator.comparing(AuditLog::getId))
                .toList();
    }

    private long roleChangeEntries() {
        return auditLogs.findAll().stream().filter(log -> log.getAction().name().equals("ROLE_CHANGED")).count();
    }

    private static void assertRoleChange(AuditLog log, User target, Role from, Role to, User by) {
        assertThat(log.getAction().name()).isEqualTo("ROLE_CHANGED");
        assertThat(log.getEntityType()).isEqualTo("User");
        assertThat(log.getEntityId()).isEqualTo(target.getId());
        assertThat(log.getOldValue()).isEqualTo(from.name());
        assertThat(log.getNewValue()).isEqualTo(to.name());
        assertThat(log.getPerformedBy().getId()).isEqualTo(by.getId());
    }

    // 1
    @Test
    void successfulRoleChangeWritesOneEntry() throws Exception {
        changeRole(manager, employee, Role.TECHNICIAN, "success");

        List<AuditLog> logs = logsFor(employee);
        assertThat(logs).hasSize(1);
        assertRoleChange(logs.get(0), employee, Role.EMPLOYEE, Role.TECHNICIAN, manager);
    }

    // 2
    @Test
    void managerChangingTheirOwnRoleWritesNothing() throws Exception {
        changeRole(manager, manager, Role.EMPLOYEE, "error");

        assertThat(logsFor(manager)).isEmpty();
        assertThat(roleChangeEntries()).isZero();
    }

    // 3
    @Test
    void technicianWithUnfinishedRequestsWritesNothing() throws Exception {
        Long id = requests.createRequest("Broken screen", RequestCategory.HARDWARE, Priority.LOW, employee).getId();
        requests.assignTechnician(id, technician.getId(), Role.MANAGER, manager);

        changeRole(manager, technician, Role.EMPLOYEE, "error");

        assertThat(logsFor(technician)).isEmpty();
        assertThat(roleChangeEntries()).isZero();
    }

    // 4
    @Test
    void choosingTheSameRoleAgainWritesNothing() throws Exception {
        changeRole(manager, employee, Role.EMPLOYEE, "success");

        assertThat(logsFor(employee)).isEmpty();
        assertThat(roleChangeEntries()).isZero();
    }

    // 5
    @Test
    void nonManagersAreForbiddenAndWriteNothing() throws Exception {
        mvc.perform(post("/manager/users/{id}/role", technician.getId()).with(as(employee)).with(csrf())
                .param("role", "MANAGER")).andExpect(status().isForbidden());
        mvc.perform(post("/manager/users/{id}/role", employee.getId()).with(as(technician)).with(csrf())
                .param("role", "MANAGER")).andExpect(status().isForbidden());

        assertThat(logsFor(employee)).isEmpty();
        assertThat(logsFor(technician)).isEmpty();
        assertThat(roleChangeEntries()).isZero();
    }

    // 6
    @Test
    void twoChangesInARowWriteTwoEntriesWithTheRoleAtThatTime() throws Exception {
        changeRole(manager, employee, Role.TECHNICIAN, "success");
        changeRole(manager, employee, Role.MANAGER, "success");

        List<AuditLog> logs = logsFor(employee);
        assertThat(logs).hasSize(2);
        assertRoleChange(logs.get(0), employee, Role.EMPLOYEE, Role.TECHNICIAN, manager);
        assertRoleChange(logs.get(1), employee, Role.TECHNICIAN, Role.MANAGER, manager);
    }
}
