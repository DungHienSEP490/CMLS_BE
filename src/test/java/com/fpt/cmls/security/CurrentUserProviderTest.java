package com.fpt.cmls.security;

import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.common.exception.ErrorCode;
import com.fpt.cmls.modules.user.model.enums.UserRole;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CurrentUserProviderTest {

    private final CurrentUserProvider currentUserProvider = new CurrentUserProvider();

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getCurrentUser_whenAuthenticated_returnsPrincipalInfo() {
        AuthenticatedUser principal = AuthenticatedUser.fromJwtClaims(5L, "dieuphoi01", "Trần Điều Phối", UserRole.DISPATCHER);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );

        assertThat(currentUserProvider.getCurrentUserId()).isEqualTo(5L);
        assertThat(currentUserProvider.getCurrentUsername()).isEqualTo("dieuphoi01");
        assertThat(currentUserProvider.getCurrentUserRole()).isEqualTo(UserRole.DISPATCHER);
        assertThat(currentUserProvider.hasRole(UserRole.ADMIN, UserRole.DISPATCHER)).isTrue();
        assertThat(currentUserProvider.hasRole(UserRole.ACCOUNTANT)).isFalse();
    }

    @Test
    void getCurrentUser_whenUnauthenticated_throwsUnauthorized() {
        SecurityContextHolder.clearContext();

        assertThat(currentUserProvider.getCurrentUserOptional()).isEmpty();
        assertThatThrownBy(currentUserProvider::getCurrentUser)
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.UNAUTHORIZED);
    }
}
