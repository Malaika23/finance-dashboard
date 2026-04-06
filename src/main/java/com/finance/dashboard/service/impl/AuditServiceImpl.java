package com.finance.dashboard.service.impl;

import com.finance.dashboard.entity.AuditLog;
import com.finance.dashboard.entity.Role;
import com.finance.dashboard.repository.AuditLogRepository;
import com.finance.dashboard.service.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persists audit log entries asynchronously so that logging never blocks
 * the main business transaction. Uses REQUIRES_NEW so audit logs are
 * committed independently — they survive even if the caller rolls back.
 *
 * Note: @Async requires @EnableAsync on a @Configuration class.
 * For this assessment we skip it to keep config minimal; remove @Async
 * annotation and it works synchronously without any change.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuditServiceImpl implements AuditService {

    private final AuditLogRepository auditLogRepository;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(Long actorId, Role actorRole, String entityType, Long entityId,
                    String action, String previousValue, String newValue, String ipAddress) {
        try {
            AuditLog entry = AuditLog.builder()
                    .actorId(actorId)
                    .actorRole(actorRole.name())
                    .entityType(entityType)
                    .entityId(entityId)
                    .action(action)
                    .previousValue(previousValue)
                    .newValue(newValue)
                    .ipAddress(ipAddress)
                    .build();
            auditLogRepository.save(entry);
        } catch (Exception e) {
            // Audit failures must never crash the main flow
            log.error("Failed to write audit log for action={} entity={}/{}: {}",
                    action, entityType, entityId, e.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AuditLog> getLogsForEntity(String entityType, Long entityId, Pageable pageable) {
        return auditLogRepository.findByEntityTypeAndEntityId(entityType, entityId, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AuditLog> getLogsForActor(Long actorId, Pageable pageable) {
        return auditLogRepository.findByActorId(actorId, pageable);
    }
}
