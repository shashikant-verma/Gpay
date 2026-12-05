package com.flowpay.exception;

import org.springframework.http.HttpStatus;

public class InvalidPinException extends FlowPayException {

    public InvalidPinException(String message) {
        super(HttpStatus.UNAUTHORIZED, "INVALID_PIN", message);
    }
}
