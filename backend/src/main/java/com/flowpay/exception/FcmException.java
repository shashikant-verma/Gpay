package com.flowpay.exception;

import org.springframework.http.HttpStatus;

public class FcmException extends FlowPayException {

    public FcmException(String message) {
        super(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE", message);
    }

    public FcmException(String message, Throwable cause) {
        super(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE", message);
        initCause(cause);
    }
}
