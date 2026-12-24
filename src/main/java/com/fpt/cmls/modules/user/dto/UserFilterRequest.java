package com.fpt.cmls.modules.user.dto;

import com.fpt.cmls.modules.user.model.enums.UserRole;
import com.fpt.cmls.modules.user.model.enums.UserStatus;

public record UserFilterRequest(
        String keyword,
        UserRole role,
        UserStatus status
) {
}
