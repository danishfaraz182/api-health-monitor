package com.trustflow.apimonitor.controller;

import com.trustflow.apimonitor.dto.incident.IncidentResponse;
import com.trustflow.apimonitor.dto.incident.IncidentStatusUpdateRequest;
import com.trustflow.apimonitor.entity.IncidentSeverity;
import com.trustflow.apimonitor.entity.IncidentStatus;
import com.trustflow.apimonitor.service.IncidentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/incidents")
@RequiredArgsConstructor
@Tag(name = "Incidents", description = "Automated incident tracking, diagnostics, and workflow updates")
public class IncidentController {

    private final IncidentService incidentService;

    @GetMapping
    @Operation(summary = "List incidents with optional severity, status, and service filters")
    public ResponseEntity<List<IncidentResponse>> getIncidents(
        @RequestParam(required = false) IncidentSeverity severity,
        @RequestParam(required = false) IncidentStatus status,
        @RequestParam(required = false) Long serviceId
    ) {
        return ResponseEntity.ok(incidentService.getIncidents(severity, status, serviceId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get incident details including root-cause evidence and recommendations")
    public ResponseEntity<IncidentResponse> getIncident(@PathVariable Long id) {
        return ResponseEntity.ok(incidentService.getIncidentById(id));
    }

    @GetMapping("/service/{serviceId}")
    @Operation(summary = "Get incidents for a specific monitored service")
    public ResponseEntity<List<IncidentResponse>> getIncidentsByService(@PathVariable Long serviceId) {
        return ResponseEntity.ok(incidentService.getIncidentsByService(serviceId));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update incident status (ADMIN)")
    public ResponseEntity<IncidentResponse> updateStatus(
        @PathVariable Long id,
        @Valid @RequestBody IncidentStatusUpdateRequest request
    ) {
        return ResponseEntity.ok(incidentService.updateIncidentStatus(id, request));
    }
}
