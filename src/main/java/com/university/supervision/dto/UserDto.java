package com.university.supervision.dto;

import java.time.LocalDateTime;
import java.util.List;

public record UserDto(
        Long id,
        String email,
        String fullName,
        String phone,
        boolean active,
        Long departmentId,
        String departmentCode,
        String departmentName,
        List<String> roles,
        LocalDateTime lastLoginAt,
        LocalDateTime createdAt
) {}
