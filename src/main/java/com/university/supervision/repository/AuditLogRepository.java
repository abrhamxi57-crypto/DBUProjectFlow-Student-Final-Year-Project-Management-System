package com.university.supervision.repository;

import com.university.supervision.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    Page<AuditLog> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @Query("SELECT a FROM AuditLog a WHERE LOWER(a.action) LIKE :pattern " +
           "OR LOWER(COALESCE(a.actorEmail, '')) LIKE :pattern OR LOWER(a.entityType) LIKE :pattern " +
           "ORDER BY a.createdAt DESC")
    Page<AuditLog> searchLogs(@Param("pattern") String pattern, Pageable pageable);
}
