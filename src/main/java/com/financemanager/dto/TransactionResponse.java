package com.financemanager.dto;

import com.financemanager.entity.CategoryType;
import com.financemanager.entity.Transaction;
import java.math.BigDecimal;
import java.time.LocalDate;

/** A transaction as returned by the API. */
public record TransactionResponse(Long id, BigDecimal amount, LocalDate date, String category,
                                  String description, CategoryType type) {

    /** Converts an entity to its API form. */
    public static TransactionResponse from(Transaction t) {
        return new TransactionResponse(t.getId(), t.getAmount(), t.getDate(), t.getCategory().getName(),
                t.getDescription(), t.getCategory().getType());
    }
}
