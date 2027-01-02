package com.fpt.cmls.modules.user.dto;

import com.fpt.cmls.modules.fleet.model.entity.Driver;
import com.fpt.cmls.modules.user.model.entity.User;
import com.fpt.cmls.modules.user.model.enums.UserRole;
import com.fpt.cmls.modules.user.model.enums.UserStatus;

import java.time.Instant;

public record UserDetailResponse(
        Long id,
        String username,
        String email,
        String fullName,
        String phone,
        String avatarUrl,
        UserRole role,
        UserStatus status,
        Instant lastLoginAt,
        Long createdById,
        String createdByName,
        Long updatedById,
        String updatedByName,
        Instant createdAt,
        Instant updatedAt,
        DriverSummaryResponse driverProfile
) {
    public static UserDetailResponse from(User user, Driver driver) {
        User createdBy = user.getCreatedBy();
        User updatedBy = user.getUpdatedBy();
        return new UserDetailResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getAvatarUrl(),
                user.getRole().getCode(),
                user.getStatus(),
                user.getLastLoginAt(),
                createdBy != null ? createdBy.getId() : null,
                createdBy != null ? createdBy.getFullName() : null,
                updatedBy != null ? updatedBy.getId() : null,
                updatedBy != null ? updatedBy.getFullName() : null,
                user.getCreatedAt(),
                user.getUpdatedAt(),
                DriverSummaryResponse.from(driver)
        );
    }
}
