package com.fpt.cmls.modules.user.service.impl;

import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.common.exception.ErrorCode;
import com.fpt.cmls.modules.user.constant.PermissionCodes;
import com.fpt.cmls.modules.user.dto.UserAccess;
import com.fpt.cmls.modules.user.mapper.RbacMapper;
import com.fpt.cmls.modules.user.model.entity.AuditLog;
import com.fpt.cmls.modules.user.model.entity.Role;
import com.fpt.cmls.modules.user.model.entity.User;
import com.fpt.cmls.modules.user.model.enums.AuditModule;
import com.fpt.cmls.modules.user.model.enums.UserRole;
import com.fpt.cmls.modules.user.repository.AuditLogRepository;
import com.fpt.cmls.modules.user.repository.RoleRepository;
import com.fpt.cmls.modules.user.repository.UserRepository;
import com.fpt.cmls.modules.user.repository.projection.UserAccessRow;
import com.fpt.cmls.modules.user.service.UserService;
import com.fpt.cmls.security.CurrentUserProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AuditLogRepository auditLogRepository;
    private final CurrentUserProvider currentUserProvider;

    @Override
    @Transactional(readOnly = true)
    public Optional<UserAccess> findUserAccess(Long userId) {
        List<UserAccessRow> rows = userRepository.findAccessByUserId(userId);
        return rows.isEmpty() ? Optional.empty() : Optional.of(RbacMapper.toUserAccess(rows));
    }

    @Override
    @PreAuthorize("hasAuthority('" + PermissionCodes.USER_ROLE_ASSIGN + "')")
    @Transactional
    public void assignRole(Long userId, UserRole roleCode) {
        if (userId == null || userId <= 0 || roleCode == null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }

        User user = userRepository.findForUpdateById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
        UserRole previousRole = user.getRole().getCode();
        if (previousRole == roleCode) {
            return;
        }

        Role role = roleRepository.findByCode(roleCode)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
        User actor = userRepository.getReferenceById(currentUserProvider.getCurrentUserId());

        user.assignRole(role);
        user.setUpdatedBy(actor);

        AuditLog auditLog = AuditLog.builder()
                .actorUser(actor)
                .module(AuditModule.USER)
                .action("USER_ROLE_ASSIGNED")
                .entityType("USER")
                .entityId(userId)
                .oldValues(Map.of("role", previousRole.name()))
                .newValues(Map.of("role", roleCode.name()))
                .build();
        auditLogRepository.save(auditLog);
    }
}
