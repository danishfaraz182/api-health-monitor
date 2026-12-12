package com.trustflow.apimonitor.dto.threshold;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ThresholdRequest(
    @NotBlank(message = "Configuration name is required")
    @Size(min = 2, max = 100, message = "Configuration name must be between 2 and 100 characters")
    String configName,

    @NotNull(message = "Max response time is required")
    @DecimalMin(value = "50.0", message = "Max response time must be at least 50 ms")
    @DecimalMax(value = "30000.0", message = "Max response time cannot exceed 30000 ms")
    Double maxResponseTimeMs,

    @NotNull(message = "Max DB connection usage is required")
    @DecimalMin(value = "10.0", message = "Max DB connection usage must be at least 10%")
    @DecimalMax(value = "100.0", message = "Max DB connection usage cannot exceed 100%")
    Double maxDbConnectionUsagePct,

    @NotNull(message = "Max timeout rate is required")
    @DecimalMin(value = "0.1", message = "Max timeout rate must be at least 0.1%")
    @DecimalMax(value = "100.0", message = "Max timeout rate cannot exceed 100%")
    Double maxTimeoutRatePct,

    @NotNull(message = "Max failure rate is required")
    @DecimalMin(value = "0.1", message = "Max failure rate must be at least 0.1%")
    @DecimalMax(value = "100.0", message = "Max failure rate cannot exceed 100%")
    Double maxFailureRatePct,

    @NotNull(message = "Response time weight is required")
    @Min(value = 0, message = "Weight must be at least 0")
    @Max(value = 100, message = "Weight cannot exceed 100")
    Integer weightResponseTime,

    @NotNull(message = "DB connection weight is required")
    @Min(value = 0, message = "Weight must be at least 0")
    @Max(value = 100, message = "Weight cannot exceed 100")
    Integer weightDbConnection,

    @NotNull(message = "Timeout rate weight is required")
    @Min(value = 0, message = "Weight must be at least 0")
    @Max(value = 100, message = "Weight cannot exceed 100")
    Integer weightTimeoutRate,

    @NotNull(message = "Failure rate weight is required")
    @Min(value = 0, message = "Weight must be at least 0")
    @Max(value = 100, message = "Weight cannot exceed 100")
    Integer weightFailureRate,

    @NotNull(message = "Incident risk threshold is required")
    @Min(value = 10, message = "Incident risk threshold must be at least 10")
    @Max(value = 100, message = "Incident risk threshold cannot exceed 100")
    Integer incidentRiskThreshold,

    @NotNull(message = "Critical risk threshold is required")
    @Min(value = 20, message = "Critical risk threshold must be at least 20")
    @Max(value = 100, message = "Critical risk threshold cannot exceed 100")
    Integer criticalRiskThreshold,

    Boolean active
) {
}
