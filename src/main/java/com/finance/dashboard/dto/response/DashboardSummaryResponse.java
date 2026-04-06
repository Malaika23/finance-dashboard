package com.finance.dashboard.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Aggregated summary data returned by the dashboard endpoints.
 * Modelled after the kind of overview panel in Razorpay's analytics dashboard.
 */
@Getter
@Builder
public class DashboardSummaryResponse {

    // ─── Top-level KPIs ───────────────────────────────────────────────────────
    private BigDecimal totalIncome;
    private BigDecimal totalExpenses;
    private BigDecimal netBalance;

    // ─── Counts ───────────────────────────────────────────────────────────────
    private long totalRecords;
    private long pendingApprovals;
    private long totalActiveUsers;

    // ─── Breakdowns ───────────────────────────────────────────────────────────
    /** Category → {INCOME: x, EXPENSE: y} */
    private List<CategorySummary> categoryBreakdown;

    /** Monthly trend data for chart rendering */
    private List<TrendPoint> monthlyTrend;

    /** Weekly trend data */
    private List<TrendPoint> weeklyTrend;

    /** Most recent N transactions */
    private List<FinancialRecordResponse> recentActivity;

    // ─── Nested DTOs ──────────────────────────────────────────────────────────

    @Getter
    @Builder
    public static class CategorySummary {
        private String category;
        private String type;
        private BigDecimal total;
    }

    @Getter
    @Builder
    public static class TrendPoint {
        private int year;
        private int period;   // month number OR week number depending on endpoint
        private String type;  // "INCOME" or "EXPENSE"
        private BigDecimal total;
    }
}
