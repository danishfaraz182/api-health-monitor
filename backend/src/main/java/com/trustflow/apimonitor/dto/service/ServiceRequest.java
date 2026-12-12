package com.trustflow.apimonitor.dto.service;

import com.trustflow.apimonitor.entity.EnvironmentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ServiceRequest(
    @NotBlank(message = "Service name is required")
    @Size(min = 2, max = 120, message = "Service name must be between 2 and 120 characters")
    String name,

    @NotBlank(message = "Service URL is required")
    @Size(max = 500, message = "Service URL cannot exceed 500 characters")
    @Pattern(regexp = "^https?://.+", message = "Service URL must start with http:// or https://")
    String serviceUrl,

    @NotNull(message = "Environment is required")
    EnvironmentType environment,

    @Size(max = 500, message = "Description cannot exceed 500 characters")
    String description
) {
}
