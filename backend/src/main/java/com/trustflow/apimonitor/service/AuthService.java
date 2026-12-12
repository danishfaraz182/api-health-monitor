package com.trustflow.apimonitor.service;

import com.trustflow.apimonitor.dto.auth.LoginRequest;
import com.trustflow.apimonitor.dto.auth.RegisterRequest;
import com.trustflow.apimonitor.dto.auth.UserSummaryDto;
import com.trustflow.apimonitor.entity.Role;
import com.trustflow.apimonitor.entity.User;
import com.trustflow.apimonitor.exception.DuplicateResourceException;
import com.trustflow.apimonitor.exception.ResourceNotFoundException;
import com.trustflow.apimonitor.repository.UserRepository;
import com.trustflow.apimonitor.security.JwtService;
import com.trustflow.apimonitor.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public record LoginResult(UserSummaryDto user, String jwtToken) {
    }

    @Transactional
    public UserSummaryDto register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email already exists");
        }

        User user = User.builder()
            .fullName(request.fullName().trim())
            .email(normalizedEmail)
            .passwordHash(passwordEncoder.encode(request.password()))
            .role(Role.USER)
            .active(true)
            .build();

        User saved = userRepository.save(user);
        return toUserSummary(saved);
    }

    public LoginResult login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.email().trim().toLowerCase(), request.password())
        );

        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        String token = jwtService.generateToken(principal);
        UserSummaryDto summary = new UserSummaryDto(
            principal.getId(),
            principal.getFullName(),
            principal.getEmail(),
            principal.getRole(),
            principal.isActive()
        );
        return new LoginResult(summary, token);
    }

    @Transactional(readOnly = true)
    public UserSummaryDto getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return toUserSummary(user);
    }

    private UserSummaryDto toUserSummary(User user) {
        return new UserSummaryDto(
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getRole(),
            user.isActive()
        );
    }
}
