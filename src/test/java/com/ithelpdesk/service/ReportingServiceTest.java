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
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportingServiceTest {

    @Mock
    private ServiceRequestRepository requestRepository;

    @InjectMocks
    private ReportingService reportingService;

    private ServiceRequest resolvedRequest;
    private ServiceRequest closedRequest;
    private ServiceRequest openRequest;

    @BeforeEach
    void setUp() {
        User requester = new User();
        requester.setId(1L);
        requester.setFullName("Test User");

        User technician = new User();
        technician.setId(2L);
        technician.setFullName("Test Technician");
        technician.setRole(Role.TECHNICIAN);

        openRequest = new ServiceRequest();
        openRequest.setId(1L);
        openRequest.setStatus(RequestStatus.OPEN);
        openRequest.setPriority(Priority.HIGH);
        openRequest.setCategory(RequestCategory.SOFTWARE);
        openRequest.setSlaStatus(SlaStatus.ON_TRACK);
        openRequest.setCreatedAt(LocalDateTime.now().minusHours(10));
        openRequest.setAssignedTechnician(technician);

        resolvedRequest = new ServiceRequest();
        resolvedRequest.setId(2L);
        resolvedRequest.setStatus(RequestStatus.RESOLVED);
        resolvedRequest.setPriority(Priority.MEDIUM);
        resolvedRequest.setCategory(RequestCategory.HARDWARE);
        resolvedRequest.setSlaStatus(SlaStatus.MET);
        resolvedRequest.setCreatedAt(LocalDateTime.now().minusHours(6));
        resolvedRequest.setResolvedAt(LocalDateTime.now().minusHours(2));

        closedRequest = new ServiceRequest();
        closedRequest.setId(3L);
        closedRequest.setStatus(RequestStatus.CLOSED);
        closedRequest.setPriority(Priority.LOW);
        closedRequest.setCategory(RequestCategory.NETWORK);
        closedRequest.setSlaStatus(SlaStatus.ON_TRACK);
        closedRequest.setCreatedAt(LocalDateTime.now().minusHours(24));
        closedRequest.setResolvedAt(LocalDateTime.now().minusHours(10));
        closedRequest.setClosedAt(LocalDateTime.now().minusHours(5));
    }

    @Test
    void calculateCycleTime_resolvedRequest_returnsHours() {
        Double cycleTime = reportingService.calculateCycleTime(resolvedRequest);
        assertNotNull(cycleTime);
        assertTrue(cycleTime > 0);
        // Created 6 hours ago, resolved 2 hours ago → approximately 4 hours
        assertEquals(4.0, cycleTime, 0.1);
    }

    @Test
    void calculateCycleTime_openRequest_returnsNull() {
        assertNull(reportingService.calculateCycleTime(openRequest));
    }

    @Test
    void getAverageCycleTime_withResolvedRequests_returnsAverage() {
        when(requestRepository.findByStatus(RequestStatus.RESOLVED))
                .thenReturn(List.of(resolvedRequest));
        when(requestRepository.findByStatus(RequestStatus.CLOSED))
                .thenReturn(List.of(closedRequest));

        double avgCycleTime = reportingService.getAverageCycleTime();
        assertTrue(avgCycleTime > 0);
    }

    @Test
    void getAverageCycleTime_noResolvedRequests_returnsZero() {
        when(requestRepository.findByStatus(RequestStatus.RESOLVED))
                .thenReturn(Collections.emptyList());
        when(requestRepository.findByStatus(RequestStatus.CLOSED))
                .thenReturn(Collections.emptyList());

        assertEquals(0.0, reportingService.getAverageCycleTime());
    }

    @Test
    void calculateLeadTime_closedRequest_returnsHours() {
        Double leadTime = reportingService.calculateLeadTime(closedRequest);
        assertNotNull(leadTime);
        // Created 24 hours ago, closed 5 hours ago → approximately 19 hours
        assertEquals(19.0, leadTime, 0.1);
    }

    @Test
    void getCurrentWip_countsActiveStatuses() {
        when(requestRepository.findByStatus(RequestStatus.OPEN))
                .thenReturn(List.of(openRequest));
        when(requestRepository.findByStatus(RequestStatus.IN_PROGRESS))
                .thenReturn(Collections.emptyList());
        when(requestRepository.findByStatus(RequestStatus.REOPENED))
                .thenReturn(Collections.emptyList());

        assertEquals(1, reportingService.getCurrentWip());
    }

    @Test
    void getCountByStatus_returnsMap() {
        when(requestRepository.findAll())
                .thenReturn(Arrays.asList(openRequest, resolvedRequest, closedRequest));

        Map<RequestStatus, Long> counts = reportingService.getCountByStatus();
        assertEquals(1L, counts.get(RequestStatus.OPEN));
        assertEquals(1L, counts.get(RequestStatus.RESOLVED));
        assertEquals(1L, counts.get(RequestStatus.CLOSED));
    }

    @Test
    void getSlaComplianceRate_allMet_returns100() {
        when(requestRepository.findByStatus(RequestStatus.RESOLVED))
                .thenReturn(List.of(resolvedRequest));
        when(requestRepository.findByStatus(RequestStatus.CLOSED))
                .thenReturn(List.of(closedRequest));

        double compliance = reportingService.getSlaComplianceRate();
        assertEquals(100.0, compliance, 0.01);
    }

    @Test
    void getSlaComplianceRate_noResolved_returns100() {
        when(requestRepository.findByStatus(RequestStatus.RESOLVED))
                .thenReturn(Collections.emptyList());
        when(requestRepository.findByStatus(RequestStatus.CLOSED))
                .thenReturn(Collections.emptyList());

        assertEquals(100.0, reportingService.getSlaComplianceRate());
    }

    @Test
    void missingTimestampsDoNotTurnIncompleteRequestsIntoZeroDurationCompletions() {
        assertNull(reportingService.calculateLeadTime(openRequest));
        closedRequest.setCreatedAt(null);
        assertNull(reportingService.calculateCycleTime(closedRequest));
        assertNull(reportingService.calculateLeadTime(closedRequest));
        assertEquals(0.0, reportingService.calculateWorkItemAge(closedRequest));
    }

    @Test
    void breachedClosedRequestReducesComplianceEvenWhenResolvedRequestMetSla() {
        closedRequest.setSlaStatus(SlaStatus.BREACHED);
        when(requestRepository.findByStatus(RequestStatus.RESOLVED)).thenReturn(List.of(resolvedRequest));
        when(requestRepository.findByStatus(RequestStatus.CLOSED)).thenReturn(List.of(closedRequest));

        assertEquals(50.0, reportingService.getSlaComplianceRate());
    }

    @Test
    void throughputIncludesBothEndpointsAndIgnoresMissingAndOutOfRangeResolutions() {
        LocalDateTime start = LocalDateTime.of(2026, 12, 23, 9, 0);
        LocalDateTime end = start.plusHours(8);
        resolvedRequest.setResolvedAt(start);
        closedRequest.setResolvedAt(end);
        ServiceRequest before = new ServiceRequest();
        before.setResolvedAt(start.minusSeconds(1));
        ServiceRequest after = new ServiceRequest();
        after.setResolvedAt(end.plusSeconds(1));
        when(requestRepository.findByStatus(RequestStatus.RESOLVED))
                .thenReturn(List.of(before, resolvedRequest, new ServiceRequest()));
        when(requestRepository.findByStatus(RequestStatus.CLOSED)).thenReturn(List.of(closedRequest, after));

        assertEquals(2, reportingService.getThroughput(start, end));
    }

    @Test
    void getTechnicianWorkload_returnsCorrectCounts() {
        when(requestRepository.findByStatus(RequestStatus.OPEN))
                .thenReturn(List.of(openRequest));
        when(requestRepository.findByStatus(RequestStatus.IN_PROGRESS))
                .thenReturn(Collections.emptyList());
        when(requestRepository.findByStatus(RequestStatus.REOPENED))
                .thenReturn(Collections.emptyList());

        Map<String, Long> workload = reportingService.getTechnicianWorkload();
        assertEquals(1L, workload.get("Test Technician"));
    }
}
