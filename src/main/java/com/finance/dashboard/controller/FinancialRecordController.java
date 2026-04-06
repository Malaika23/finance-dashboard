package com.finance.dashboard.controller;

import com.finance.dashboard.dto.request.CreateRecordRequest;
import com.finance.dashboard.dto.request.RecordFilterRequest;
import com.finance.dashboard.dto.request.UpdateRecordRequest;
import com.finance.dashboard.dto.request.UpdateStatusRequest;
import com.finance.dashboard.dto.response.ApiResponse;
import com.finance.dashboard.dto.response.FinancialRecordResponse;
import com.finance.dashboard.dto.response.PagedResponse;
import com.finance.dashboard.service.FinancialRecordService;
import com.finance.dashboard.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Financial records CRUD and status management endpoints.
 *
 * Access control matrix:
 * ┌────────────────────────────────┬──────────────────────────────────────────┐
 * │ Endpoint                       │ Allowed Roles                            │
 * ├────────────────────────────────┼──────────────────────────────────────────┤
 * │ POST   /records                │ SUPER_ADMIN, ADMIN, FINANCE_MANAGER,     │
 * │                                │ ACCOUNTANT                               │
 * │ GET    /records                │ All authenticated roles                  │
 * │ GET    /records/{id}           │ All authenticated roles                  │
 * │ PUT    /records/{id}           │ SUPER_ADMIN, ADMIN, FINANCE_MANAGER,     │
 * │                                │ ACCOUNTANT                               │
 * │ DELETE /records/{id}           │ SUPER_ADMIN, ADMIN                       │
 * │ PATCH  /records/{id}/status    │ SUPER_ADMIN, ADMIN, FINANCE_MANAGER      │
 * └────────────────────────────────┴──────────────────────────────────────────┘
 *
 * AUDITOR and VIEWER get read-only access (GET only).
 * ANALYST gets read access.
 */
@RestController
@RequestMapping("/api/records")
@RequiredArgsConstructor
@Tag(name = "Financial Records", description = "Create, view, update, and manage financial records")
public class FinancialRecordController {

    private final FinancialRecordService recordService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','FINANCE_MANAGER','ACCOUNTANT')")
    @Operation(summary = "Create a new financial record")
    public ResponseEntity<ApiResponse<FinancialRecordResponse>> createRecord(
            @Valid @RequestBody CreateRecordRequest request) {
        FinancialRecordResponse record =
                recordService.createRecord(request, SecurityUtils.getCurrentUserId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Record created successfully.", record));
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List financial records with optional filters and pagination")
    public ResponseEntity<ApiResponse<PagedResponse<FinancialRecordResponse>>> listRecords(
            RecordFilterRequest filter) {
        return ResponseEntity.ok(ApiResponse.success(recordService.listRecords(filter)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get a single financial record by ID")
    public ResponseEntity<ApiResponse<FinancialRecordResponse>> getRecord(
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(recordService.getRecordById(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','FINANCE_MANAGER','ACCOUNTANT')")
    @Operation(summary = "Update a financial record (only PENDING records can be edited)")
    public ResponseEntity<ApiResponse<FinancialRecordResponse>> updateRecord(
            @PathVariable Long id,
            @Valid @RequestBody UpdateRecordRequest request) {
        FinancialRecordResponse updated =
                recordService.updateRecord(id, request, SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(ApiResponse.success("Record updated successfully.", updated));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Operation(summary = "Soft-delete a financial record (APPROVED records must be voided first)")
    public ResponseEntity<ApiResponse<Void>> deleteRecord(@PathVariable Long id) {
        recordService.softDeleteRecord(id, SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(ApiResponse.successMessage("Record deleted successfully."));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','FINANCE_MANAGER')")
    @Operation(summary = "Approve, reject, or void a financial record")
    public ResponseEntity<ApiResponse<FinancialRecordResponse>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatusRequest request) {
        FinancialRecordResponse updated =
                recordService.updateStatus(id, request, SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(
                ApiResponse.success("Record status updated to " + updated.getStatus(), updated));
    }
}
