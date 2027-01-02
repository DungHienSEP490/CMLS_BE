package com.fpt.cmls.modules.auth.controller;

import com.fpt.cmls.common.dto.ApiResponse;
import com.fpt.cmls.modules.auth.dto.request.LoginRequest;
import com.fpt.cmls.modules.auth.dto.response.LoginResponse;
import com.fpt.cmls.modules.auth.dto.response.RefreshTokenResponse;
import com.fpt.cmls.modules.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String REFRESH_TOKEN_HEADER = "X-Refresh-Token";

    private final AuthService authService;

    @PostMapping("/login")
    @Operation(summary = "[FE-01] Sign in with a username and password")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(authService.login(request)));
    }

    @PostMapping("/refresh")
    @Operation(summary = "[FE-03] Rotate a refresh token and issue a new token pair",
            description = "Send the opaque refresh token in the X-Refresh-Token header.")
    public ResponseEntity<ApiResponse<RefreshTokenResponse>> refresh(
            @RequestHeader(name = REFRESH_TOKEN_HEADER, required = false) String refreshToken
    ) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(authService.refresh(refreshToken)));
    }

    @PostMapping("/logout")
    @Operation(summary = "[FE-02] Revoke the current refresh token",
            description = "Send the opaque refresh token in the X-Refresh-Token header.")
    public ResponseEntity<Void> logout(
            @RequestHeader(name = REFRESH_TOKEN_HEADER, required = false) String refreshToken
    ) {
        authService.logout(refreshToken);
        return ResponseEntity.noContent().build();
    }
}
