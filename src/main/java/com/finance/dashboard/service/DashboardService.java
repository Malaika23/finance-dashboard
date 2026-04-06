package com.finance.dashboard.service;

import com.finance.dashboard.dto.response.DashboardSummaryResponse;

import java.time.LocalDate;

public interface DashboardService {

    /**
     * Returns a comprehensive summary of financial KPIs, breakdowns, and trends.
     *
     * @param fromDate start of the date range (null = no lower bound)
     * @param toDate   end of the date range (null = today)
     */
    DashboardSummaryResponse getSummary(LocalDate fromDate, LocalDate toDate);
}
