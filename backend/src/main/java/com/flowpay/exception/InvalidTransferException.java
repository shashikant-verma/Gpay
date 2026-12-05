package com.flowpay.exception;

import org.springframework.http.HttpStatus;

public class InvalidTransferException extends FlowPayException {

    public InvalidTransferException(String message) {
        super(HttpStatus.BAD_REQUEST, "BAD_REQUEST", message);
    }
}
