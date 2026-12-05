package com.flowpay.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record SigninRequest(
    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^\\+[0-9]{10,19}$", message = "Phone number must start with + and contain 10-19 digits")
    String phoneNumber,

    @NotBlank(message = "PIN is required")
    @Pattern(regexp = "^[0-9]{4}$", message = "PIN must be exactly 4 digits")
    String pin,

    String fcmToken
) {
}
