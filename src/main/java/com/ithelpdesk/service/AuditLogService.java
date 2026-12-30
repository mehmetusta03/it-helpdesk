package com.ithelpdesk.service;

import com.ithelpdesk.model.AuditAction;
import com.ithelpdesk.model.AuditLog;
import com.ithelpdesk.model.User;
import com.ithelpdesk.repository.AuditLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class AuditLogService {

    private static final Logger log = LoggerFactory.getLogger(AuditLogService.class);

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public AuditLog log(AuditAction action, String entityType, Long entityId,
                        String oldValue, String newValue, String details, User performedBy) {
        AuditLog entry = new AuditLog();
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setOldValue(oldValue);
        entry.setNewValue(newValue);
        entry.setDetails(details);
        entry.setPerformedBy(performedBy);
        entry.setPerformedAt(LocalDateTime.now());
        AuditLog saved = auditLogRepository.save(entry);
        // Ad ve açıklama gibi kişisel veriler loga yazılmaz; ayrıntılar audit_logs tablosundadır.
        log.info("audit action={} entity={}#{} userId={}", action, entityType, entityId,
                performedBy != null ? performedBy.getId() : null);
        return saved;
    }

    public List<AuditLog> getLogsForEntity(String entityType, Long entityId) {
        return auditLogRepository.findByEntityTypeAndEntityIdOrderByPerformedAtDesc(entityType, entityId);
    }

    public List<AuditLog> getLogsByUser(User user) {
        return auditLogRepository.findByPerformedByOrderByPerformedAtDesc(user);
    }

    public List<AuditLog> getLogsByAction(AuditAction action) {
        return auditLogRepository.findByActionOrderByPerformedAtDesc(action);
    }

    public List<AuditLog> getLogsBetween(LocalDateTime start, LocalDateTime end) {
        return auditLogRepository.findByPerformedAtBetweenOrderByPerformedAtDesc(start, end);
    }

    /** Newest first. */
    public List<AuditLog> getAll() {
        return auditLogRepository.findAll(Sort.by(Sort.Direction.DESC, "performedAt", "id"));
    }

    public Page<AuditLog> getAllPaged(Pageable pageable) {
        return auditLogRepository.findAllByOrderByPerformedAtDesc(pageable);
    }

    public Page<AuditLog> getLogsForEntityPaged(String entityType, Long entityId, Pageable pageable) {
        return auditLogRepository.findByEntityTypeAndEntityIdOrderByPerformedAtDesc(entityType, entityId, pageable);
    }

    public long countByAction(AuditAction action) {
        return auditLogRepository.countByAction(action);
    }
}
