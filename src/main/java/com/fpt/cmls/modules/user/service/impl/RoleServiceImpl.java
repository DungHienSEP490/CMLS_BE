package com.fpt.cmls.modules.user.service.impl;

import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.common.exception.ErrorCode;
import com.fpt.cmls.modules.user.constant.PermissionCodes;
import com.fpt.cmls.modules.user.dto.response.PermissionResponse;
import com.fpt.cmls.modules.user.dto.response.RoleResponse;
import com.fpt.cmls.modules.user.mapper.RbacMapper;
import com.fpt.cmls.modules.user.model.entity.AuditLog;
import com.fpt.cmls.modules.user.model.entity.Permission;
import com.fpt.cmls.modules.user.model.entity.Role;
import com.fpt.cmls.modules.user.model.entity.RolePermission;
import com.fpt.cmls.modules.user.model.entity.RolePermissionId;
import com.fpt.cmls.modules.user.model.enums.AuditModule;
import com.fpt.cmls.modules.user.model.enums.UserRole;
import com.fpt.cmls.modules.user.repository.AuditLogRepository;
import com.fpt.cmls.modules.user.repository.PermissionRepository;
import com.fpt.cmls.modules.user.repository.RolePermissionRepository;
import com.fpt.cmls.modules.user.repository.RoleRepository;
import com.fpt.cmls.modules.user.repository.UserRepository;
import com.fpt.cmls.modules.user.service.RoleService;
import com.fpt.cmls.security.CurrentUserProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {

    private static final Sort BY_CODE = Sort.by("code");
    private static final String MANAGE_ROLE_PERMISSIONS =
            "hasAuthority('" + PermissionCodes.RBAC_PERMISSION_MANAGE + "')";

    private final RoleRepository roleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final PermissionRepository permissionRepository;
    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final CurrentUserProvider currentUserProvider;

    @Override
    @Transactional(readOnly = true)
    public List<RoleResponse> listRoles() {
        return roleRepository.findAll(BY_CODE).stream()
                .map(RbacMapper::toRoleResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PermissionResponse> listRolePermissions(UserRole roleCode) {
        Role role = roleRepository.findByCode(roleCode)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        return rolePermissionRepository.findPermissionsByRoleId(role.getId()).stream()
                .map(RbacMapper::toPermissionResponse)
                .toList();
    }

    @Override
    @PreAuthorize(MANAGE_ROLE_PERMISSIONS)
    @Transactional
    public void grantPermission(UserRole roleCode, String permissionCode) {
        Role role = lockRole(roleCode);
        Permission permission = requirePermission(permissionCode);
        RolePermissionId grantId = new RolePermissionId(role.getId(), permission.getId());
        if (rolePermissionRepository.existsById(grantId)) {
            return;
        }

        rolePermissionRepository.save(new RolePermission(role, permission));
        auditPermissionChange(role, permission, true);
    }

    @Override
    @PreAuthorize(MANAGE_ROLE_PERMISSIONS)
    @Transactional
    public void revokePermission(UserRole roleCode, String permissionCode) {
        Role role = lockRole(roleCode);
        Permission permission = requirePermission(permissionCode);
        RolePermissionId grantId = new RolePermissionId(role.getId(), permission.getId());
        rolePermissionRepository.findById(grantId).ifPresent(grant -> {
            rolePermissionRepository.delete(grant);
            auditPermissionChange(role, permission, false);
        });
    }

    private Role lockRole(UserRole roleCode) {
        if (roleCode == null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        return roleRepository.findForUpdateByCode(roleCode)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
    }

    private Permission requirePermission(String permissionCode) {
        if (permissionCode == null || permissionCode.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        return permissionRepository.findByCode(permissionCode)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
    }

    private void auditPermissionChange(Role role, Permission permission, boolean granted) {
        AuditLog auditLog = AuditLog.builder()
                .actorUser(userRepository.getReferenceById(currentUserProvider.getCurrentUserId()))
                .module(AuditModule.USER)
                .action(granted ? "ROLE_PERMISSION_GRANTED" : "ROLE_PERMISSION_REVOKED")
                .entityType("ROLE")
                .entityId(role.getId())
                .oldValues(Map.of("permissionCode", permission.getCode(), "granted", !granted))
                .newValues(Map.of("permissionCode", permission.getCode(), "granted", granted))
                .build();
        auditLogRepository.save(auditLog);
    }
}
