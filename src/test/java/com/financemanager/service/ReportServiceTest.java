package com.financemanager.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.financemanager.dto.CategoryTotal;
import com.financemanager.dto.MonthlyReportResponse;
import com.financemanager.dto.YearlyReportResponse;
import com.financemanager.entity.CategoryType;
import com.financemanager.repository.TransactionRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private TransactionRepository transactions;
    @InjectMocks
    private ReportService service;

    @Test
    void monthlyCoversWholeMonthIncludingLeapDay() {
        when(transactions.sumByCategory(1L, LocalDate.of(2024, 2, 1), LocalDate.of(2024, 2, 29)))
                .thenReturn(List.of(
                        new CategoryTotal("Food", CategoryType.EXPENSE, new BigDecimal("400.00")),
                        new CategoryTotal("Salary", CategoryType.INCOME, new BigDecimal("3000.00"))));

        MonthlyReportResponse report = service.monthly(1L, 2024, 2);

        assertThat(report.totalIncome()).containsOnlyKeys("Salary");
        assertThat(report.totalExpenses()).containsOnlyKeys("Food");
        assertThat(report.netSavings()).isEqualByComparingTo("2600");
    }

    @Test
    void yearlyWithoutTransactionsIsZero() {
        when(transactions.sumByCategory(1L, LocalDate.of(2023, 1, 1), LocalDate.of(2023, 12, 31)))
                .thenReturn(List.of());

        YearlyReportResponse report = service.yearly(1L, 2023);

        assertThat(report.totalIncome()).isEmpty();
        assertThat(report.totalExpenses()).isEmpty();
        assertThat(report.netSavings()).isEqualTo(BigDecimal.ZERO);
    }
}
