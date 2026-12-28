package com.ithelpdesk.service;

import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.ServiceRequestRepository;
import com.ithelpdesk.repository.UserRepository;
import com.ithelpdesk.support.MutableClock;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Core business rules of the request workflow, checked against the real services and database
 * with a controlled clock.
 */
@SpringBootTest(properties = "spring.sql.init.mode=never")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class WorkflowRulesTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 3, 2, 9, 0);

    @TestConfiguration
    static class ClockConfig {
        @Bean @Primary MutableClock testClock() { return new MutableClock(); }
    }

    @Autowired MutableClock clock;
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired ServiceRequestRepository requests;
    @Autowired ServiceRequestService service;
    @Autowired CommentService commentService;
    @Autowired EntityManager em;

    private User owner, otherEmployee, technician, otherTechnician, manager;

    @BeforeEach
    void setUp() {
        clock.set(START);
        owner = users.save(new User("rule.owner", "test-pass", "Olcay Owner", Role.EMPLOYEE));
        otherEmployee = users.save(new User("rule.other", "test-pass", "Deniz Other", Role.EMPLOYEE));
        technician = users.save(new User("rule.tech", "test-pass", "Teo Tech", Role.TECHNICIAN));
        otherTechnician = users.save(new User("rule.tech2", "test-pass", "Tuna Tech", Role.TECHNICIAN));
        manager = users.save(new User("rule.manager", "test-pass", "Mira Manager", Role.MANAGER));
    }

    /** HIGH priority: 8 hours to resolve. */
    private Long assignedRequest() {
        Long id = service.createRequest("Secret printer problem", RequestCategory.HARDWARE, Priority.HIGH, owner).getId();
        service.assignTechnician(id, technician.getId(), Role.MANAGER, manager);
        return id;
    }

    private ServiceRequest change(Long id, RequestStatus target, User actor) {
        return service.changeStatus(id, target, actor.getRole(), actor);
    }

    private ServiceRequest reload(Long id) {
        em.flush();
        em.clear();
        return requests.findById(id).orElseThrow();
    }

    private Long inProgressRequest() {
        Long id = assignedRequest();
        change(id, RequestStatus.IN_PROGRESS, technician);
        return id;
    }

    private Long resolvedRequest() {
        Long id = inProgressRequest();
        service.addResolutionNotes(id, "Replaced the cable");
        change(id, RequestStatus.RESOLVED, technician);
        return id;
    }

    // --- Controlled clock ---

    @Test
    void deadlineIsCalculatedFromTheApplicationClock() {
        ServiceRequest request = reload(assignedRequest());

        assertThat(request.getCreatedAt()).isEqualTo(START);
        assertThat(request.getSlaDeadline()).isEqualTo(START.plusHours(8));
    }

    @Test
    void resolvingExactlyAtTheDeadlineMeetsTheSla() {
        Long id = inProgressRequest();
        service.addResolutionNotes(id, "Replaced the cable");
        clock.advance(Duration.ofHours(8));
        change(id, RequestStatus.RESOLVED, technician);

        ServiceRequest request = reload(id);
        assertThat(request.getResolvedAt()).isEqualTo(START.plusHours(8));
        assertThat(request.getSlaStatus()).isEqualTo(SlaStatus.MET);
    }

    @Test
    void resolvingOneSecondAfterTheDeadlineBreachesTheSla() {
        Long id = inProgressRequest();
        service.addResolutionNotes(id, "Replaced the cable");
        clock.advance(Duration.ofHours(8).plusSeconds(1));
        change(id, RequestStatus.RESOLVED, technician);

        assertThat(reload(id).getSlaStatus()).isEqualTo(SlaStatus.BREACHED);
    }

    @Test
    void refreshMarksTheRequestAtRiskExactlyAt75PercentOfTheSla() {
        Long id = assignedRequest();
        clock.advance(Duration.ofHours(6).minusMinutes(1));
        service.refreshSlaStatuses();
        assertThat(reload(id).getSlaStatus()).isEqualTo(SlaStatus.ON_TRACK);

        clock.advance(Duration.ofMinutes(1));
        service.refreshSlaStatuses();
        assertThat(reload(id).getSlaStatus()).isEqualTo(SlaStatus.AT_RISK);
    }
}
