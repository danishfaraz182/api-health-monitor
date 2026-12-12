package com.trustflow.apimonitor.controller;

import com.trustflow.apimonitor.dto.metric.MetricHistoryResponse;
import com.trustflow.apimonitor.dto.metric.MetricIngestionRequest;
import com.trustflow.apimonitor.dto.metric.MetricResponse;
import com.trustflow.apimonitor.service.MetricsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/metrics")
@RequiredArgsConstructor
@Tag(name = "Metrics", description = "Service metrics ingestion and historical telemetry")
public class MetricsController {

    private final MetricsService metricsService;

    @PostMapping("/{serviceId}")
    @Operation(summary = "Ingest health metrics for a monitored service")
    public ResponseEntity<MetricResponse> ingestMetric(
        @PathVariable Long serviceId,
        @Valid @RequestBody MetricIngestionRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(metricsService.ingestMetric(serviceId, request));
    }

    @GetMapping("/{serviceId}")
    @Operation(summary = "Get recent metrics for a service")
    public ResponseEntity<List<MetricResponse>> getLatestMetrics(@PathVariable Long serviceId) {
        return ResponseEntity.ok(metricsService.getLatestMetrics(serviceId));
    }

    @GetMapping("/{serviceId}/history")
    @Operation(summary = "Get historical metrics and baseline stats by range (1h, 24h, 7d, 30d)")
    public ResponseEntity<MetricHistoryResponse> getMetricHistory(
        @PathVariable Long serviceId,
        @RequestParam(defaultValue = "24h") String range
    ) {
        return ResponseEntity.ok(metricsService.getMetricHistory(serviceId, range));
    }
}
