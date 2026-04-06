package com.finance.dashboard.dto.request;

import com.finance.dashboard.entity.TransactionStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * Used by FINANCE_MANAGER and above to approve, reject, or void a record.
 */
@Data
public class UpdateStatusRequest {

    @NotNull(message = "Status is required")
    private TransactionStatus status;

    private String remarks;
}
