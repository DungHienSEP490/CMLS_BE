package com.fpt.cmls.security.jwt;

import com.fpt.cmls.common.exception.ErrorCode;
import com.fpt.cmls.modules.user.dto.UserAccess;
import com.fpt.cmls.modules.user.service.UserService;
import com.fpt.cmls.security.AuthenticatedUser;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String JWT_ERROR_CODE_ATTR = "cmls.jwt.errorCode";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtTokenProvider jwtTokenProvider;
    private final UserService userService;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String contextPath = request.getContextPath();
        String requestUri = request.getRequestURI();
        return HttpMethod.POST.matches(request.getMethod())
                && (requestUri.equals(contextPath + "/api/auth/refresh")
                || requestUri.equals(contextPath + "/api/auth/logout"));
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (authHeader != null && authHeader.startsWith(BEARER_PREFIX)) {
            String token = authHeader.substring(BEARER_PREFIX.length()).trim();
            if (!token.isEmpty()) {
                authenticate(request, token);
            }
        }

        filterChain.doFilter(request, response);
    }

    private void authenticate(HttpServletRequest request, String token) {
        Long userId;
        try {
            userId = jwtTokenProvider.parseAndValidateToken(token).getUserId();
        } catch (ExpiredJwtException ex) {
            reject(request, ErrorCode.TOKEN_EXPIRED);
            log.debug("Expired JWT token for request {}", request.getRequestURI());
            return;
        } catch (JwtException | IllegalArgumentException ex) {
            reject(request, ErrorCode.INVALID_TOKEN);
            log.debug("Invalid JWT token for request {}", request.getRequestURI());
            return;
        }

        UserAccess access = userService.findUserAccess(userId).orElse(null);
        if (access == null) {
            reject(request, ErrorCode.INVALID_TOKEN);
            return;
        }

        switch (access.status()) {
            case LOCKED -> reject(request, ErrorCode.ACCOUNT_LOCKED);
            case INACTIVE -> reject(request, ErrorCode.ACCOUNT_INACTIVE);
            case ACTIVE -> setAuthentication(request, AuthenticatedUser.fromUserAccess(access));
        }
    }

    private void setAuthentication(HttpServletRequest request, AuthenticatedUser principal) {
        UsernamePasswordAuthenticationToken authentication = UsernamePasswordAuthenticationToken.authenticated(
                principal, null, principal.getAuthorities());
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
    }

    private void reject(HttpServletRequest request, ErrorCode errorCode) {
        SecurityContextHolder.clearContext();
        request.setAttribute(JWT_ERROR_CODE_ATTR, errorCode);
    }
}
