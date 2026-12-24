package com.fpt.cmls.security.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "cmls.security.jwt")
public class JwtProperties {

    private String secret;
    private long accessTokenExpirationMs = 900_000L;      // 15 minutes
    private long refreshTokenExpirationMs = 604_800_000L; // 7 days
    private String issuer = "cmls-backend";
}
