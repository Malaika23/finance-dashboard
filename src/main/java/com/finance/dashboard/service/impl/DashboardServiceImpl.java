package com.finance.dashboard.service.impl;

import com.finance.dashboard.dto.response.DashboardSummaryResponse;
import com.finance.dashboard.dto.response.DashboardSummaryResponse.CategorySummary;
import com.finance.dashboard.dto.response.DashboardSummaryResponse.TrendPoint;
import com.finance.dashboard.dto.response.FinancialRecordResponse;
import com.finance.dashboard.entity.TransactionStatus;
import com.finance.dashboard.entity.TransactionType;
import com.finance.dashboard.repository.FinancialRecordRepository;
import com.finance.dashboard.repository.UserRepository;
import com.finance.dashboard.service.DashboardService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Computes all aggregated dashboard data.
 *
 * All queries are read-only (no writes here) and run within a single
 * read transaction to get a consistent snapshot.
 *
 * For the monthly trend, we look back 12 months by default.
 * For the weekly trend, we look back 8 weeks.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DashboardServiceImpl implements DashboardService {

    private static final int RECENT_ACTIVITY_LIMIT = 10;
    private static final int MONTHLY_TREND_MONTHS = 12;
    private static final int WEEKLY_TREND_WEEKS = 8;

    private final FinancialRecordRepository recordRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public DashboardSummaryResponse getSummary(LocalDate fromDate, LocalDate toDate) {
        LocalDate effectiveToDate = toDate != null ? toDate : LocalDate.now();
        // fromDate null = no lower bound (all time) for top-level totals

        // ── KPIs ─────────────────────────────────────────────────────────────
        BigDecimal totalIncome = recordRepository.sumByTypeAndDateRange(
                TransactionType.INCOME, fromDate, effectiveToDate);
        BigDecimal totalExpenses = recordRepository.sumByTypeAndDateRange(
                TransactionType.EXPENSE, fromDate, effectiveToDate);
        BigDecimal netBalance = totalIncome.subtract(totalExpenses);

        // ── Counts ────────────────────────────────────────────────────────────
        long totalRecords = recordRepository.countByDeletedFalse();
        long pendingApprovals = recordRepository.countByStatusAndDeletedFalse(TransactionStatus.PENDING);
        long totalActiveUsers = userRepository.countByActiveTrue();

        // ── Category breakdown ────────────────────────────────────────────────
        List<Object[]> categoryRaw = recordRepository.getCategoryWiseTotals(fromDate, effectiveToDate);
        List<CategorySummary> categoryBreakdown = categoryRaw.stream()
                .map(row -> CategorySummary.builder()
                        .category((String) row[0])
                        .total((BigDecimal) row[1])
                        .type(((TransactionType) row[2]).name())
                        .build())
                .collect(Collectors.toList());

        // ── Monthly trend (last 12 months) ────────────────────────────────────
        LocalDate monthlyFrom = LocalDate.now().minusMonths(MONTHLY_TREND_MONTHS);
        List<Object[]> monthlyRaw = recordRepository.getMonthlyTrend(monthlyFrom);
        List<TrendPoint> monthlyTrend = monthlyRaw.stream()
                .map(row -> TrendPoint.builder()
                        .year(toInt(row[0]))
                        .period(toInt(row[1]))   // month number (1-12)
                        .type(((TransactionType) row[2]).name())
                        .total((BigDecimal) row[3])
                        .build())
                .collect(Collectors.toList());

        // ── Weekly trend (last 8 weeks) ───────────────────────────────────────
        LocalDate weeklyFrom = LocalDate.now().minusWeeks(WEEKLY_TREND_WEEKS);
        List<Object[]> weeklyRaw = recordRepository.getWeeklyTrend(weeklyFrom);
        List<TrendPoint> weeklyTrend = weeklyRaw.stream()
                .map(row -> TrendPoint.builder()
                        .year(toInt(row[0]))
                        .period(toInt(row[1]))   // ISO week number
                        .type(row[2].toString())
                        .total(toBigDecimal(row[3]))
                        .build())
                .collect(Collectors.toList());

        // ── Recent activity ───────────────────────────────────────────────────
        List<FinancialRecordResponse> recentActivity = recordRepository
                .findRecentActivity(PageRequest.of(0, RECENT_ACTIVITY_LIMIT))
                .stream()
                .map(FinancialRecordResponse::from)
                .collect(Collectors.toList());

        return DashboardSummaryResponse.builder()
                .totalIncome(totalIncome)
                .totalExpenses(totalExpenses)
                .netBalance(netBalance)
                .totalRecords(totalRecords)
                .pendingApprovals(pendingApprovals)
                .totalActiveUsers(totalActiveUsers)
                .categoryBreakdown(categoryBreakdown)
                .monthlyTrend(monthlyTrend)
                .weeklyTrend(weeklyTrend)
                .recentActivity(recentActivity)
                .build();
    }

    // ─── Type-safe casting helpers ────────────────────────────────────────────

    private int toInt(Object o) {
        if (o instanceof Number n) return n.intValue();
        return Integer.parseInt(o.toString());
    }

    private BigDecimal toBigDecimal(Object o) {
        if (o instanceof BigDecimal bd) return bd;
        if (o instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return new BigDecimal(o.toString());
    }
}
