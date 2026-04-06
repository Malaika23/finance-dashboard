package com.finance.dashboard.repository;

import com.finance.dashboard.entity.FinancialRecord;
import com.finance.dashboard.entity.TransactionStatus;
import com.finance.dashboard.entity.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface FinancialRecordRepository extends JpaRepository<FinancialRecord, Long> {

    Optional<FinancialRecord> findByIdAndDeletedFalse(Long id);

    Optional<FinancialRecord> findByReferenceNumberAndDeletedFalse(String referenceNumber);

    /**
     * Flexible filtered query for listing records.
     * All filter parameters are optional — null means "no filter on this field".
     */
    @Query("""
            SELECT r FROM FinancialRecord r
            WHERE r.deleted = false
              AND (:type IS NULL OR r.type = :type)
              AND (:category IS NULL OR LOWER(r.category) = LOWER(:category))
              AND (:status IS NULL OR r.status = :status)
              AND (:fromDate IS NULL OR r.transactionDate >= :fromDate)
              AND (:toDate IS NULL OR r.transactionDate <= :toDate)
              AND (:createdBy IS NULL OR r.createdBy = :createdBy)
              AND (:search IS NULL OR LOWER(r.notes) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(r.referenceNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(r.tag) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<FinancialRecord> findWithFilters(
            @Param("type") TransactionType type,
            @Param("category") String category,
            @Param("status") TransactionStatus status,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("createdBy") Long createdBy,
            @Param("search") String search,
            Pageable pageable
    );

    // ─── Dashboard Aggregation Queries ───────────────────────────────────────

    @Query("""
            SELECT COALESCE(SUM(r.amount), 0)
            FROM FinancialRecord r
            WHERE r.deleted = false AND r.type = :type
              AND (:fromDate IS NULL OR r.transactionDate >= :fromDate)
              AND (:toDate IS NULL OR r.transactionDate <= :toDate)
            """)
    BigDecimal sumByTypeAndDateRange(
            @Param("type") TransactionType type,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate
    );

    @Query("""
            SELECT r.category, SUM(r.amount), r.type
            FROM FinancialRecord r
            WHERE r.deleted = false
              AND (:fromDate IS NULL OR r.transactionDate >= :fromDate)
              AND (:toDate IS NULL OR r.transactionDate <= :toDate)
            GROUP BY r.category, r.type
            ORDER BY SUM(r.amount) DESC
            """)
    List<Object[]> getCategoryWiseTotals(
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate
    );

    /**
     * Monthly trend — returns (year, month, type, total) tuples.
     * Used to power the trend chart on the dashboard.
     */
    @Query("""
            SELECT YEAR(r.transactionDate), MONTH(r.transactionDate), r.type, SUM(r.amount)
            FROM FinancialRecord r
            WHERE r.deleted = false
              AND r.transactionDate >= :fromDate
            GROUP BY YEAR(r.transactionDate), MONTH(r.transactionDate), r.type
            ORDER BY YEAR(r.transactionDate), MONTH(r.transactionDate), r.type
            """)
    List<Object[]> getMonthlyTrend(@Param("fromDate") LocalDate fromDate);

    /**
     * Weekly trend — returns (year, week, type, total) tuples.
     */
    @Query(value = """
            SELECT YEAR(transaction_date), WEEK(transaction_date), type, SUM(amount)
            FROM financial_records
            WHERE deleted = false
              AND transaction_date >= :fromDate
            GROUP BY YEAR(transaction_date), WEEK(transaction_date), type
            ORDER BY YEAR(transaction_date), WEEK(transaction_date), type
            """, nativeQuery = true)
    List<Object[]> getWeeklyTrend(@Param("fromDate") LocalDate fromDate);

    /** Recent activity — last N non-deleted records ordered by creation time. */
    @Query("""
            SELECT r FROM FinancialRecord r
            WHERE r.deleted = false
            ORDER BY r.createdAt DESC
            """)
    List<FinancialRecord> findRecentActivity(Pageable pageable);

    long countByDeletedFalse();

    long countByTypeAndDeletedFalse(TransactionType type);

    long countByStatusAndDeletedFalse(TransactionStatus status);
}
