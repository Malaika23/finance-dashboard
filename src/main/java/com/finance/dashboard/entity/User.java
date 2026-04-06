package com.finance.dashboard.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * Represents a system user with a specific role and status.
 *
 * Design decisions:
 * - Single-role model: one user = one role (simpler, clearer audit trail).
 *   Multi-role can be added later with a join table if needed.
 * - Soft delete via `active` flag (never hard-delete users for audit compliance).
 * - Password stored as BCrypt hash (never plain text).
 * - JPA auditing auto-fills createdAt/updatedAt.
 */
@Entity
@Table(name = "users", indexes = {
        @Index(name = "idx_user_email", columnList = "email", unique = true),
        @Index(name = "idx_user_role", columnList = "role")
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(nullable = false)
    private String password; // BCrypt hashed

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Role role;

    /**
     * Active flag for soft-delete behaviour.
     * Inactive users cannot log in but their records are preserved.
     */
    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(length = 20)
    private String phone;

    @Column(length = 100)
    private String department;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    /**
     * Timestamp of the user's most recent successful login.
     * Useful for session auditing and security monitoring.
     */
    private LocalDateTime lastLoginAt;
}
