package com.fpt.cmls.modules.user.service;

import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.modules.user.dto.response.PermissionResponse;
import com.fpt.cmls.modules.user.dto.response.RoleResponse;
import com.fpt.cmls.modules.user.model.enums.UserRole;

import java.util.List;

public interface RoleService {

    /**
     * Lists system roles ordered by code.
     *
     * @return the role catalog
     */
    List<RoleResponse> listRoles();

    /**
     * Lists the permissions assigned to an existing role, ordered by code.
     *
     * @param roleCode the system role code
     * @return the assigned permissions, empty when the role has no grants
     * @throws BusinessException if the role does not exist
     */
    List<PermissionResponse> listRolePermissions(UserRole roleCode);
}
