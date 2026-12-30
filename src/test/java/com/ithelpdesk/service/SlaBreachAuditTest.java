package com.ithelpdesk.service;

import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.AuditLogRepository;
import com.ithelpdesk.repository.NotificationRepository;
import com.ithelpdesk.repository.ServiceRequestRepository;
import com.ithelpdesk.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * KAN-46: a missed SLA deadline is written to the audit log once.
 * The same request with the same deadline is the same breach; a new deadline can be missed again.
 * The scheduler does not run in the test profile, so each test calls the refresh itself.
 */
@SpringBootTest(properties = "spring.sql.init.mode=never")
@ActiveProfiles("test")
@Transactional
class SlaBreachAuditTest {
    @Autowired UserRepository users;
    @Autowired ServiceRequestRepository requests;
    @Autowired AuditLogRepository auditLogs;
    @Autowired NotificationRepository notifications;
    @Autowired ServiceRequestService service;

    private User employee, technician, manager;

    @BeforeEach
    void setUp() {
        employee = users.save(new User("breach.employee", "test-pass", "Breach Employee", Role.EMPLOYEE));
        technician = users.save(new User("breach.tech", "test-pass", "Breach Tech", Role.TECHNICIAN));
        manager = users.save(new User("breach.manager", "test-pass", "Breach Manager", Role.MANAGER));
    }

    /** A LOW request (72 h) in progress, opened the given number of hours ago. */
    private ServiceRequest request(int hoursAgo, SlaStatus status) {
        Long id = service.createRequest("Slow laptop", RequestCategory.HARDWARE, Priority.LOW, employee).getId();
        service.assignTechnician(id, technician.getId(), Role.MANAGER, manager);
        service.changeStatus(id, RequestStatus.IN_PROGRESS, Role.TECHNICIAN, technician);
        ServiceRequest request = requests.findById(id).orElseThrow();
        request.setCreatedAt(LocalDateTime.now().minusHours(hoursAgo).truncatedTo(ChronoUnit.SECONDS));
        request.setSlaDeadline(request.getCreatedAt().plus(Priority.LOW.getSlaDuration()));
        request.setSlaStatus(status);
        return requests.saveAndFlush(request);
    }

    /** The deadline has passed, but the refresh has not run yet. */
    private ServiceRequest overdueRequest() {
        return request(80, SlaStatus.AT_RISK);
    }

    private void resolve(ServiceRequest request) {
        service.addResolutionNotes(request.getId(), "Replaced the disk", technician);
        service.changeStatus(request.getId(), RequestStatus.RESOLVED, Role.TECHNICIAN, technician);
    }

    private void reopen(ServiceRequest request) {
        service.changeStatus(request.getId(), RequestStatus.REOPENED, Role.EMPLOYEE, employee);
    }

    /** Moves the SLA time of the request into the past, as if the given number of hours had gone by. */
    private void letTimePass(ServiceRequest request, int hours) {
        request.setSlaStartedAt(request.getSlaStartedAt().minusHours(hours));
        request.setSlaDeadline(request.getSlaDeadline().minusHours(hours));
        if (request.getResolvedAt() != null) {
            request.setResolvedAt(request.getResolvedAt().minusHours(hours));
        }
        requests.saveAndFlush(request);
    }

    /** All entries of the request in the order in which they were written. */
    private List<AuditLog> entries(ServiceRequest request) {
        return auditLogs.findByEntityTypeAndEntityIdOrderByPerformedAtDesc("ServiceRequest", request.getId()).stream()
                .sorted(Comparator.comparing(AuditLog::getId)).toList();
    }

    private List<AuditLog> breaches(ServiceRequest request) {
        return entries(request).stream().filter(log -> log.getAction() == AuditAction.SLA_BREACHED).toList();
    }

    private static String minutes(LocalDateTime deadline) {
        return deadline.truncatedTo(ChronoUnit.MINUTES).toString();
    }

    private void assertOneBreach(ServiceRequest request, LocalDateTime deadline) {
        assertThat(breaches(request)).singleElement().satisfies(log -> {
            assertThat(log.getNewValue()).isEqualTo("BREACHED");
            assertThat(log.getDetails()).contains(minutes(deadline));
            assertThat(log.getPerformedBy()).isNull();
        });
    }

    // 1
    @Test
    void firstRefreshAfterTheDeadlineWritesOneEntry() {
        ServiceRequest request = overdueRequest();

        service.refreshSlaStatuses();

        assertOneBreach(request, request.getSlaDeadline());
        assertThat(breaches(request).get(0).getOldValue()).isEqualTo("AT_RISK");
    }

    // 2
    @Test
    void secondRefreshWritesNoSecondEntry() {
        ServiceRequest request = overdueRequest();

        service.refreshSlaStatuses();
        service.refreshSlaStatuses();

        assertOneBreach(request, request.getSlaDeadline());
    }

