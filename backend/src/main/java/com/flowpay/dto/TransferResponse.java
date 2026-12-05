package com.flowpay.dto;

import java.time.Instant;

public record TransferResponse(
    String transactionId,
    PartyBalance sender,
    PartyBalance recipient,
    String amount,
    String description,
    Instant timestamp,
    String status,
    String disclaimer
) {
    public record PartyBalance(
        String handle,
        String balanceAfter
    ) {
    }
}
