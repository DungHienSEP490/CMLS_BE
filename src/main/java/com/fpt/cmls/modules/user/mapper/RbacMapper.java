package com.fpt.cmls.modules.user.mapper;

import com.fpt.cmls.modules.user.dto.UserAccess;
import com.fpt.cmls.modules.user.dto.response.PermissionResponse;
import com.fpt.cmls.modules.user.dto.response.RoleResponse;
import com.fpt.cmls.modules.user.model.entity.Permission;
import com.fpt.cmls.modules.user.model.entity.Role;
import com.fpt.cmls.modules.user.repository.projection.UserAccessRow;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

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

    public static UserAccess toUserAccess(List<UserAccessRow> rows) {
        UserAccessRow user = rows.getFirst();
        return UserAccess.builder()
                .userId(user.getUserId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .role(user.getRole())
                .status(user.getStatus())
                .permissionCodes(rows.stream()
                        .map(UserAccessRow::getPermissionCode)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toUnmodifiableSet()))
                .build();
    }
}
