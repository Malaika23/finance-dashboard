package com.finance.dashboard.service;

import com.finance.dashboard.dto.request.CreateRecordRequest;
import com.finance.dashboard.dto.request.RecordFilterRequest;
import com.finance.dashboard.dto.request.UpdateRecordRequest;
import com.finance.dashboard.dto.request.UpdateStatusRequest;
import com.finance.dashboard.dto.response.FinancialRecordResponse;
import com.finance.dashboard.dto.response.PagedResponse;

public interface FinancialRecordService {

    FinancialRecordResponse createRecord(CreateRecordRequest request, Long actorId);

    FinancialRecordResponse getRecordById(Long id);

    FinancialRecordResponse updateRecord(Long id, UpdateRecordRequest request, Long actorId);

    void softDeleteRecord(Long id, Long actorId);

    PagedResponse<FinancialRecordResponse> listRecords(RecordFilterRequest filter);

    /**
     * Approves, rejects, or voids a record.
     * Only FINANCE_MANAGER, ADMIN, or SUPER_ADMIN may call this.
     */
    FinancialRecordResponse updateStatus(Long id, UpdateStatusRequest request, Long actorId);
}
