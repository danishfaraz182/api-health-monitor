package com.trustflow.apimonitor.dto.incident;

import com.trustflow.apimonitor.entity.IncidentStatus;
import jakarta.validation.constraints.NotNull;

public record IncidentStatusUpdateRequest(
    @NotNull(message = "Incident status is required")
    IncidentStatus status
) {
}
