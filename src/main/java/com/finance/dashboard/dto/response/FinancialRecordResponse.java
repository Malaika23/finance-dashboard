package com.finance.dashboard.dto.response;

import com.finance.dashboard.entity.FinancialRecord;
import com.finance.dashboard.entity.TransactionStatus;
import com.finance.dashboard.entity.TransactionType;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Builder
public class FinancialRecordResponse {

    private Long id;
    private String referenceNumber;
    private BigDecimal amount;
    private TransactionType type;
    private String category;
    private LocalDate transactionDate;
    private String notes;
    private TransactionStatus status;
    private String tag;
    private Long createdBy;
    private Long updatedBy;
    private Long approvedBy;
    private LocalDateTime approvedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static FinancialRecordResponse from(FinancialRecord r) {
        return FinancialRecordResponse.builder()
                .id(r.getId())
                .referenceNumber(r.getReferenceNumber())
                .amount(r.getAmount())
                .type(r.getType())
                .category(r.getCategory())
                .transactionDate(r.getTransactionDate())
                .notes(r.getNotes())
                .status(r.getStatus())
                .tag(r.getTag())
                .createdBy(r.getCreatedBy())
                .updatedBy(r.getUpdatedBy())
                .approvedBy(r.getApprovedBy())
                .approvedAt(r.getApprovedAt())
                .createdAt(r.getCreatedAt())
                .updatedAt(r.getUpdatedAt())
                .build();
    }
}
