package com.finance.dashboard.service.impl;

import com.finance.dashboard.dto.request.CreateRecordRequest;
import com.finance.dashboard.dto.request.RecordFilterRequest;
import com.finance.dashboard.dto.request.UpdateRecordRequest;
import com.finance.dashboard.dto.request.UpdateStatusRequest;
import com.finance.dashboard.dto.response.FinancialRecordResponse;
import com.finance.dashboard.dto.response.PagedResponse;
import com.finance.dashboard.entity.*;
import com.finance.dashboard.exception.InvalidOperationException;
import com.finance.dashboard.exception.ResourceNotFoundException;
import com.finance.dashboard.repository.FinancialRecordRepository;
import com.finance.dashboard.repository.UserRepository;
import com.finance.dashboard.service.AuditService;
import com.finance.dashboard.service.FinancialRecordService;
import com.finance.dashboard.util.ReferenceNumberGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Set;

/**
 * Core business logic for financial record management.
 *
 * Access control is enforced at the controller level via @PreAuthorize.
 * This service layer adds additional business rule validation on top
 * (e.g., only PENDING records can be edited, approved records cannot be deleted).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class FinancialRecordServiceImpl implements FinancialRecordService {

    private static final Set<TransactionStatus> EDITABLE_STATUSES =
            EnumSet.of(TransactionStatus.PENDING);

    private static final Set<TransactionStatus> APPROVABLE_TRANSITIONS =
            EnumSet.of(TransactionStatus.APPROVED, TransactionStatus.REJECTED,
                    TransactionStatus.VOIDED);

    private final FinancialRecordRepository recordRepository;
    private final UserRepository userRepository;
    private final ReferenceNumberGenerator refGen;
    private final AuditService auditService;

    @Override
    @Transactional
    public FinancialRecordResponse createRecord(CreateRecordRequest request, Long actorId) {
        FinancialRecord record = FinancialRecord.builder()
                .referenceNumber(refGen.generate())
                .amount(request.getAmount())
                .type(request.getType())
                .category(request.getCategory().trim())
                .transactionDate(request.getTransactionDate())
                .notes(request.getNotes())
                .tag(request.getTag())
                .status(TransactionStatus.PENDING)
                .createdBy(actorId)
                .build();

        FinancialRecord saved = recordRepository.save(record);

        auditService.log(actorId, resolveActorRole(actorId),
                "FINANCIAL_RECORD", saved.getId(), "CREATE",
                null, saved.getReferenceNumber(), null);

        log.info("Financial record created: ref={} by userId={}", saved.getReferenceNumber(), actorId);
        return FinancialRecordResponse.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public FinancialRecordResponse getRecordById(Long id) {
        return FinancialRecordResponse.from(findActiveOrThrow(id));
    }

    @Override
    @Transactional
    public FinancialRecordResponse updateRecord(Long id, UpdateRecordRequest request, Long actorId) {
        FinancialRecord record = findActiveOrThrow(id);

        // Business rule: only PENDING records can be edited.
        // Once approved or rejected the record is immutable.
        if (!EDITABLE_STATUSES.contains(record.getStatus())) {
            throw new InvalidOperationException(
                    "Only PENDING records can be edited. Current status: " + record.getStatus());
        }

        String before = record.getAmount() + "|" + record.getType() + "|" + record.getCategory();

        if (request.getAmount() != null)          record.setAmount(request.getAmount());
        if (request.getType() != null)            record.setType(request.getType());
        if (request.getCategory() != null)        record.setCategory(request.getCategory().trim());
        if (request.getTransactionDate() != null) record.setTransactionDate(request.getTransactionDate());
        if (request.getNotes() != null)           record.setNotes(request.getNotes());
        if (request.getTag() != null)             record.setTag(request.getTag());

        record.setUpdatedBy(actorId);
        FinancialRecord saved = recordRepository.save(record);

        auditService.log(actorId, resolveActorRole(actorId),
                "FINANCIAL_RECORD", saved.getId(), "UPDATE",
                before, saved.getAmount() + "|" + saved.getType() + "|" + saved.getCategory(), null);

        return FinancialRecordResponse.from(saved);
    }

    @Override
    @Transactional
    public void softDeleteRecord(Long id, Long actorId) {
        FinancialRecord record = findActiveOrThrow(id);

        // Business rule: approved records require VOIDING first,
        // then can be soft-deleted only by ADMIN+. Controller handles role check.
        if (record.getStatus() == TransactionStatus.APPROVED) {
            throw new InvalidOperationException(
                    "Approved records cannot be deleted directly. " +
                    "Please void the record first using the status update endpoint.");
        }

        record.setDeleted(true);
        record.setUpdatedBy(actorId);
        recordRepository.save(record);

        auditService.log(actorId, resolveActorRole(actorId),
                "FINANCIAL_RECORD", id, "DELETE",
                record.getReferenceNumber(), "deleted=true", null);

        log.info("Financial record soft-deleted: id={} by userId={}", id, actorId);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<FinancialRecordResponse> listRecords(RecordFilterRequest filter) {
        Sort sort = filter.getSortDir().equalsIgnoreCase("asc")
                ? Sort.by(filter.getSortBy()).ascending()
                : Sort.by(filter.getSortBy()).descending();

        Pageable pageable = PageRequest.of(filter.getPage(), filter.getSize(), sort);

        Page<FinancialRecordResponse> page = recordRepository.findWithFilters(
                filter.getType(),
                filter.getCategory(),
                filter.getStatus(),
                filter.getFromDate(),
                filter.getToDate(),
                null,    // createdBy filter — can be passed as a param if needed
                filter.getSearch(),
                pageable
        ).map(FinancialRecordResponse::from);

        return PagedResponse.from(page);
    }

    @Override
    @Transactional
    public FinancialRecordResponse updateStatus(Long id, UpdateStatusRequest request, Long actorId) {
        FinancialRecord record = findActiveOrThrow(id);

        // Validate status transition
        if (!APPROVABLE_TRANSITIONS.contains(request.getStatus())) {
            throw new InvalidOperationException(
                    "Invalid target status: " + request.getStatus());
        }

        // Cannot approve a record that's already approved
        if (record.getStatus() == request.getStatus()) {
            throw new InvalidOperationException(
                    "Record is already in status: " + request.getStatus());
        }

        // Can only approve/reject PENDING records; can only VOID APPROVED records
        if (request.getStatus() == TransactionStatus.VOIDED
                && record.getStatus() != TransactionStatus.APPROVED) {
            throw new InvalidOperationException(
                    "Only APPROVED records can be voided.");
        }

        if ((request.getStatus() == TransactionStatus.APPROVED
                || request.getStatus() == TransactionStatus.REJECTED)
                && record.getStatus() != TransactionStatus.PENDING) {
            throw new InvalidOperationException(
                    "Only PENDING records can be approved or rejected. " +
                    "Current status: " + record.getStatus());
        }

        String before = record.getStatus().name();
        record.setStatus(request.getStatus());
        record.setApprovedBy(actorId);
        record.setApprovedAt(LocalDateTime.now());
        if (request.getRemarks() != null) {
            record.setNotes(record.getNotes() != null
                    ? record.getNotes() + "\n[" + request.getStatus() + "] " + request.getRemarks()
                    : "[" + request.getStatus() + "] " + request.getRemarks());
        }

        FinancialRecord saved = recordRepository.save(record);

        auditService.log(actorId, resolveActorRole(actorId),
                "FINANCIAL_RECORD", id, request.getStatus().name(),
                before, request.getStatus().name(), null);

        log.info("Record id={} status changed: {} → {} by userId={}",
                id, before, request.getStatus(), actorId);

        return FinancialRecordResponse.from(saved);
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private FinancialRecord findActiveOrThrow(Long id) {
        return recordRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("FinancialRecord", id));
    }

    private Role resolveActorRole(Long actorId) {
        return userRepository.findById(actorId)
                .map(u -> u.getRole())
                .orElse(Role.VIEWER);
    }
}
