package com.trustflow.apimonitor.dto.user;

import com.trustflow.apimonitor.entity.Role;

import java.time.Instant;

public record UserDto(
    Long id,
    String fullName,
    String email,
    Role role,
    boolean active,
    Instant createdAt,
    Instant updatedAt
) {
}
