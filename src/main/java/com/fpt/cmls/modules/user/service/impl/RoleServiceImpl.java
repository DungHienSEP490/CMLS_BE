package com.fpt.cmls.modules.user.service.impl;

import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.common.exception.ErrorCode;
import com.fpt.cmls.modules.user.dto.response.PermissionResponse;
import com.fpt.cmls.modules.user.dto.response.RoleResponse;
import com.fpt.cmls.modules.user.mapper.RbacMapper;
import com.fpt.cmls.modules.user.model.entity.Role;
import com.fpt.cmls.modules.user.model.enums.UserRole;
import com.fpt.cmls.modules.user.repository.RolePermissionRepository;
import com.fpt.cmls.modules.user.repository.RoleRepository;
import com.fpt.cmls.modules.user.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {

    private static final Sort BY_CODE = Sort.by("code");

    private final RoleRepository roleRepository;
    private final RolePermissionRepository rolePermissionRepository;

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
}
