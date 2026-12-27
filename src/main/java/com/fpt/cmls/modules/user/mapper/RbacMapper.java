package com.fpt.cmls.modules.user.mapper;

import com.fpt.cmls.modules.user.dto.response.PermissionResponse;
import com.fpt.cmls.modules.user.dto.response.RoleResponse;
import com.fpt.cmls.modules.user.model.entity.Permission;
import com.fpt.cmls.modules.user.model.entity.Role;

public final class RbacMapper {

    private RbacMapper() {
    }

    public static RoleResponse toRoleResponse(Role role) {
        return RoleResponse.builder()
                .id(role.getId())
                .code(role.getCode())
                .name(role.getName())
                .build();
    }

    public static PermissionResponse toPermissionResponse(Permission permission) {
        return PermissionResponse.builder()
                .id(permission.getId())
                .code(permission.getCode())
                .description(permission.getDescription())
                .build();
    }
}
