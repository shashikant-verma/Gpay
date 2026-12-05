package com.flowpay.exception;

import org.springframework.http.HttpStatus;

public class TransactionNotFoundException extends FlowPayException {

    public TransactionNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, "TRANSACTION_NOT_FOUND", message);
    }
}
