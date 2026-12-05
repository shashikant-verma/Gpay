package com.flowpay.dto;

import java.time.Instant;

public record TransactionDetailResponse(
    String transactionId,
    String referenceId,
    String senderHandle,
    String recipientHandle,
    String amount,
    String type,
    String description,
    String status,
    String senderBalanceBefore,
    String senderBalanceAfter,
    String recipientBalanceBefore,
    String recipientBalanceAfter,
    String disclaimer,
    Instant timestamp
) {
}
