package com.trustflow.apimonitor.controller;

import com.trustflow.apimonitor.dto.risk.RiskAssessmentDto;
import com.trustflow.apimonitor.dto.risk.RiskOverviewDto;
import com.trustflow.apimonitor.service.RiskAnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/risk")
@RequiredArgsConstructor
@Tag(name = "Risk Analytics", description = "Rule-based risk evaluation and aggregate risk trends")
public class RiskController {

    private final RiskAnalyticsService riskAnalyticsService;

    @GetMapping("/{serviceId}")
    @Operation(summary = "Get current risk assessment for a service")
    public ResponseEntity<RiskAssessmentDto> getServiceRisk(@PathVariable Long serviceId) {
        return ResponseEntity.ok(riskAnalyticsService.getServiceRisk(serviceId));
    }

    @GetMapping("/overview")
    @Operation(summary = "Get global risk distribution, trends, and rule frequency")
    public ResponseEntity<RiskOverviewDto> getRiskOverview() {
        return ResponseEntity.ok(riskAnalyticsService.getRiskOverview());
    }
}
