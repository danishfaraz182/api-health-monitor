package com.trustflow.apimonitor.dto.metric;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record MetricIngestionRequest(
    @NotNull(message = "Response time is required")
    @DecimalMin(value = "0.0", message = "Response time cannot be negative")
    @DecimalMax(value = "120000.0", message = "Response time cannot exceed 120000 ms")
    Double responseTimeMs,

    @NotNull(message = "Database connection usage is required")
    @DecimalMin(value = "0.0", message = "DB connection usage must be between 0 and 100")
    @DecimalMax(value = "100.0", message = "DB connection usage must be between 0 and 100")
    Double dbConnectionUsagePct,

    @NotNull(message = "Timeout rate is required")
    @DecimalMin(value = "0.0", message = "Timeout rate must be between 0 and 100")
    @DecimalMax(value = "100.0", message = "Timeout rate must be between 0 and 100")
    Double timeoutRatePct,

    @NotNull(message = "Failure rate is required")
    @DecimalMin(value = "0.0", message = "Failure rate must be between 0 and 100")
    @DecimalMax(value = "100.0", message = "Failure rate must be between 0 and 100")
    Double failureRatePct,

    @Min(value = 0, message = "Request count cannot be negative")
    Long requestCount,

    Boolean simulated,

    Instant recordedAt
) {
}
