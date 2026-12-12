package com.trustflow.apimonitor.controller;

import com.trustflow.apimonitor.dto.auth.AuthResponse;
import com.trustflow.apimonitor.dto.auth.LoginRequest;
import com.trustflow.apimonitor.dto.auth.RegisterRequest;
import com.trustflow.apimonitor.dto.auth.UserSummaryDto;
import com.trustflow.apimonitor.security.JwtService;
import com.trustflow.apimonitor.security.UserPrincipal;
import com.trustflow.apimonitor.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Registration, login, session info, and logout")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final String cookieName;
    private final boolean cookieSecure;

    public AuthController(
        AuthService authService,
        JwtService jwtService,
        @Value("${app.jwt.cookie-name:trustflow_auth_token}") String cookieName,
        @Value("${app.jwt.cookie-secure:false}") boolean cookieSecure
    ) {
        this.authService = authService;
        this.jwtService = jwtService;
        this.cookieName = cookieName;
        this.cookieSecure = cookieSecure;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new user account")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        UserSummaryDto created = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(new AuthResponse("Registration successful", created, null));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate user and issue HttpOnly JWT cookie (plus Bearer token when X-Include-Token=true)")
    public ResponseEntity<AuthResponse> login(
        @Valid @RequestBody LoginRequest request,
        @RequestHeader(value = "X-Include-Token", required = false, defaultValue = "false") boolean includeToken
    ) {
        AuthService.LoginResult result = authService.login(request);

        ResponseCookie cookie = ResponseCookie.from(cookieName, result.jwtToken())
            .httpOnly(true)
            .secure(cookieSecure)
            .path("/")
            .sameSite("Lax")
            .maxAge(Duration.ofMillis(jwtService.getExpirationMs()))
            .build();

        String exposedToken = includeToken ? result.jwtToken() : null;
        return ResponseEntity.ok()
            .header(HttpHeaders.SET_COOKIE, cookie.toString())
            .body(new AuthResponse("Login successful", result.user(), exposedToken));
    }

    @PostMapping("/logout")
    @Operation(summary = "Clear authentication cookie")
    public ResponseEntity<AuthResponse> logout() {
        ResponseCookie cleared = ResponseCookie.from(cookieName, "")
            .httpOnly(true)
            .secure(cookieSecure)
            .path("/")
            .sameSite("Lax")
            .maxAge(0)
            .build();

        return ResponseEntity.ok()
            .header(HttpHeaders.SET_COOKIE, cleared.toString())
            .body(new AuthResponse("Logged out successfully", null, null));
    }

    @GetMapping("/me")
    @Operation(summary = "Get currently authenticated user profile")
    public ResponseEntity<UserSummaryDto> currentUser(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(authService.getCurrentUser(principal.getId()));
    }
}
