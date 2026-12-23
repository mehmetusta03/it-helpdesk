package com.ithelpdesk.repository;

import com.ithelpdesk.model.AuditAction;
import com.ithelpdesk.model.AuditLog;
import com.ithelpdesk.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findByEntityTypeAndEntityIdOrderByPerformedAtDesc(String entityType, Long entityId);

    List<AuditLog> findByPerformedByOrderByPerformedAtDesc(User user);

    List<AuditLog> findByActionOrderByPerformedAtDesc(AuditAction action);

    List<AuditLog> findByPerformedAtBetweenOrderByPerformedAtDesc(LocalDateTime start, LocalDateTime end);

    @Query("SELECT a FROM AuditLog a WHERE a.entityType = :entityType ORDER BY a.performedAt DESC")
    List<AuditLog> findByEntityType(@Param("entityType") String entityType);

    long countByAction(AuditAction action);

    long countByPerformedAtBetween(LocalDateTime start, LocalDateTime end);

    // Paginated
    Page<AuditLog> findAllByOrderByPerformedAtDesc(Pageable pageable);
    Page<AuditLog> findByEntityTypeAndEntityIdOrderByPerformedAtDesc(String entityType, Long entityId, Pageable pageable);
}
