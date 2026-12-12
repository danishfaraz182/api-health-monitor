package com.trustflow.apimonitor.dto.metric;

import java.util.List;

public record MetricHistoryResponse(
    Long serviceId,
    String serviceName,
    String range,
    BaselineStatsDto baseline,
    List<MetricResponse> metrics
) {
}
