package com.flowpay.dto;

public record UserSummaryResponse(
    Long id,
    String handle,
    String name,
    String balance
) {
}
