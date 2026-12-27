package com.fpt.cmls.modules.user.service;

import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.modules.user.dto.UserAccess;
import com.fpt.cmls.modules.user.model.enums.UserRole;

import java.util.Optional;

public interface UserService {

    /**
     * Loads the current account status, role, and permissions for authentication.
     *
     * @param userId the user identifier from a verified credential
     * @return the current access data, empty if the user does not exist
     */
    Optional<UserAccess> findUserAccess(Long userId);

    /**
     * Sets the sole role of an existing user. Assigning the current role is a no-op.
     *
     * @param userId the user identifier
     * @param roleCode the system role to assign
     * @throws BusinessException if the input is invalid or the user or role does not exist
     */
    void assignRole(Long userId, UserRole roleCode);
}
