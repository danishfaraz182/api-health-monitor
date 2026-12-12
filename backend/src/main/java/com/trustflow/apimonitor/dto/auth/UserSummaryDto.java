package com.trustflow.apimonitor.dto.auth;

import com.trustflow.apimonitor.entity.Role;

public record UserSummaryDto(
    Long id,
    String fullName,
    String email,
    Role role,
    boolean active
) {
}
