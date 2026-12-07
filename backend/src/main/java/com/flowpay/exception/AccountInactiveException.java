package com.flowpay.exception;

import org.springframework.http.HttpStatus;

public class AccountInactiveException extends FlowPayException {

    public AccountInactiveException(String message) {
        super(HttpStatus.FORBIDDEN, "ACCOUNT_INACTIVE", message);
    }
}
