package com.university.supervision.service;

import com.university.supervision.entity.AuditLog;
import com.university.supervision.entity.User;
import com.university.supervision.repository.AuditLogRepository;
import com.university.supervision.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    public AuditLogService(AuditLogRepository auditLogRepository, UserRepository userRepository) {
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void log(Long actorUserId, String actorEmail, String action, String entityType, String entityId, String details) {
        log(actorUserId, actorEmail, action, entityType, entityId, details, null);
    }

    @Transactional
    public void log(Long actorUserId, String actorEmail, String action, String entityType, String entityId, String details, String ipAddress) {
        AuditLog entry = new AuditLog();
        if (actorUserId != null) {
            userRepository.findById(actorUserId).ifPresent(entry::setActorUser);
        }
        entry.setActorEmail(actorEmail);
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetails(details);
        entry.setIpAddress(ipAddress);
        auditLogRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> searchLogs(String q, int page, int size) {
        var pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(5, size)));
        if (q == null || q.isBlank()) {
            return auditLogRepository.findAllByOrderByCreatedAtDesc(pageable);
        }
        String pattern = "%" + q.trim().toLowerCase() + "%";
        return auditLogRepository.searchLogs(pattern, pageable);
    }
}
