package com.financemanager.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Body of PUT /api/goals/{id}. Fields left out keep their current value. */
public record GoalUpdateRequest(
        @Positive(message = "Target amount must be greater than zero")
        @Digits(integer = 12, fraction = 2, message = "Target amount can have at most 12 digits and 2 decimal places")
        BigDecimal targetAmount,

        LocalDate targetDate) {
}
