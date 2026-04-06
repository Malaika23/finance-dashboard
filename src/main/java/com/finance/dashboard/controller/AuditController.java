package com.finance.dashboard.controller;

import com.finance.dashboard.dto.response.ApiResponse;
import com.finance.dashboard.entity.AuditLog;
import com.finance.dashboard.service.AuditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Audit log endpoints.
 *
 * Access control:
 * - SUPER_ADMIN, ADMIN: full audit log access
 * - AUDITOR: full audit log access (read-only by design)
 * - FINANCE_MANAGER, ANALYST: access to record-level audit trails only
 *
 * Rationale: Auditors need to see the full trail to do their job.
 * Lower roles don't have access to user-level audit logs for privacy.
 */
@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
@Tag(name = "Audit Logs", description = "View audit trail for entities and user actions")
public class AuditController {

    private final AuditService auditService;

    @GetMapping("/records/{recordId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','AUDITOR','FINANCE_MANAGER','ANALYST')")
    @Operation(summary = "Get audit trail for a specific financial record")
    public ResponseEntity<ApiResponse<Page<AuditLog>>> getRecordAuditLogs(
            @PathVariable Long recordId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Page<AuditLog> logs = auditService.getLogsForEntity(
                "FINANCIAL_RECORD", recordId,
                PageRequest.of(page, size, Sort.by("createdAt").descending()));

        return ResponseEntity.ok(ApiResponse.success(logs));
    }

    @GetMapping("/users/{userId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','AUDITOR')")
    @Operation(summary = "Get all actions performed by a specific user")
    public ResponseEntity<ApiResponse<Page<AuditLog>>> getUserAuditLogs(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Page<AuditLog> logs = auditService.getLogsForActor(
                userId,
                PageRequest.of(page, size, Sort.by("createdAt").descending()));

        return ResponseEntity.ok(ApiResponse.success(logs));
    }
}
