package com.fpt.cmls.modules.user.dto.response;

import lombok.Builder;

@Builder
public record PermissionResponse(Long id, String code, String description) {
}
