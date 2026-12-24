package com.financemanager.controller;

import com.financemanager.config.AuthenticatedUser;
import com.financemanager.dto.MonthlyReportResponse;
import com.financemanager.dto.YearlyReportResponse;
import com.financemanager.service.ReportService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Report endpoints. */
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private static final String YEAR_MESSAGE = "Year must be between 1 and 9999";
    private static final String MONTH_MESSAGE = "Month must be between 1 and 12";

    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    /** Report for one month. */
    @GetMapping("/monthly/{year}/{month}")
    public MonthlyReportResponse monthly(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable @Min(value = 1, message = YEAR_MESSAGE) @Max(value = 9999, message = YEAR_MESSAGE) int year,
            @PathVariable @Min(value = 1, message = MONTH_MESSAGE) @Max(value = 12, message = MONTH_MESSAGE) int month) {
        return service.monthly(user.id(), year, month);
    }

    /** Report for one year. */
    @GetMapping("/yearly/{year}")
    public YearlyReportResponse yearly(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable @Min(value = 1, message = YEAR_MESSAGE) @Max(value = 9999, message = YEAR_MESSAGE) int year) {
        return service.yearly(user.id(), year);
    }
}
