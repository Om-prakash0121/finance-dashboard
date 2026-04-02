package com.finance.dashboard.repository;

import com.finance.dashboard.entity.FinancialRecord;
import com.finance.dashboard.enums.TransactionType;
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

    // ── Basic lookups ──────────────────────────────────────────────────────────

    Optional<FinancialRecord> findByIdAndDeletedFalse(Long id);

    // ── Filtered paged queries (main listing endpoint) ─────────────────────────

    @Query("""
            SELECT r FROM FinancialRecord r
            WHERE r.deleted = false
              AND (:type     IS NULL OR r.type     = :type)
              AND (:category IS NULL OR LOWER(r.category) LIKE LOWER(CONCAT('%', :category, '%')))
              AND (:from     IS NULL OR r.date     >= :from)
              AND (:to       IS NULL OR r.date     <= :to)
            """)
    Page<FinancialRecord> findAllWithFilters(
            @Param("type")     TransactionType type,
            @Param("category") String category,
            @Param("from")     LocalDate from,
            @Param("to")       LocalDate to,
            Pageable pageable
    );

    // ── Aggregate queries for dashboard summaries ──────────────────────────────

    @Query("SELECT COALESCE(SUM(r.amount), 0) FROM FinancialRecord r WHERE r.deleted = false AND r.type = :type")
    BigDecimal sumByType(@Param("type") TransactionType type);

    @Query("""
            SELECT r.category, SUM(r.amount) FROM FinancialRecord r
            WHERE r.deleted = false AND r.type = :type
            GROUP BY r.category
            ORDER BY SUM(r.amount) DESC
            """)
    List<Object[]> sumGroupedByCategory(@Param("type") TransactionType type);

    @Query("""
            SELECT FUNCTION('YEAR', r.date), FUNCTION('MONTH', r.date), r.type, SUM(r.amount)
            FROM FinancialRecord r
            WHERE r.deleted = false AND r.date >= :since
            GROUP BY FUNCTION('YEAR', r.date), FUNCTION('MONTH', r.date), r.type
            ORDER BY FUNCTION('YEAR', r.date), FUNCTION('MONTH', r.date)
            """)
    List<Object[]> monthlyTrends(@Param("since") LocalDate since);

    @Query("""
            SELECT r FROM FinancialRecord r
            WHERE r.deleted = false
            ORDER BY r.createdAt DESC
            """)
    List<FinancialRecord> findRecentActivity(Pageable pageable);
}
