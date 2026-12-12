package com.trustflow.apimonitor.dto.auth;

public record AuthResponse(
    String message,
    UserSummaryDto user,
    String token
) {
}
