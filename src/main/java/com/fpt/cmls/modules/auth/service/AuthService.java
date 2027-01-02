package com.fpt.cmls.modules.auth.service;

import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.modules.auth.dto.request.LoginRequest;
import com.fpt.cmls.modules.auth.dto.response.LoginResponse;

public interface AuthService {

    /**
     * Authenticates an active user and issues an access and refresh token pair.
     *
     * @param request the username and password submitted for sign-in
     * @return the issued tokens
     * @throws BusinessException if the credentials or account are invalid
     */
    LoginResponse login(LoginRequest request);
}
