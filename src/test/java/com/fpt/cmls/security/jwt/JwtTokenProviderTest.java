package com.fpt.cmls.security.jwt;

import com.fpt.cmls.modules.user.model.enums.UserRole;
import com.fpt.cmls.security.AuthenticatedUser;
import com.fpt.cmls.security.config.JwtProperties;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtTokenProviderTest {

    private static final String TEST_SECRET = "Y21scy10ZXN0LWp3dC1zZWNyZXQta2V5LXdpdGgtMzItYnl0ZXMtbWluaW11bS1sZW5ndGg=";

    private JwtTokenProvider tokenProvider;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret(TEST_SECRET);
        properties.setAccessTokenExpirationMs(60_000L);
        properties.setRefreshTokenExpirationMs(604_800_000L);
        properties.setIssuer("cmls-test");

        tokenProvider = new JwtTokenProvider(properties);
        tokenProvider.init();
    }

    @Test
    void generateAndParseToken_roundTripsAuthenticatedUser() {
        String token = tokenProvider.generateAccessToken(10L, "ketoan01", "Nguyễn Thị Hiền", UserRole.ACCOUNTANT);

        AuthenticatedUser parsed = tokenProvider.parseAndValidateToken(token);

        assertThat(parsed.getUserId()).isEqualTo(10L);
        assertThat(parsed.getUsername()).isEqualTo("ketoan01");
        assertThat(parsed.getFullName()).isEqualTo("Nguyễn Thị Hiền");
        assertThat(parsed.getRole()).isEqualTo(UserRole.ACCOUNTANT);
        assertThat(parsed.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_ACCOUNTANT");
    }

    @Test
    void parseExpiredToken_throwsExpiredJwtException() {
        JwtProperties expiredProps = new JwtProperties();
        expiredProps.setSecret(TEST_SECRET);
        expiredProps.setAccessTokenExpirationMs(-1_000L);
        expiredProps.setIssuer("cmls-test");

        JwtTokenProvider expiredProvider = new JwtTokenProvider(expiredProps);
        expiredProvider.init();

        String expiredToken = expiredProvider.generateAccessToken(1L, "admin", "Admin", UserRole.ADMIN);

        assertThatThrownBy(() -> tokenProvider.parseAndValidateToken(expiredToken))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void parseTamperedToken_throwsJwtException() {
        String token = tokenProvider.generateAccessToken(1L, "admin", "Admin", UserRole.ADMIN);
        String tampered = token.substring(0, token.length() - 4) + "XXXX";

        assertThatThrownBy(() -> tokenProvider.parseAndValidateToken(tampered))
                .isInstanceOf(JwtException.class);
    }
}
