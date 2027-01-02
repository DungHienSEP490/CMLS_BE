package com.fpt.cmls.modules.user.dto;

import com.fpt.cmls.modules.user.model.enums.UserRole;
import com.fpt.cmls.modules.user.model.enums.UserStatus;
import lombok.Builder;

import java.util.Set;

@Builder
public record UserAccess(
        Long userId,
        String username,
        String fullName,
        UserRole role,
        UserStatus status,
        Set<String> permissionCodes
) {

    public UserAccess {
        permissionCodes = Set.copyOf(permissionCodes);
    }
}
