package com.fpt.cmls.modules.user.service;

import com.fpt.cmls.common.dto.PageResponse;
import com.fpt.cmls.modules.user.dto.CreateUserRequest;
import com.fpt.cmls.modules.user.dto.UpdateUserRequest;
import com.fpt.cmls.modules.user.dto.UserDetailResponse;
import com.fpt.cmls.modules.user.dto.UserFilterRequest;
import com.fpt.cmls.modules.user.dto.UserSummaryResponse;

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

    UserDetailResponse lockUser(Long id, String reason);

    UserDetailResponse unlockUser(Long id, String reason);
}
