package com.flowpay.dto;

import java.time.Instant;

public record AuthUserResponse(
    Long id,
    String handle,
    String name,
    String balance,
    String jwtToken,
    Instant createdAt,
    Instant signedInAt
) {
}
