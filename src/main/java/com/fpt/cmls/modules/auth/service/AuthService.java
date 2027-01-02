package com.fpt.cmls.modules.auth.service;

import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.modules.auth.dto.request.LoginRequest;
import com.fpt.cmls.modules.auth.dto.response.LoginResponse;
import com.fpt.cmls.modules.auth.dto.response.RefreshTokenResponse;

public interface AuthService {

    /**
     * Authenticates an active user and issues an access and refresh token pair.
     *
     * @param request the username and password submitted for sign-in
     * @return the issued tokens
     * @throws BusinessException if the credentials or account are invalid
     */
    LoginResponse login(LoginRequest request);

    /**
     * Rotates a stored refresh token and preserves its original expiry.
     *
     * @param refreshToken the opaque refresh token presented by the client
     * @return the new access and refresh tokens
     * @throws BusinessException if the token or account is invalid
     */
    RefreshTokenResponse refresh(String refreshToken);

    /**
     * Revokes the presented refresh token if it is still active.
     *
     * @param refreshToken the opaque token presented by the client
     * @throws BusinessException if the token is missing or malformed
     */
    void logout(String refreshToken);
}
