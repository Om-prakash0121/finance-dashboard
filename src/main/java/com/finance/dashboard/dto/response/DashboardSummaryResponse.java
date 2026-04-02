package com.finance.dashboard.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class DashboardSummaryResponse {

    private BigDecimal totalIncome;
    private BigDecimal totalExpenses;
    private BigDecimal netBalance;

    /** Category → amount for INCOME records */
    private Map<String, BigDecimal> incomeByCategory;

    /** Category → amount for EXPENSE records */
    private Map<String, BigDecimal> expenseByCategory;

    /** Last N transactions */
    private List<FinancialRecordResponse> recentActivity;

    /** Month-by-month breakdown */
    private List<MonthlyTrend> monthlyTrends;

    @Data
    @Builder
    public static class MonthlyTrend {
        private int year;
        private int month;
        private BigDecimal income;
        private BigDecimal expenses;
        private BigDecimal net;
    }
}