    // 3
    @Test
    void lateResolutionBeforeTheRefreshWritesOneEntryWithoutAnActor() {
        ServiceRequest request = overdueRequest();

        resolve(request);

        assertOneBreach(request, request.getSlaDeadline());
        assertThat(entries(request))
                .filteredOn(log -> log.getAction() == AuditAction.STATUS_CHANGED && "RESOLVED".equals(log.getNewValue()))
                .singleElement()
                .satisfies(log -> assertThat(log.getPerformedBy().getId()).isEqualTo(technician.getId()));
    }

    // 4
    @Test
    void lateResolutionAfterTheRefreshWritesNoSecondEntry() {
        ServiceRequest request = overdueRequest();

        service.refreshSlaStatuses();
        resolve(request);

        assertOneBreach(request, request.getSlaDeadline());
    }

    // 5
    @Test
    void reopeningWithTheSameDeadlineWritesNoSecondEntry() {
        ServiceRequest request = overdueRequest();

        service.refreshSlaStatuses();
        resolve(request);
        reopen(request);
        service.refreshSlaStatuses();

        assertThat(request.getSlaStatus()).isEqualTo(SlaStatus.BREACHED);
        assertOneBreach(request, request.getSlaDeadline());
    }

    // 6
    @Test
    void reopeningAfterTheDeadlineOfARequestResolvedInTimeWritesTheFirstEntry() {
        ServiceRequest request = request(10, SlaStatus.ON_TRACK);
        resolve(request);
        assertThat(request.getSlaStatus()).isEqualTo(SlaStatus.MET);
        letTimePass(request, 70);

        reopen(request);
        service.refreshSlaStatuses();

        assertOneBreach(request, request.getSlaDeadline());
    }

    // 7
    @Test
    void missingTheDeadlineAgainAfterARestartWritesASecondEntry() {
        ServiceRequest request = overdueRequest();
        LocalDateTime firstDeadline = request.getSlaDeadline();
        service.refreshSlaStatuses();

        service.changePriority(request.getId(), Priority.HIGH, DeadlineChoice.RESTART, manager);
        letTimePass(request, 9); // HIGH: 8 h
        service.refreshSlaStatuses();

        List<AuditLog> breaches = breaches(request);
        assertThat(breaches).hasSize(2);
        assertThat(breaches.get(0).getDetails()).contains(minutes(firstDeadline));
        assertThat(breaches.get(1).getDetails()).contains(minutes(request.getSlaDeadline()));
    }

    // 8
    @Test
    void restartBeforeTheRefreshWritesTheBreachAndThenThePriorityChange() {
        ServiceRequest request = overdueRequest();
        LocalDateTime missedDeadline = request.getSlaDeadline();

        service.changePriority(request.getId(), Priority.HIGH, DeadlineChoice.RESTART, manager);
        service.refreshSlaStatuses();

        assertOneBreach(request, missedDeadline);
        assertThat(entries(request)).extracting(AuditLog::getAction)
                .endsWith(AuditAction.SLA_BREACHED, AuditAction.PRIORITY_CHANGED);
    }

    // 9
    @Test
    void keepingTheDeadlineLeavesTheEntryToTheNextRefresh() {
        ServiceRequest request = overdueRequest();

        service.changePriority(request.getId(), Priority.HIGH, DeadlineChoice.KEEP, manager);
        assertThat(breaches(request)).isEmpty();
        service.refreshSlaStatuses();

        assertOneBreach(request, request.getSlaDeadline());
    }

    // 10
    @Test
    void noEntryWithoutABreach() {
        ServiceRequest atRisk = request(60, SlaStatus.ON_TRACK);
        ServiceRequest resolvedInTime = request(10, SlaStatus.ON_TRACK);
        ServiceRequest restarted = request(60, SlaStatus.ON_TRACK);

        resolve(resolvedInTime);
        service.changePriority(restarted.getId(), Priority.HIGH, DeadlineChoice.RESTART, manager);
        service.refreshSlaStatuses();

        assertThat(atRisk.getSlaStatus()).isEqualTo(SlaStatus.AT_RISK);
        assertThat(resolvedInTime.getSlaStatus()).isEqualTo(SlaStatus.MET);
        assertThat(restarted.getSlaStatus()).isEqualTo(SlaStatus.ON_TRACK);
        for (ServiceRequest request : List.of(atRisk, resolvedInTime, restarted)) {
            assertThat(breaches(request)).isEmpty();
        }
    }

    // 11
    @Test
    void breachNotificationsStayAsTheyWere() {
        ServiceRequest refreshed = overdueRequest();
        service.refreshSlaStatuses();
        service.refreshSlaStatuses();
        ServiceRequest resolvedLate = overdueRequest();
        resolve(resolvedLate);

        assertThat(notifications.findByRecipientAndTypeOrderByCreatedAtDesc(technician, NotificationType.SLA_BREACHED))
                .extracting(notification -> notification.getRelatedRequest().getId())
                .containsExactly(refreshed.getId());
    }
}
