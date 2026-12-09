package com.ithelpdesk.repository;

import com.ithelpdesk.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, Long> {
    List<ServiceRequest> findByStatus(RequestStatus status);
    List<ServiceRequest> findByPriority(Priority priority);
    List<ServiceRequest> findByAssignedTechnician(User technician);
    List<ServiceRequest> findByRequester(User requester);
    List<ServiceRequest> findByStatusAndPriority(RequestStatus status, Priority priority);
    List<ServiceRequest> findByCategory(RequestCategory category);
    List<ServiceRequest> findBySlaStatus(SlaStatus slaStatus);

    List<ServiceRequest> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

    @Query("SELECT sr FROM ServiceRequest sr WHERE sr.description LIKE %:keyword%")
    List<ServiceRequest> searchByKeyword(@Param("keyword") String keyword);

    @Query("SELECT sr FROM ServiceRequest sr WHERE " +
           "(:status IS NULL OR sr.status = :status) AND " +
           "(:priority IS NULL OR sr.priority = :priority) AND " +
           "(:category IS NULL OR sr.category = :category) AND " +
           "(:slaStatus IS NULL OR sr.slaStatus = :slaStatus)")
    List<ServiceRequest> findByFilters(
            @Param("status") RequestStatus status,
            @Param("priority") Priority priority,
            @Param("category") RequestCategory category,
            @Param("slaStatus") SlaStatus slaStatus
    );

    long countByStatus(RequestStatus status);
    long countBySlaStatus(SlaStatus slaStatus);
    long countByPriority(Priority priority);
}
