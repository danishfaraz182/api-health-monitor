package com.trustflow.apimonitor.controller;

import com.trustflow.apimonitor.dto.dashboard.DashboardOverviewDto;
import com.trustflow.apimonitor.dto.incident.IncidentResponse;
import com.trustflow.apimonitor.dto.service.ServiceResponse;
import com.trustflow.apimonitor.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "Main monitoring dashboard overview and summary feeds")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/overview")
    @Operation(summary = "Get global system health summary, trends, and risk distribution")
    public ResponseEntity<DashboardOverviewDto> getOverview() {
        return ResponseEntity.ok(dashboardService.getOverview());
    }

    @GetMapping("/services")
    @Operation(summary = "Get all services sorted by risk score for dashboard table")
    public ResponseEntity<List<ServiceResponse>> getServices() {
        return ResponseEntity.ok(dashboardService.getDashboardServices());
    }

    @GetMapping("/recent-incidents")
    @Operation(summary = "Get recent incidents for dashboard feed")
    public ResponseEntity<List<IncidentResponse>> getRecentIncidents() {
        return ResponseEntity.ok(dashboardService.getRecentIncidents());
    }
}
