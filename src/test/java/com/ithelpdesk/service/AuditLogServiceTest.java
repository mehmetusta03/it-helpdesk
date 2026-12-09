package com.ithelpdesk.service;

import com.ithelpdesk.model.AuditAction;
import com.ithelpdesk.model.AuditLog;
import com.ithelpdesk.model.Role;
import com.ithelpdesk.model.User;
import com.ithelpdesk.repository.AuditLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private AuditLogService auditLogService;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setFullName("Test User");
        user.setRole(Role.MANAGER);
    }

    @Test
    void log_createsAuditEntry() {
        when(auditLogRepository.save(any(AuditLog.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        AuditLog result = auditLogService.log(
                AuditAction.STATUS_CHANGED,
                "ServiceRequest",
                1L,
                "OPEN",
                "IN_PROGRESS",
                "Status changed",
                user
        );

        assertNotNull(result);
        assertEquals(AuditAction.STATUS_CHANGED, result.getAction());
        assertEquals("ServiceRequest", result.getEntityType());
        assertEquals(1L, result.getEntityId());
        assertEquals("OPEN", result.getOldValue());
        assertEquals("IN_PROGRESS", result.getNewValue());
        assertEquals(user, result.getPerformedBy());

        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    void getLogsForEntity_delegatesToRepository() {
        AuditLog log = new AuditLog();
        log.setAction(AuditAction.REQUEST_CREATED);
        when(auditLogRepository.findByEntityTypeAndEntityIdOrderByPerformedAtDesc("ServiceRequest", 1L))
                .thenReturn(List.of(log));

        List<AuditLog> result = auditLogService.getLogsForEntity("ServiceRequest", 1L);

        assertEquals(1, result.size());
        assertEquals(AuditAction.REQUEST_CREATED, result.get(0).getAction());
    }

    @Test
    void getLogsByUser_delegatesToRepository() {
        when(auditLogRepository.findByPerformedByOrderByPerformedAtDesc(user))
                .thenReturn(List.of(new AuditLog()));

        List<AuditLog> result = auditLogService.getLogsByUser(user);

        assertEquals(1, result.size());
    }

    @Test
    void countByAction_delegatesToRepository() {
        when(auditLogRepository.countByAction(AuditAction.STATUS_CHANGED)).thenReturn(5L);

        assertEquals(5L, auditLogService.countByAction(AuditAction.STATUS_CHANGED));
    }
}
