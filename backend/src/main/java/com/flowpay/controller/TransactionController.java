package com.flowpay.controller;

import com.flowpay.dto.ApiResponse;
import com.flowpay.dto.TransactionDetailResponse;
import com.flowpay.dto.TransactionHistoryResponse;
import com.flowpay.dto.TransferRequest;
import com.flowpay.dto.TransferResponse;
import com.flowpay.entity.TransactionStatus;
import com.flowpay.security.FlowPayUserPrincipal;
import com.flowpay.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping("/transfer")
    public ResponseEntity<ApiResponse<TransferResponse>> transfer(
            @AuthenticationPrincipal FlowPayUserPrincipal principal,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody TransferRequest request
    ) {
        TransactionService.TransferExecutionResult result =
                transactionService.transferFunds(principal.userId(), request, idempotencyKey);

        if (result.cached()) {
            return ResponseEntity.ok(
                    ApiResponse.ok(result.response(), "Payment already processed (cached response).")
            );
        }

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(result.response(), "Payment transferred successfully."));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<TransactionHistoryResponse>> getHistory(
            @AuthenticationPrincipal FlowPayUserPrincipal principal,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(defaultValue = "0") int offset,
            @RequestParam(required = false) TransactionStatus status
    ) {
        TransactionHistoryResponse data =
                transactionService.getTransactionHistory(principal.userId(), limit, offset, status);
        return ResponseEntity.ok(ApiResponse.ok(data));
    }

    @GetMapping("/{referenceId}")
    public ResponseEntity<ApiResponse<TransactionDetailResponse>> getByReferenceId(
            @AuthenticationPrincipal FlowPayUserPrincipal principal,
            @PathVariable String referenceId
    ) {
        TransactionDetailResponse data =
                transactionService.getTransactionByReferenceId(principal.userId(), referenceId);
        return ResponseEntity.ok(ApiResponse.ok(data));
    }
}
