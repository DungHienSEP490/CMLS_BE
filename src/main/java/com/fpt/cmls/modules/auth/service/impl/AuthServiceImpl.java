package com.fpt.cmls.modules.auth.service.impl;

import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.common.exception.ErrorCode;
import com.fpt.cmls.modules.auth.dto.request.LoginRequest;
import com.fpt.cmls.modules.auth.dto.response.LoginResponse;
import com.fpt.cmls.modules.auth.dto.response.RefreshTokenResponse;
import com.fpt.cmls.modules.auth.model.entity.RefreshToken;
import com.fpt.cmls.modules.auth.repository.RefreshTokenRepository;
import com.fpt.cmls.modules.auth.service.AuthService;
import com.fpt.cmls.modules.user.model.entity.User;
import com.fpt.cmls.modules.user.service.UserService;
import com.fpt.cmls.security.AuthenticatedUser;
import com.fpt.cmls.security.jwt.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final int REFRESH_TOKEN_BYTES = 32;
    private static final Pattern REFRESH_TOKEN_FORMAT = Pattern.compile("[A-Za-z0-9_-]{43}");

    private final AuthenticationManager authenticationManager;
    private final UserService userService;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenRepository refreshTokenRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    @Transactional
    public LoginResponse login(LoginRequest request) {
        AuthenticatedUser principal = authenticate(request);
        User user = userService.recordSuccessfulLogin(principal.getUserId(), request.username(), principal.getPassword());

        Instant signedInAt = user.getLastLoginAt();
        String accessToken = generateAccessToken(user);
        String refreshToken = issueRefreshToken(user, signedInAt,
                signedInAt.plusMillis(jwtTokenProvider.getRefreshTokenExpirationMs()));
        return LoginResponse.toLoginResponse(accessToken, refreshToken, user);
    }

    @Override
    @Transactional
    public RefreshTokenResponse refresh(String refreshToken) {
        String tokenHash = requireRefreshTokenHash(refreshToken);
        Long userId = refreshTokenRepository.findUserIdByTokenHash(tokenHash)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_TOKEN));

        // Lock the user before the token, as account locking revokes tokens in the same order.
        User user = userService.lockActiveUserForRefresh(userId);
        RefreshToken previousToken = refreshTokenRepository.findForUpdateByTokenHash(tokenHash)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_TOKEN));
        Instant rotatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        if (!previousToken.isUsableAt(rotatedAt)) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        previousToken.revoke(rotatedAt);
        String accessToken = generateAccessToken(user);
        String nextRefreshToken = issueRefreshToken(user, rotatedAt, previousToken.getExpiresAt());
        return RefreshTokenResponse.builder()
                .accessToken(accessToken)
                .refreshToken(nextRefreshToken)
                .build();
    }

    @Override
    @Transactional
    public void logout(String refreshToken) {
        String tokenHash = requireRefreshTokenHash(refreshToken);
        Instant revokedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        refreshTokenRepository.revokeActiveByTokenHash(tokenHash, revokedAt);
    }

    private String requireRefreshTokenHash(String refreshToken) {
        if (refreshToken == null || !REFRESH_TOKEN_FORMAT.matcher(refreshToken).matches()) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }
        return hashRefreshToken(refreshToken);
    }

    private String generateAccessToken(User user) {
        return jwtTokenProvider.generateAccessToken(
                user.getId(), user.getUsername(), user.getFullName(), user.getRole().getCode());
    }

    private String issueRefreshToken(User user, Instant createdAt, Instant expiresAt) {
        byte[] randomBytes = new byte[REFRESH_TOKEN_BYTES];
        secureRandom.nextBytes(randomBytes);
        String refreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
        refreshTokenRepository.save(RefreshToken.builder()
                .user(user)
                .tokenHash(hashRefreshToken(refreshToken))
                .createdAt(createdAt)
                .expiresAt(expiresAt)
                .build());

        return refreshToken;
    }

    private AuthenticatedUser authenticate(LoginRequest request) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password()));
            return (AuthenticatedUser) authentication.getPrincipal();
        } catch (BadCredentialsException | AccountStatusException | UsernameNotFoundException ex) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS,
                    ErrorCode.INVALID_CREDENTIALS.getDefaultMessage(), ex);
        }
    }

    private String hashRefreshToken(String refreshToken) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(refreshToken.getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }
}
