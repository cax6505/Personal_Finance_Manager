package com.financemanager.dto;

import java.math.BigDecimal;
import java.util.Map;

/** Totals per category for one month. */
public record MonthlyReportResponse(int month, int year, Map<String, BigDecimal> totalIncome,
                                    Map<String, BigDecimal> totalExpenses, BigDecimal netSavings) {
}
