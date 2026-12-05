package com.flowpay.dto;

import java.util.List;

public record TransactionHistoryResponse(
    List<TransactionItemResponse> transactions,
    Pagination pagination
) {
    public record Pagination(
        long total,
        int limit,
        int offset,
        boolean hasMore
    ) {
    }
}
