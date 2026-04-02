package com.finance.dashboard.service.impl;

import com.finance.dashboard.dto.response.DashboardSummaryResponse;
import com.finance.dashboard.dto.response.FinancialRecordResponse;
import com.finance.dashboard.enums.TransactionType;
import com.finance.dashboard.repository.FinancialRecordRepository;
import com.finance.dashboard.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    private final FinancialRecordRepository recordRepository;

    @Override
    public DashboardSummaryResponse getSummary() {
        BigDecimal totalIncome   = recordRepository.sumByType(TransactionType.INCOME);
        BigDecimal totalExpenses = recordRepository.sumByType(TransactionType.EXPENSE);
        BigDecimal netBalance    = totalIncome.subtract(totalExpenses);

        Map<String, BigDecimal> incomeByCategory  = buildCategoryMap(TransactionType.INCOME);
        Map<String, BigDecimal> expenseByCategory = buildCategoryMap(TransactionType.EXPENSE);

        List<FinancialRecordResponse> recentActivity = recordRepository
                .findRecentActivity(PageRequest.of(0, 10))
                .stream()
                .map(FinancialRecordResponse::from)
                .collect(Collectors.toList());

        List<DashboardSummaryResponse.MonthlyTrend> monthlyTrends = buildMonthlyTrends();

        return DashboardSummaryResponse.builder()
                .totalIncome(totalIncome)
                .totalExpenses(totalExpenses)
                .netBalance(netBalance)
                .incomeByCategory(incomeByCategory)
                .expenseByCategory(expenseByCategory)
                .recentActivity(recentActivity)
                .monthlyTrends(monthlyTrends)
                .build();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Map<String, BigDecimal> buildCategoryMap(TransactionType type) {
        List<Object[]> rows = recordRepository.sumGroupedByCategory(type);
        Map<String, BigDecimal> map = new LinkedHashMap<>();
        for (Object[] row : rows) {
            map.put((String) row[0], (BigDecimal) row[1]);
        }
        return map;
    }

    private List<DashboardSummaryResponse.MonthlyTrend> buildMonthlyTrends() {
        // Pull the last 6 months of data
        LocalDate since = LocalDate.now().minusMonths(6).withDayOfMonth(1);
        List<Object[]> rows = recordRepository.monthlyTrends(since);

        // Group by year+month, then split income vs expense
        Map<String, DashboardSummaryResponse.MonthlyTrend> trendMap = new LinkedHashMap<>();

        for (Object[] row : rows) {
            int year  = ((Number) row[0]).intValue();
            int month = ((Number) row[1]).intValue();
            TransactionType type   = TransactionType.valueOf(row[2].toString());
            BigDecimal amount = (BigDecimal) row[3];

            String key = year + "-" + String.format("%02d", month);
            trendMap.computeIfAbsent(key, k -> DashboardSummaryResponse.MonthlyTrend.builder()
                    .year(year).month(month)
                    .income(BigDecimal.ZERO)
                    .expenses(BigDecimal.ZERO)
                    .net(BigDecimal.ZERO)
                    .build());

            DashboardSummaryResponse.MonthlyTrend trend = trendMap.get(key);
            if (type == TransactionType.INCOME) {
                trend.setIncome(trend.getIncome().add(amount));
            } else {
                trend.setExpenses(trend.getExpenses().add(amount));
            }
            trend.setNet(trend.getIncome().subtract(trend.getExpenses()));
        }

        return new ArrayList<>(trendMap.values());
    }
}
