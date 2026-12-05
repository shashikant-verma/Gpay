package com.flowpay.exception;

import org.springframework.http.HttpStatus;

public class InvalidCredentialsException extends FlowPayException {

    public InvalidCredentialsException(String message) {
        super(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", message);
    }
}
