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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * KAN-46: the manager who runs the escalation chooses what happens to the deadlines.
 * KEEP leaves them as they are, RESTART starts the SLA time again with the new priority.
 * Durations: LOW 72 h, MEDIUM 24 h.
 */
@SpringBootTest(properties = "spring.sql.init.mode=never")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class EscalationDeadlineTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired ServiceRequestRepository requests;
    @Autowired AuditLogRepository auditLogs;
    @Autowired ServiceRequestService service;
    @Autowired SlaService sla;

    private User employee, manager;

    @BeforeEach
    void setUp() {
        employee = users.save(new User("deadline.employee", "test-pass", "Deadline Employee", Role.EMPLOYEE));
        manager = users.save(new User("deadline.manager", "test-pass", "Deadline Manager", Role.MANAGER));
    }

    private RequestPostProcessor asManager() {
        RequestPostProcessor login = user(manager.getUsername()).roles("MANAGER");
        return (MockHttpServletRequest request) -> {
            request.setRemoteAddr("10.46.1.1"); // independent of the shared rate limit
            return login.postProcessRequest(request);
        };
    }

    /** A LOW request opened the given number of hours ago, with its original 72 hour deadline. */
    private ServiceRequest lowRequest(int hoursAgo, SlaStatus status) {
        Long id = service.createRequest("Slow laptop", RequestCategory.HARDWARE, Priority.LOW, employee).getId();
        ServiceRequest request = requests.findById(id).orElseThrow();
        LocalDateTime createdAt = LocalDateTime.now().minusHours(hoursAgo);
        request.setCreatedAt(createdAt);
        request.setSlaDeadline(createdAt.plusHours(72));
        request.setSlaStatus(status);
        return requests.saveAndFlush(request);
    }

    /** Runs the escalation as the page does; null means that no choice was sent. */
    private void runEscalation(String deadlineChoice) throws Exception {
        MockHttpServletRequestBuilder run = post("/manager/reports/escalation/run").with(asManager()).with(csrf());
        if (deadlineChoice != null) {
            run.param("deadline", deadlineChoice);
        }
        mvc.perform(run).andExpect(redirectedUrl("/manager/reports"));
    }

    private String auditDetails(ServiceRequest request) {
        return auditLogs.findByEntityTypeAndEntityIdOrderByPerformedAtDesc("ServiceRequest", request.getId()).stream()
                .filter(log -> log.getAction() == AuditAction.PRIORITY_ESCALATED)
                .map(AuditLog::getDetails).findFirst().orElseThrow();
    }

    // 1
    @Test
    void keepLeavesTheDeadlineAndTheStatusFollowsIt() throws Exception {
        ServiceRequest request = lowRequest(55, SlaStatus.AT_RISK);
        LocalDateTime deadline = request.getSlaDeadline();

        runEscalation("KEEP");

        assertThat(request.getPriority()).isEqualTo(Priority.MEDIUM);
        assertThat(request.getSlaDeadline()).isEqualTo(deadline);
        assertThat(sla.evaluateSlaStatus(request, LocalDateTime.now())).isEqualTo(SlaStatus.AT_RISK);
        assertThat(sla.evaluateSlaStatus(request, deadline)).isEqualTo(SlaStatus.BREACHED);
    }

    // 2
    @Test
    void restartStartsTheTimeAgainWithTheNewPriority() throws Exception {
        ServiceRequest request = lowRequest(55, SlaStatus.AT_RISK);

        runEscalation("RESTART");

        LocalDateTime now = LocalDateTime.now();
        assertThat(request.getPriority()).isEqualTo(Priority.MEDIUM);
        assertThat(request.getSlaDeadline()).isCloseTo(now.plusHours(24), within(1, ChronoUnit.MINUTES));
        assertThat(sla.evaluateSlaStatus(request, now)).isEqualTo(SlaStatus.ON_TRACK);
        // 75% is counted from the restart: 18 of 24 hours
        assertThat(sla.evaluateSlaStatus(request, now.plusHours(17))).isEqualTo(SlaStatus.ON_TRACK);
        assertThat(sla.evaluateSlaStatus(request, now.plusHours(19))).isEqualTo(SlaStatus.AT_RISK);
    }

    // 3
    @Test
    void restartOfABreachedRequestKeepsTheBreachInTheAuditLog() throws Exception {
        ServiceRequest request = lowRequest(80, SlaStatus.BREACHED);
        LocalDateTime oldDeadline = request.getSlaDeadline().truncatedTo(ChronoUnit.MINUTES);

        runEscalation("RESTART");

        assertThat(sla.evaluateSlaStatus(request, LocalDateTime.now())).isEqualTo(SlaStatus.ON_TRACK);
        assertThat(auditDetails(request)).contains("deadline restarted", "BREACHED", oldDeadline.toString());
    }

    // 4
    @Test
    void auditLogShowsThatTheDeadlineWasKept() throws Exception {
        ServiceRequest request = lowRequest(55, SlaStatus.AT_RISK);

        runEscalation("KEEP");

        assertThat(auditDetails(request)).contains("deadline kept");
    }

    // 5
    @Test
    void requestThatIsNotEscalatedKeepsPriorityAndDeadline() throws Exception {
        ServiceRequest request = lowRequest(10, SlaStatus.ON_TRACK);
        LocalDateTime deadline = request.getSlaDeadline();

        runEscalation("RESTART");

        assertThat(request.getPriority()).isEqualTo(Priority.LOW);
        assertThat(request.getSlaDeadline()).isEqualTo(deadline);
    }

    // 6
    @Test
    void withoutAChoiceTheDeadlineIsKept() throws Exception {
        ServiceRequest request = lowRequest(55, SlaStatus.AT_RISK);
        LocalDateTime deadline = request.getSlaDeadline();

        runEscalation(null);

        assertThat(request.getPriority()).isEqualTo(Priority.MEDIUM);
        assertThat(request.getSlaDeadline()).isEqualTo(deadline);
    }

    // 7
    @Test
    void reportPageAsksTheManager() throws Exception {
        String html = mvc.perform(get("/manager/reports").with(asManager())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(html).contains("name=\"deadline\"").contains("value=\"KEEP\"").contains("value=\"RESTART\"");
    }
}
