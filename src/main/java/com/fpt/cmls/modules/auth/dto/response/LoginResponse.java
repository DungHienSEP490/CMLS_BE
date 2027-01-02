package com.fpt.cmls.modules.auth.dto.response;

import com.fpt.cmls.modules.user.model.entity.User;
import com.fpt.cmls.modules.user.model.enums.UserRole;
import lombok.Builder;

@Builder
public record LoginResponse(String accessToken, String refreshToken, UserInfo user) {

    public static LoginResponse toLoginResponse(String accessToken, String refreshToken, User user) {
        return LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .user(UserInfo.builder()
                        .id(user.getId())
                        .username(user.getUsername())
                        .email(user.getEmail())
                        .fullName(user.getFullName())
                        .role(user.getRole().getCode())
                        .build())
                .build();
    }

    @Builder
    public record UserInfo(Long id, String username, String email, String fullName, UserRole role) {
    }
}
