package com.financemanager.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Body of POST /api/goals. The start date defaults to today. */
public record GoalRequest(
        @NotBlank(message = "Goal name is required")
        @Size(max = 100, message = "Goal name must be at most 100 characters")
        String goalName,

        @NotNull(message = "Target amount is required")
        @Positive(message = "Target amount must be greater than zero")
        @Digits(integer = 12, fraction = 2, message = "Target amount can have at most 12 digits and 2 decimal places")
        BigDecimal targetAmount,

        @NotNull(message = "Target date is required")
        LocalDate targetDate,

        LocalDate startDate) {
}
