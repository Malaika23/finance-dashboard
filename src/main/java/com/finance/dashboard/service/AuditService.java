package com.finance.dashboard.service;

import com.finance.dashboard.entity.AuditLog;
import com.finance.dashboard.entity.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AuditService {

    void log(Long actorId, Role actorRole, String entityType, Long entityId,
             String action, String previousValue, String newValue, String ipAddress);

    Page<AuditLog> getLogsForEntity(String entityType, Long entityId, Pageable pageable);

    Page<AuditLog> getLogsForActor(Long actorId, Pageable pageable);
}
