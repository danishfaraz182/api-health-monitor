package com.trustflow.apimonitor.controller;

import com.trustflow.apimonitor.dto.user.UpdateUserRoleRequest;
import com.trustflow.apimonitor.dto.user.UpdateUserStatusRequest;
import com.trustflow.apimonitor.dto.user.UserDto;
import com.trustflow.apimonitor.security.UserPrincipal;
import com.trustflow.apimonitor.service.UserManagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Tag(name = "Users", description = "Administrator user role and access management")
public class UserController {

    private final UserManagementService userManagementService;

    @GetMapping
    @Operation(summary = "List all registered users (ADMIN)")
    public ResponseEntity<List<UserDto>> getUsers() {
        return ResponseEntity.ok(userManagementService.getAllUsers());
    }

    @PutMapping("/{id}/role")
    @Operation(summary = "Assign role to a user (ADMIN)")
    public ResponseEntity<UserDto> updateUserRole(
        @PathVariable Long id,
        @Valid @RequestBody UpdateUserRoleRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(userManagementService.updateUserRole(id, request.role(), principal.getId()));
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "Activate or deactivate a user account (ADMIN)")
    public ResponseEntity<UserDto> updateUserStatus(
        @PathVariable Long id,
        @Valid @RequestBody UpdateUserStatusRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(userManagementService.updateUserStatus(id, request.active(), principal.getId()));
    }
}
