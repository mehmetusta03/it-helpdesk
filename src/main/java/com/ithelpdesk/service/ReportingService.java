package com.ithelpdesk.service;

import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.ServiceRequestRepository;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReportingService {

    private final ServiceRequestRepository requestRepository;

    public ReportingService(ServiceRequestRepository requestRepository) {
        this.requestRepository = requestRepository;
    }

    // --- Kanban Flow Metrics ---

    /**
     * Calculate cycle time for a resolved/closed request.
     * Cycle time = resolvedAt - createdAt (in hours)
     */
    public Double calculateCycleTime(ServiceRequest request) {
        if (request.getResolvedAt() == null || request.getCreatedAt() == null) {
            return null;
        }
        Duration duration = Duration.between(request.getCreatedAt(), request.getResolvedAt());
        return duration.toMinutes() / 60.0;
    }

    /**
     * Average cycle time across all resolved/closed requests.
     */
    public double getAverageCycleTime() {
        List<ServiceRequest> resolved = requestRepository.findByStatus(RequestStatus.RESOLVED);
        resolved.addAll(requestRepository.findByStatus(RequestStatus.CLOSED));

        return resolved.stream()
                .map(this::calculateCycleTime)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.0);
    }

    /**
     * Calculate lead time for a closed request.
     * Lead time = closedAt - createdAt (in hours)
     */
    public Double calculateLeadTime(ServiceRequest request) {
        if (request.getClosedAt() == null || request.getCreatedAt() == null) {
            return null;
        }
        Duration duration = Duration.between(request.getCreatedAt(), request.getClosedAt());
        return duration.toMinutes() / 60.0;
    }

    /**
     * Average lead time across all closed requests.
     */
    public double getAverageLeadTime() {
        List<ServiceRequest> closed = requestRepository.findByStatus(RequestStatus.CLOSED);

        return closed.stream()
                .map(this::calculateLeadTime)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.0);
    }

    /**
     * Work item age: how long an in-progress item has been open.
     */
    public double calculateWorkItemAge(ServiceRequest request) {
        if (request.getCreatedAt() == null) {
            return 0.0;
        }
        Duration duration = Duration.between(request.getCreatedAt(), LocalDateTime.now());
        return duration.toMinutes() / 60.0;
    }

    /**
     * Throughput: number of items completed in a given period.
     */
    public long getThroughput(LocalDateTime start, LocalDateTime end) {
        List<ServiceRequest> allResolved = requestRepository.findByStatus(RequestStatus.RESOLVED);
        allResolved.addAll(requestRepository.findByStatus(RequestStatus.CLOSED));

        return allResolved.stream()
                .filter(r -> r.getResolvedAt() != null)
                .filter(r -> !r.getResolvedAt().isBefore(start) && !r.getResolvedAt().isAfter(end))
                .count();
    }

    /**
     * Current WIP: items in OPEN, IN_PROGRESS, or REOPENED status.
     */
    public int getCurrentWip() {
        int count = requestRepository.findByStatus(RequestStatus.OPEN).size();
        count += requestRepository.findByStatus(RequestStatus.IN_PROGRESS).size();
        count += requestRepository.findByStatus(RequestStatus.REOPENED).size();
        return count;
    }

    // --- Summary Statistics ---

    /**
     * Count requests by status.
     */
    public Map<RequestStatus, Long> getCountByStatus() {
        return requestRepository.findAll().stream()
                .collect(Collectors.groupingBy(ServiceRequest::getStatus, Collectors.counting()));
    }

    /**
     * Count requests by priority.
     */
    public Map<Priority, Long> getCountByPriority() {
        return requestRepository.findAll().stream()
                .collect(Collectors.groupingBy(ServiceRequest::getPriority, Collectors.counting()));
    }

    /**
     * Count requests by category.
     */
    public Map<RequestCategory, Long> getCountByCategory() {
        return requestRepository.findAll().stream()
                .collect(Collectors.groupingBy(ServiceRequest::getCategory, Collectors.counting()));
    }

    /**
     * SLA compliance rate: percentage of resolved requests that met SLA.
     */
    public double getSlaComplianceRate() {
        List<ServiceRequest> resolved = requestRepository.findByStatus(RequestStatus.RESOLVED);
        resolved.addAll(requestRepository.findByStatus(RequestStatus.CLOSED));

        if (resolved.isEmpty()) {
            return 100.0;
        }

        long metCount = resolved.stream()
                .filter(r -> r.getSlaStatus() == SlaStatus.MET || r.getSlaStatus() == SlaStatus.ON_TRACK)
                .count();

        return (metCount * 100.0) / resolved.size();
    }

    /**
     * Count of SLA breached requests.
     */
    public long getSlaBreachedCount() {
        return requestRepository.findAll().stream()
                .filter(r -> r.getSlaStatus() == SlaStatus.BREACHED)
                .count();
    }

    /**
     * Technician workload: count of active requests per technician.
     */
    public Map<String, Long> getTechnicianWorkload() {
        List<ServiceRequest> active = new ArrayList<>();
        active.addAll(requestRepository.findByStatus(RequestStatus.OPEN));
        active.addAll(requestRepository.findByStatus(RequestStatus.IN_PROGRESS));
        active.addAll(requestRepository.findByStatus(RequestStatus.REOPENED));

        return active.stream()
                .filter(r -> r.getAssignedTechnician() != null)
                .collect(Collectors.groupingBy(
                        r -> r.getAssignedTechnician().getFullName(),
                        Collectors.counting()
                ));
    }

    /**
     * Complete dashboard summary.
     */
    public DashboardSummary getDashboardSummary() {
        long totalRequests = requestRepository.count();
        Map<RequestStatus, Long> statusCounts = getCountByStatus();
        Map<Priority, Long> priorityCounts = getCountByPriority();
        Map<RequestCategory, Long> categoryCounts = getCountByCategory();
        double avgCycleTime = getAverageCycleTime();
        double avgLeadTime = getAverageLeadTime();
        double slaCompliance = getSlaComplianceRate();
        long slaBreached = getSlaBreachedCount();
        int currentWip = getCurrentWip();
        Map<String, Long> techWorkload = getTechnicianWorkload();

        return new DashboardSummary(
                totalRequests, statusCounts, priorityCounts, categoryCounts,
                avgCycleTime, avgLeadTime, slaCompliance, slaBreached,
                currentWip, techWorkload
        );
    }

    // --- Dashboard Summary Record ---

    public record DashboardSummary(
            long totalRequests,
            Map<RequestStatus, Long> statusCounts,
            Map<Priority, Long> priorityCounts,
            Map<RequestCategory, Long> categoryCounts,
            double averageCycleTimeHours,
            double averageLeadTimeHours,
            double slaCompliancePercent,
            long slaBreachedCount,
            int currentWip,
            Map<String, Long> technicianWorkload
    ) {}
}
