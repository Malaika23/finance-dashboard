package com.finance.dashboard.controller;

import com.finance.dashboard.dto.response.ApiResponse;
import com.finance.dashboard.dto.response.DashboardSummaryResponse;
import com.finance.dashboard.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * Dashboard summary endpoints.
 *
 * Access control:
 * - All authenticated roles can access these endpoints.
 * - VIEWER role is explicitly allowed (read-only dashboard view is their primary use case).
 * - AUDITOR also has access (they need to audit summary data too).
 */
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "Aggregated financial summaries and analytics")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/summary")
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Get comprehensive dashboard summary",
            description = """
                    Returns:
                    - Total income, total expenses, net balance
                    - Count of pending approvals and active users
                    - Category-wise breakdown (income vs expense)
                    - Monthly trend (last 12 months)
                    - Weekly trend (last 8 weeks)
                    - 10 most recent transactions
                    
                    Date range is optional — omit for all-time data.
                    """
    )
    public ResponseEntity<ApiResponse<DashboardSummaryResponse>> getSummary(
            @Parameter(description = "Start date (YYYY-MM-DD). Defaults to all time.")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fromDate,

            @Parameter(description = "End date (YYYY-MM-DD). Defaults to today.")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate toDate) {

        DashboardSummaryResponse summary = dashboardService.getSummary(fromDate, toDate);
        return ResponseEntity.ok(ApiResponse.success(summary));
    }
}
