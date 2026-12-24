package com.financemanager.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Body of PUT /api/transactions/{id}. Fields left out keep their current value.
 * There is no date here because the date cannot be changed; if one is sent it is ignored.
 */
public record TransactionUpdateRequest(
        @Positive(message = "Amount must be greater than zero")
        @Digits(integer = 12, fraction = 2, message = "Amount can have at most 12 digits and 2 decimal places")
        BigDecimal amount,

        String category,

        @Size(max = 255, message = "Description must be at most 255 characters")
        String description) {
}
