package com.trustflow.apimonitor.service;

import com.trustflow.apimonitor.dto.user.UserDto;
import com.trustflow.apimonitor.entity.Role;
import com.trustflow.apimonitor.entity.User;
import com.trustflow.apimonitor.exception.BadRequestException;
import com.trustflow.apimonitor.exception.ResourceNotFoundException;
import com.trustflow.apimonitor.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserManagementService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<UserDto> getAllUsers() {
        return userRepository.findAll()
            .stream()
            .map(this::toDto)
            .toList();
    }

    @Transactional
    public UserDto updateUserRole(Long targetUserId, Role newRole, Long actorUserId) {
        if (targetUserId.equals(actorUserId)) {
            throw new BadRequestException("Administrators cannot change their own role");
        }
        User user = userRepository.findById(targetUserId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + targetUserId));
        user.setRole(newRole);
        return toDto(userRepository.save(user));
    }

    @Transactional
    public UserDto updateUserStatus(Long targetUserId, boolean active, Long actorUserId) {
        if (targetUserId.equals(actorUserId)) {
            throw new BadRequestException("Administrators cannot deactivate or modify their own active status");
        }
        User user = userRepository.findById(targetUserId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + targetUserId));
        user.setActive(active);
        return toDto(userRepository.save(user));
    }

    private UserDto toDto(User user) {
        return new UserDto(
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getRole(),
            user.isActive(),
            user.getCreatedAt(),
            user.getUpdatedAt()
        );
    }
}
