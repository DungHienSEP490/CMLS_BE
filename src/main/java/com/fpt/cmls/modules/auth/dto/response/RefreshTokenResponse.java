package com.fpt.cmls.modules.auth.dto.response;

import lombok.Builder;

@Builder
public record RefreshTokenResponse(String accessToken, String refreshToken) {
}
