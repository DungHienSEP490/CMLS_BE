package com.fpt.cmls.modules.user.service;

import com.fpt.cmls.common.dto.PageResponse;
import com.fpt.cmls.modules.user.dto.CreateUserRequest;
import com.fpt.cmls.modules.user.dto.UpdateUserRequest;
import com.fpt.cmls.modules.user.dto.UserDetailResponse;
import com.fpt.cmls.modules.user.dto.UserFilterRequest;
import com.fpt.cmls.modules.user.dto.UserSummaryResponse;
import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.modules.user.dto.UserAccess;
import com.fpt.cmls.modules.user.model.enums.UserRole;

import java.util.Optional;

public interface UserService {

    PageResponse<UserSummaryResponse> getUsers(
            UserFilterRequest filter,
            int page,
            int size,
            String sortBy,
            String sortDir
    );

    UserDetailResponse getUserById(Long id);

    UserDetailResponse createUser(CreateUserRequest request);

    UserDetailResponse updateUser(Long id, UpdateUserRequest request);
    /**
     * Loads the current account status, role, and permissions for authentication.
     *
     * @param userId the user identifier from a verified credential
     * @return the current access data, empty if the user does not exist
     */
    Optional<UserAccess> findUserAccess(Long userId);

    UserDetailResponse lockUser(Long id, String reason);

    UserDetailResponse unlockUser(Long id, String reason);
    /**
     * Sets the sole role of an existing user. Assigning the current role is a no-op.
     *
     * @param userId the user identifier
     * @param roleCode the system role to assign
     * @throws BusinessException if the input is invalid or the user or role does not exist
     */
    void assignRole(Long userId, UserRole roleCode);
}
