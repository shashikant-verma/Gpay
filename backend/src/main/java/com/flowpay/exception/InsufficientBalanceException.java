package com.flowpay.exception;

import org.springframework.http.HttpStatus;

import java.math.BigDecimal;

public class InsufficientBalanceException extends FlowPayException {

    private final BigDecimal currentBalance;

    public InsufficientBalanceException(String message, BigDecimal currentBalance) {
        super(HttpStatus.BAD_REQUEST, "INSUFFICIENT_BALANCE", message);
        this.currentBalance = currentBalance;
    }

    public BigDecimal getCurrentBalance() {
        return currentBalance;
    }
}
