package com.ithelpdesk.repository;

import com.ithelpdesk.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.Collection;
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

    // Paginated queries
    Page<ServiceRequest> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<ServiceRequest> findByRequesterOrderByCreatedAtDesc(User requester, Pageable pageable);
    Page<ServiceRequest> findByAssignedTechnicianOrderByCreatedAtDesc(User technician, Pageable pageable);

    @Query("SELECT sr FROM ServiceRequest sr WHERE " +
           "(:status IS NULL OR sr.status = :status) AND " +
           "(:priority IS NULL OR sr.priority = :priority) AND " +
           "(:category IS NULL OR sr.category = :category) AND " +
           "(:slaStatus IS NULL OR sr.slaStatus = :slaStatus) " +
           "ORDER BY sr.createdAt DESC")
    Page<ServiceRequest> findByFilters(
            @Param("status") RequestStatus status,
            @Param("priority") Priority priority,
            @Param("category") RequestCategory category,
            @Param("slaStatus") SlaStatus slaStatus,
            Pageable pageable
    );

    boolean existsByAssignedTechnicianAndStatusNot(User technician, RequestStatus status);
    long countByStatus(RequestStatus status);
    long countBySlaStatus(SlaStatus slaStatus);
    long countBySlaStatusAndStatusIn(SlaStatus slaStatus, Collection<RequestStatus> statuses);
    long countByPriority(Priority priority);
}
