package com.flowpay.exception;

import org.springframework.http.HttpStatus;

public class UserNotFoundException extends FlowPayException {

    public UserNotFoundException(String errorCode, String message) {
        super(HttpStatus.NOT_FOUND, errorCode, message);
    }
}
