package com.flowpay.exception;

import org.springframework.http.HttpStatus;

public class PhoneAlreadyRegisteredException extends FlowPayException {

    public PhoneAlreadyRegisteredException(String message) {
        super(HttpStatus.CONFLICT, "PHONE_ALREADY_REGISTERED", message);
    }
}
