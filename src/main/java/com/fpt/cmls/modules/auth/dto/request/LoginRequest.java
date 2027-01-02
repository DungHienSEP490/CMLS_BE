package com.fpt.cmls.modules.auth.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @Schema(description = "Account username used to sign in")
        @NotBlank
        @Size(max = 64)
        @Pattern(regexp = "^[a-zA-Z0-9._-]+$")
        String username,
        @NotBlank @Size(max = 100) String password
) {

    public LoginRequest {
        if (username != null) {
            username = username.strip();
        }
    }
}
