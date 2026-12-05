package com.flowpay.dto;

import java.time.Instant;

public record TransactionItemResponse(
    String transactionId,
    String senderHandle,
    String recipientHandle,
    String amount,
    String type,
    String description,
    Instant timestamp,
    String status,
    String referenceId
) {
}
