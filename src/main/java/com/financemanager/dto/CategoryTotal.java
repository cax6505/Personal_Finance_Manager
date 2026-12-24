package com.financemanager.dto;

import com.financemanager.entity.CategoryType;
import java.math.BigDecimal;
import java.util.List;

/** Sum of the transactions in one category over some period. */
public record CategoryTotal(String name, CategoryType type, BigDecimal total) {

    /** Income minus expenses over all the given totals. */
    public static BigDecimal net(List<CategoryTotal> totals) {
        return totals.stream()
                .map(t -> t.type() == CategoryType.INCOME ? t.total() : t.total().negate())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
