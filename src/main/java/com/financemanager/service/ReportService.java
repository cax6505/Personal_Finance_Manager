package com.financemanager.service;

import com.financemanager.dto.CategoryTotal;
import com.financemanager.dto.MonthlyReportResponse;
import com.financemanager.dto.YearlyReportResponse;
import com.financemanager.entity.CategoryType;
import com.financemanager.repository.TransactionRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Builds monthly and yearly reports. */
@Service
@Transactional(readOnly = true)
public class ReportService {

    private final TransactionRepository transactions;

    public ReportService(TransactionRepository transactions) {
        this.transactions = transactions;
    }

    /** Totals per category for one month. */
    public MonthlyReportResponse monthly(Long userId, int year, int month) {
        YearMonth period = YearMonth.of(year, month);
        List<CategoryTotal> totals = transactions.sumByCategory(userId, period.atDay(1), period.atEndOfMonth());
        return new MonthlyReportResponse(month, year, only(CategoryType.INCOME, totals),
                only(CategoryType.EXPENSE, totals), CategoryTotal.net(totals));
    }

    /** Totals per category for one year. */
    public YearlyReportResponse yearly(Long userId, int year) {
        List<CategoryTotal> totals = transactions.sumByCategory(
                userId, LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
        return new YearlyReportResponse(year, only(CategoryType.INCOME, totals),
                only(CategoryType.EXPENSE, totals), CategoryTotal.net(totals));
    }

    private static Map<String, BigDecimal> only(CategoryType type, List<CategoryTotal> totals) {
        Map<String, BigDecimal> result = new LinkedHashMap<>();
        for (CategoryTotal total : totals) {
            if (total.type() == type) {
                result.put(total.name(), total.total());
            }
        }
        return result;
    }
}
