package com.ithelpdesk.service;

import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.ServiceRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EscalationServiceTest {

    @Mock
    private ServiceRequestRepository requestRepository;

    @Mock
    private AuditLogService auditLogService;

    @Mock private NotificationService notificationService;

    @InjectMocks
    private EscalationService escalationService;

    private ServiceRequest request;
    private User manager;

    @BeforeEach
    void setUp() {
        manager = new User();
        manager.setId(1L);
        manager.setFullName("Manager");
        manager.setRole(Role.MANAGER);

        request = new ServiceRequest();
        request.setId(1L);
        request.setStatus(RequestStatus.OPEN);
        request.setPriority(Priority.LOW);
        request.setSlaStatus(SlaStatus.ON_TRACK);
        request.setCreatedAt(LocalDateTime.now().minusHours(10));
    }

    @Test
    void getEscalatedPriority_lowToMedium() {
        assertEquals(Priority.MEDIUM, escalationService.getEscalatedPriority(Priority.LOW));
    }

    @Test
    void getEscalatedPriority_mediumToHigh() {
        assertEquals(Priority.HIGH, escalationService.getEscalatedPriority(Priority.MEDIUM));
    }

    @Test
    void getEscalatedPriority_highToCritical() {
        assertEquals(Priority.CRITICAL, escalationService.getEscalatedPriority(Priority.HIGH));
    }

    @Test
    void getEscalatedPriority_criticalStaysCritical() {
        assertEquals(Priority.CRITICAL, escalationService.getEscalatedPriority(Priority.CRITICAL));
    }

    @Test
    void checkAndEscalate_atRiskNoTechnician_escalates() {
        request.setSlaStatus(SlaStatus.AT_RISK);
        request.setAssignedTechnician(null);

        when(requestRepository.save(any())).thenReturn(request);
        when(auditLogService.log(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new AuditLog());

        boolean result = escalationService.checkAndEscalate(request, manager);

        assertTrue(result);
        assertEquals(Priority.MEDIUM, request.getPriority());
        verify(notificationService).notifyPriorityEscalation(request, Priority.LOW, Priority.MEDIUM);
        verify(auditLogService).log(eq(AuditAction.PRIORITY_ESCALATED),
                eq("ServiceRequest"), eq(1L), eq("LOW"), eq("MEDIUM"), any(), eq(manager));
    }

    @Test
    void checkAndEscalate_breached_escalates() {
        request.setSlaStatus(SlaStatus.BREACHED);
        request.setPriority(Priority.MEDIUM);

        when(requestRepository.save(any())).thenReturn(request);
        when(auditLogService.log(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new AuditLog());

        boolean result = escalationService.checkAndEscalate(request, manager);

        assertTrue(result);
        assertEquals(Priority.HIGH, request.getPriority());
    }

    @Test
    void checkAndEscalate_resolvedRequest_noEscalation() {
        request.setStatus(RequestStatus.RESOLVED);
        request.setSlaStatus(SlaStatus.BREACHED);

        boolean result = escalationService.checkAndEscalate(request, manager);

        assertFalse(result);
        verify(requestRepository, never()).save(any());
    }

    @Test
    void checkAndEscalate_onTrack_noEscalation() {
        request.setSlaStatus(SlaStatus.ON_TRACK);

        boolean result = escalationService.checkAndEscalate(request, manager);

        assertFalse(result);
        verify(requestRepository, never()).save(any());
    }

    @Test
    void needsManagerAttention_criticalBreached_true() {
        request.setPriority(Priority.CRITICAL);
        request.setSlaStatus(SlaStatus.BREACHED);

        assertTrue(escalationService.needsManagerAttention(request));
    }

    @Test
    void needsManagerAttention_highBreached_false() {
        request.setPriority(Priority.HIGH);
        request.setSlaStatus(SlaStatus.BREACHED);

        assertFalse(escalationService.needsManagerAttention(request));
    }

    @Test
    void runEscalationCheck_escalatesMultiple() {
        ServiceRequest request2 = new ServiceRequest();
        request2.setId(2L);
        request2.setStatus(RequestStatus.IN_PROGRESS);
        request2.setPriority(Priority.HIGH);
        request2.setSlaStatus(SlaStatus.BREACHED);

        request.setSlaStatus(SlaStatus.BREACHED);

        when(requestRepository.findByStatus(RequestStatus.OPEN))
                .thenReturn(new ArrayList<>(List.of(request)));
        when(requestRepository.findByStatus(RequestStatus.IN_PROGRESS))
                .thenReturn(new ArrayList<>(List.of(request2)));
        when(requestRepository.findByStatus(RequestStatus.REOPENED))
                .thenReturn(new ArrayList<>(Collections.emptyList()));
        when(requestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(auditLogService.log(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new AuditLog());

        int escalated = escalationService.runEscalationCheck(manager);

        assertEquals(2, escalated);
    }
}
