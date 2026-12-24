package com.financemanager.dto;

import java.util.List;

/** Body of GET /api/transactions. */
public record TransactionListResponse(List<TransactionResponse> transactions) {
}
