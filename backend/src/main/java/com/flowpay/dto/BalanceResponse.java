package com.flowpay.dto;

import java.time.Instant;

public record BalanceResponse(
    Long id,
    String handle,
    String balance,
    Instant lastUpdated
) {
}
