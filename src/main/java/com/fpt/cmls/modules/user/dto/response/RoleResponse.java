package com.fpt.cmls.modules.user.dto.response;

import com.fpt.cmls.modules.user.model.enums.UserRole;
import lombok.Builder;

@Builder
public record RoleResponse(Long id, UserRole code, String name) {
}
