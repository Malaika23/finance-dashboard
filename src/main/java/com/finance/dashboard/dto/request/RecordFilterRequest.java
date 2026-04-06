package com.finance.dashboard.dto.request;

import com.finance.dashboard.entity.TransactionStatus;
import com.finance.dashboard.entity.TransactionType;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Query parameters for filtering financial records.
 * All fields are optional — null means "no filter applied".
 */
@Data
public class RecordFilterRequest {

    private TransactionType type;
    private String category;
    private TransactionStatus status;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fromDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate toDate;

    private String search;
    private int page = 0;
    private int size = 20;
    private String sortBy = "transactionDate";
    private String sortDir = "desc";
}
