package com.trustflow.apimonitor.controller;

import com.trustflow.apimonitor.dto.threshold.ThresholdRequest;
import com.trustflow.apimonitor.dto.threshold.ThresholdResponse;
import com.trustflow.apimonitor.service.ThresholdService;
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
@RequestMapping("/api/thresholds")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Tag(name = "Thresholds", description = "Administrator risk thresholds and scoring weight configuration")
public class ThresholdController {

    private final ThresholdService thresholdService;

    @GetMapping
    @Operation(summary = "Get all risk threshold policies (ADMIN)")
    public ResponseEntity<List<ThresholdResponse>> getThresholds() {
        thresholdService.getActiveThresholdEntity();
        return ResponseEntity.ok(thresholdService.getAllThresholds());
    }

    @PostMapping
    @Operation(summary = "Create a new risk threshold policy (ADMIN)")
    public ResponseEntity<ThresholdResponse> createThreshold(@Valid @RequestBody ThresholdRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(thresholdService.createThreshold(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing risk threshold policy (ADMIN)")
    public ResponseEntity<ThresholdResponse> updateThreshold(
        @PathVariable Long id,
        @Valid @RequestBody ThresholdRequest request
    ) {
        return ResponseEntity.ok(thresholdService.updateThreshold(id, request));
    }
}
