package com.ithelpdesk.service;

import com.ithelpdesk.model.AuditAction;
import com.ithelpdesk.model.AuditLog;
import com.ithelpdesk.model.Priority;
import com.ithelpdesk.model.RequestCategory;
import com.ithelpdesk.model.RequestStatus;
import com.ithelpdesk.model.Role;
import com.ithelpdesk.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@DataJpaTest(properties = "spring.sql.init.mode=never")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({AuditLogService.class, ServiceRequestService.class, SlaService.class, StatusTransitionService.class, NotificationService.class})
class AuditLogIntegrationTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private ServiceRequestService requestService;

    @Autowired
    private AuditLogService auditLogService;

    @Test
    void requestCreationAndStatusChangePersistAuditHistory() {
        User requester = entityManager.persist(new User("requester", "test-password", "Requester", Role.EMPLOYEE));
        User technician = entityManager.persist(new User("technician", "test-password", "Technician", Role.TECHNICIAN));
        Long requestId = requestService.createRequest("Printer is offline", RequestCategory.HARDWARE,
                Priority.MEDIUM, requester).getId();
        requestService.getById(requestId).setAssignedTechnician(technician);

        requestService.changeStatus(requestId, RequestStatus.IN_PROGRESS, technician.getRole(), technician);
        entityManager.flush();
        entityManager.clear();

        assertThat(requestService.getById(requestId).getStatus()).isEqualTo(RequestStatus.IN_PROGRESS);
        assertThat(auditLogService.getLogsForEntity("ServiceRequest", requestId))
                .allSatisfy(entry -> {
                    assertThat(entry.getId()).isNotNull();
                    assertThat(entry.getPerformedAt()).isNotNull();
                })
                .extracting(AuditLog::getAction, AuditLog::getOldValue, AuditLog::getNewValue,
                        entry -> entry.getPerformedBy().getId())
                .containsExactlyInAnyOrder(
                        tuple(AuditAction.REQUEST_CREATED, null, RequestStatus.OPEN.name(), requester.getId()),
                        tuple(AuditAction.STATUS_CHANGED, RequestStatus.OPEN.name(),
                                RequestStatus.IN_PROGRESS.name(), technician.getId()));
    }

    /** DEF-06: the page showed the oldest entry first. */
    @Test
    void auditPageListsTheNewestEntryFirst() {
        Long older = auditLogService.log(AuditAction.REQUEST_CREATED, "ServiceRequest", 1L, null, "OPEN", null, null).getId();
        Long newer = auditLogService.log(AuditAction.STATUS_CHANGED, "ServiceRequest", 1L, "OPEN", "IN_PROGRESS", null, null).getId();

        assertThat(auditLogService.getAll()).extracting(AuditLog::getId).containsSubsequence(newer, older);
    }
}
