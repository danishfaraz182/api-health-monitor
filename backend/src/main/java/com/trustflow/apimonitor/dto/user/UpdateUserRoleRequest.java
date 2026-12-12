package com.trustflow.apimonitor.dto.user;

import com.trustflow.apimonitor.entity.Role;
import jakarta.validation.constraints.NotNull;

public record UpdateUserRoleRequest(
    @NotNull(message = "Role is required")
    Role role
) {
}
