package com.flowpay.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequest(
    @NotBlank(message = "Name is required")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    @Pattern(regexp = "^[a-zA-Z0-9 ]+$", message = "Name must be alphanumeric and spaces only")
    String name,

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^\\+[0-9]{10,19}$", message = "Phone number must start with + and contain 10-19 digits")
    String phoneNumber,

    @NotBlank(message = "PIN is required")
    @Pattern(regexp = "^[0-9]{4}$", message = "PIN must be exactly 4 digits")
    String pin
) {
}
