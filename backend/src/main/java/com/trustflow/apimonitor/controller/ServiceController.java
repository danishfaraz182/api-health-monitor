package com.trustflow.apimonitor.controller;

import com.trustflow.apimonitor.dto.service.ServiceRequest;
import com.trustflow.apimonitor.dto.service.ServiceResponse;
import com.trustflow.apimonitor.entity.EnvironmentType;
import com.trustflow.apimonitor.entity.HealthStatus;
import com.trustflow.apimonitor.service.MonitoredServiceManager;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/services")
@RequiredArgsConstructor
@Tag(name = "Services", description = "Service registration, search, and lifecycle management")
public class ServiceController {

    private final MonitoredServiceManager serviceManager;

    @GetMapping
    @Operation(summary = "List and filter monitored services")
    public ResponseEntity<List<ServiceResponse>> getServices(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) EnvironmentType environment,
        @RequestParam(required = false) HealthStatus status
    ) {
        return ResponseEntity.ok(serviceManager.searchServices(search, environment, status));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Register a new monitored service (ADMIN)")
    public ResponseEntity<ServiceResponse> createService(@Valid @RequestBody ServiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(serviceManager.createService(request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a monitored service by ID")
    public ResponseEntity<ServiceResponse> getService(@PathVariable Long id) {
        return ResponseEntity.ok(serviceManager.getServiceById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update a monitored service (ADMIN)")
    public ResponseEntity<ServiceResponse> updateService(
        @PathVariable Long id,
        @Valid @RequestBody ServiceRequest request
    ) {
        return ResponseEntity.ok(serviceManager.updateService(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete a monitored service (ADMIN)")
    public ResponseEntity<Void> deleteService(@PathVariable Long id) {
        serviceManager.deleteService(id);
        return ResponseEntity.noContent().build();
    }
}
