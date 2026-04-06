package com.finance.dashboard.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * Immutable audit log entry.
 *
 * Records every significant state-changing action in the system.
 * Inspired by Razorpay's audit trail feature in the admin dashboard.
 *
 * Audit logs are NEVER updated or deleted — they represent an append-only
 * ledger of what happened and who did it.
 */
@Entity
@Table(name = "audit_logs", indexes = {
        @Index(name = "idx_audit_actor", columnList = "actorId"),
        @Index(name = "idx_audit_entity", columnList = "entityType,entityId"),
        @Index(name = "idx_audit_timestamp", columnList = "createdAt")
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** ID of the user who performed the action. */
    @Column(nullable = false)
    private Long actorId;

    /** Role of the actor at the time of the action. */
    @Column(nullable = false, length = 30)
    private String actorRole;

    /** Type of entity affected (e.g., "FINANCIAL_RECORD", "USER"). */
    @Column(nullable = false, length = 50)
    private String entityType;

    /** ID of the affected entity. */
    private Long entityId;

    /** Action performed (e.g., "CREATE", "UPDATE", "DELETE", "APPROVE"). */
    @Column(nullable = false, length = 50)
    private String action;

    /** JSON snapshot of values before the change (null for CREATE). */
    @Column(columnDefinition = "TEXT")
    private String previousValue;

    /** JSON snapshot of values after the change (null for DELETE). */
    @Column(columnDefinition = "TEXT")
    private String newValue;

    /** Client IP address for security monitoring. */
    @Column(length = 50)
    private String ipAddress;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
