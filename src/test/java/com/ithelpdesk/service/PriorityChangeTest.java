package com.ithelpdesk.service;

import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.AuditLogRepository;
import com.ithelpdesk.repository.ServiceRequestRepository;
import com.ithelpdesk.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * KAN-46: a manager changes the priority of a request and chooses what happens to the deadline.
 * KEEP leaves it as it is, RESTART starts the SLA time again with the new priority.
 * Durations: LOW 72 h, MEDIUM 24 h, HIGH 8 h, CRITICAL 4 h.
 */
@SpringBootTest(properties = "spring.sql.init.mode=never")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PriorityChangeTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired ServiceRequestRepository requests;
    @Autowired AuditLogRepository auditLogs;
    @Autowired ServiceRequestService service;
    @Autowired SlaService sla;

    private User employee, technician, manager;

    @BeforeEach
    void setUp() {
        employee = users.save(new User("priority.employee", "test-pass", "Priority Employee", Role.EMPLOYEE));
        technician = users.save(new User("priority.tech", "test-pass", "Priority Tech", Role.TECHNICIAN));
        manager = users.save(new User("priority.manager", "test-pass", "Priority Manager", Role.MANAGER));
    }

    private RequestPostProcessor as(User actor) {
        RequestPostProcessor login = user(actor.getUsername()).roles(actor.getRole().name());
        return (MockHttpServletRequest request) -> {
            request.setRemoteAddr("10.46.1.1"); // independent of the shared rate limit
            return login.postProcessRequest(request);
        };
    }

    /** A request opened the given number of hours ago, with the deadline of its priority. */
    private ServiceRequest request(Priority priority, int hoursAgo, SlaStatus status) {
        Long id = service.createRequest("Slow laptop", RequestCategory.HARDWARE, priority, employee).getId();
        ServiceRequest request = requests.findById(id).orElseThrow();
        request.setCreatedAt(LocalDateTime.now().minusHours(hoursAgo).truncatedTo(ChronoUnit.SECONDS));
        request.setSlaDeadline(request.getCreatedAt().plus(priority.getSlaDuration()));
        request.setSlaStatus(status);
        return requests.saveAndFlush(request);
    }

    private ResultActions change(User actor, ServiceRequest request, Priority priority, String deadline) throws Exception {
        return mvc.perform(post("/requests/{id}/priority", request.getId()).with(as(actor)).with(csrf())
                        .param("priority", priority.name()).param("deadline", deadline))
                .andExpect(redirectedUrl("/requests/" + request.getId()));
    }

    private List<AuditLog> priorityChanges(ServiceRequest request) {
        return auditLogs.findByEntityTypeAndEntityIdOrderByPerformedAtDesc("ServiceRequest", request.getId()).stream()
                .filter(log -> log.getAction().name().equals("PRIORITY_CHANGED")).toList();
    }

    // 1
    @Test
    void keepLeavesTheDeadlineAndTheStatusFollowsIt() throws Exception {
        ServiceRequest request = request(Priority.LOW, 55, SlaStatus.AT_RISK);
        LocalDateTime deadline = request.getSlaDeadline();

        change(manager, request, Priority.MEDIUM, "KEEP").andExpect(flash().attributeExists("success"));

        assertThat(request.getPriority()).isEqualTo(Priority.MEDIUM);
        assertThat(request.getSlaDeadline()).isEqualTo(deadline);
        assertThat(sla.evaluateSlaStatus(request, LocalDateTime.now())).isEqualTo(SlaStatus.AT_RISK);
        assertThat(sla.evaluateSlaStatus(request, deadline)).isEqualTo(SlaStatus.BREACHED);
    }

    // 2
    @Test
    void restartStartsTheTimeAgainWithTheNewPriority() throws Exception {
        ServiceRequest request = request(Priority.LOW, 55, SlaStatus.AT_RISK);

        change(manager, request, Priority.MEDIUM, "RESTART").andExpect(flash().attributeExists("success"));

        LocalDateTime now = LocalDateTime.now();
        assertThat(request.getSlaDeadline()).isCloseTo(now.plusHours(24), within(1, ChronoUnit.MINUTES));
        assertThat(request.getSlaStatus()).isEqualTo(SlaStatus.ON_TRACK);
        // 75% is counted from the restart: 18 of 24 hours
        assertThat(sla.evaluateSlaStatus(request, now.plusHours(17))).isEqualTo(SlaStatus.ON_TRACK);
        assertThat(sla.evaluateSlaStatus(request, now.plusHours(19))).isEqualTo(SlaStatus.AT_RISK);
    }

    // 3
    @Test
    void managerMayLowerThePriority() throws Exception {
        ServiceRequest request = request(Priority.CRITICAL, 1, SlaStatus.ON_TRACK);

        change(manager, request, Priority.LOW, "RESTART");

        assertThat(request.getPriority()).isEqualTo(Priority.LOW);
        assertThat(request.getSlaDeadline())
                .isCloseTo(LocalDateTime.now().plusHours(72), within(1, ChronoUnit.MINUTES));
    }

    // 4
    @Test
    void restartOfABreachedRequestLeavesTheBreachInTheAuditLog() throws Exception {
        ServiceRequest request = request(Priority.LOW, 80, SlaStatus.BREACHED);
        String oldDeadline = request.getSlaDeadline().truncatedTo(ChronoUnit.MINUTES).toString();

        change(manager, request, Priority.HIGH, "RESTART");

        assertThat(request.getSlaStatus()).isEqualTo(SlaStatus.ON_TRACK);
        assertThat(priorityChanges(request)).singleElement().satisfies(log ->
                assertThat(log.getDetails()).contains("SLA restarted", "BREACHED", oldDeadline));
    }

    // 5
    @Test
    void auditLogShowsWhoChangedWhatAndThatTheDeadlineWasKept() throws Exception {
        ServiceRequest request = request(Priority.LOW, 55, SlaStatus.AT_RISK);

        change(manager, request, Priority.HIGH, "KEEP");

        assertThat(priorityChanges(request)).singleElement().satisfies(log -> {
            assertThat(log.getOldValue()).isEqualTo("LOW");
            assertThat(log.getNewValue()).isEqualTo("HIGH");
            assertThat(log.getPerformedBy().getId()).isEqualTo(manager.getId());
            assertThat(log.getDetails()).contains("deadline kept");
        });
    }

    // 6
    @Test
    void onlyManagersMayChangeThePriority() throws Exception {
        ServiceRequest request = request(Priority.LOW, 1, SlaStatus.ON_TRACK);
        service.assignTechnician(request.getId(), technician.getId(), Role.MANAGER, manager);

        for (User actor : new User[]{employee, technician}) {
            change(actor, request, Priority.CRITICAL, "RESTART").andExpect(flash().attributeExists("error"));
        }

        assertThat(request.getPriority()).isEqualTo(Priority.LOW);
        assertThat(priorityChanges(request)).isEmpty();
    }

    // 7
    @Test
    void finishedRequestsKeepTheirPriority() throws Exception {
        for (RequestStatus finished : new RequestStatus[]{RequestStatus.RESOLVED, RequestStatus.CLOSED}) {
            ServiceRequest request = request(Priority.LOW, 1, SlaStatus.MET);
            request.setStatus(finished);
            requests.saveAndFlush(request);

            change(manager, request, Priority.HIGH, "RESTART").andExpect(flash().attributeExists("error"));

            assertThat(request.getPriority()).as(finished.name()).isEqualTo(Priority.LOW);
        }
    }

    // 8
    @Test
    void samePriorityChangesNothing() throws Exception {
        ServiceRequest request = request(Priority.LOW, 55, SlaStatus.AT_RISK);
        LocalDateTime deadline = request.getSlaDeadline();

        change(manager, request, Priority.LOW, "RESTART").andExpect(flash().attributeExists("error"));

        assertThat(request.getSlaDeadline()).isEqualTo(deadline);
        assertThat(priorityChanges(request)).isEmpty();
    }

    // 9
    @Test
    void automaticEscalationKeepsTheDeadlineAndTheStatusFollowsIt() throws Exception {
        ServiceRequest request = request(Priority.LOW, 55, SlaStatus.AT_RISK);
        LocalDateTime deadline = request.getSlaDeadline();

        mvc.perform(post("/manager/reports/escalation/run").with(as(manager)).with(csrf()))
                .andExpect(redirectedUrl("/manager/reports"));

        assertThat(request.getPriority()).isEqualTo(Priority.MEDIUM);
        assertThat(request.getSlaDeadline()).isEqualTo(deadline);
        assertThat(sla.evaluateSlaStatus(request, LocalDateTime.now())).isEqualTo(SlaStatus.AT_RISK);
    }

    // 10
    @Test
    void onlyTheManagerSeesTheForm() throws Exception {
        ServiceRequest request = request(Priority.LOW, 1, SlaStatus.ON_TRACK);
        assertThat(page(request, manager)).contains("id=\"priority\"", "value=\"KEEP\"", "value=\"RESTART\"");
        assertThat(page(request, technician)).doesNotContain("id=\"priority\"");
        assertThat(page(request, employee)).doesNotContain("id=\"priority\"");
    }

    private String page(ServiceRequest request, User viewer) throws Exception {
        return mvc.perform(get("/requests/{id}", request.getId()).with(as(viewer))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }
}
