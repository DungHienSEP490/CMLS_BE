package com.fpt.cmls.security.config;

import com.fpt.cmls.common.dto.ApiResponse;
import com.fpt.cmls.common.exception.GlobalExceptionHandler;
import com.fpt.cmls.modules.user.constant.PermissionCodes;
import com.fpt.cmls.modules.user.dto.UserAccess;
import com.fpt.cmls.modules.user.model.enums.UserRole;
import com.fpt.cmls.modules.user.model.enums.UserStatus;
import com.fpt.cmls.modules.user.service.UserService;
import com.fpt.cmls.security.CurrentUserProvider;
import com.fpt.cmls.security.jwt.JwtAccessDeniedHandler;
import com.fpt.cmls.security.jwt.JwtAuthenticationEntryPoint;
import com.fpt.cmls.security.jwt.JwtAuthenticationFilter;
import com.fpt.cmls.security.jwt.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.Set;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = SecurityConfigWebMvcTest.DummyController.class)
@Import({
        SecurityConfig.class,
        JwtTokenProvider.class,
        JwtAuthenticationFilter.class,
        JwtAuthenticationEntryPoint.class,
        JwtAccessDeniedHandler.class,
        CurrentUserProvider.class,
        GlobalExceptionHandler.class,
        SecurityConfigWebMvcTest.DummyController.class
})
@TestPropertySource(properties = {
        "cmls.security.jwt.secret=Y21scy10ZXN0LWp3dC1zZWNyZXQta2V5LXdpdGgtMzItYnl0ZXMtbWluaW11bS1sZW5ndGg=",
        "cmls.security.jwt.access-token-expiration-ms=60000",
        "cmls.security.jwt.issuer=cmls-test"
})
class SecurityConfigWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private UserService userService;

    @Test
    void protectedEndpoint_withoutToken_returns401ApiResponse() throws Exception {
        mockMvc.perform(get("/api/test/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_401"));
        verifyNoInteractions(userService);
    }

    @Test
    void protectedEndpoint_withInvalidToken_returns401InvalidToken() throws Exception {
        mockMvc.perform(get("/api/test/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_401_INVALID_TOKEN"));
        verifyNoInteractions(userService);
    }

    @Test
    void adminEndpoint_rejectsStaleRoleClaimAndRoleLikePermission() throws Exception {
        // Arrange
        String token = jwtTokenProvider.generateAccessToken(2L, "admin-old", "Admin", UserRole.ADMIN);
        when(userService.findUserAccess(2L))
                .thenReturn(Optional.of(access(2L, UserRole.SALES, UserStatus.ACTIVE, "ROLE_ADMIN")));

        // Act
        var response = mockMvc.perform(get("/api/test/admin-only")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token));

        // Assert
        response.andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_403_FORBIDDEN"));
    }

    @Test
    void adminEndpoint_whenRoleChanged_usesCurrentRoleAndUsername() throws Exception {
        // Arrange
        String token = jwtTokenProvider.generateAccessToken(1L, "old-name", "Sales", UserRole.SALES);
        when(userService.findUserAccess(1L)).thenReturn(Optional.of(access(1L, UserRole.ADMIN, UserStatus.ACTIVE)));

        // Act
        var response = mockMvc.perform(get("/api/test/admin-only")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token));

        // Assert
        response.andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").value("current-user:1:ADMIN"));
    }

    @Test
    void permissionEndpoint_reloadsPermissionsOnEveryRequestWithTheSameToken() throws Exception {
        // Arrange
        String token = jwtTokenProvider.generateAccessToken(1L, "sales", "Sales", UserRole.SALES);
        UserAccess permitted = access(1L, UserRole.SALES, UserStatus.ACTIVE, PermissionCodes.USER_ROLE_ASSIGN);
        when(userService.findUserAccess(1L))
                .thenReturn(Optional.of(permitted))
                .thenReturn(Optional.of(access(1L, UserRole.SALES, UserStatus.ACTIVE)));

        // Act
        var beforeRevocation = mockMvc.perform(get("/api/test/role-assignment")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
        var afterRevocation = mockMvc.perform(get("/api/test/role-assignment")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token));

        // Assert
        beforeRevocation.andExpect(status().isOk());
        afterRevocation.andExpect(status().isForbidden());
    }

    @Test
    void protectedEndpoint_whenTokenUserNoLongerExists_returns401() throws Exception {
        // Arrange
        String token = jwtTokenProvider.generateAccessToken(1L, "admin", "Admin", UserRole.ADMIN);
        when(userService.findUserAccess(1L)).thenReturn(Optional.empty());

        // Act
        var response = mockMvc.perform(get("/api/test/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token));

        // Assert
        response.andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401_INVALID_TOKEN"));
    }

    @ParameterizedTest
    @CsvSource({"LOCKED, AUTH_403_LOCKED", "INACTIVE, AUTH_403_INACTIVE"})
    void protectedEndpoint_whenAccountIsNotActive_returns403(UserStatus accountStatus, String errorCode) throws Exception {
        // Arrange
        String token = jwtTokenProvider.generateAccessToken(1L, "admin", "Admin", UserRole.ADMIN);
        when(userService.findUserAccess(1L)).thenReturn(Optional.of(access(1L, UserRole.ADMIN, accountStatus)));

        // Act
        var response = mockMvc.perform(get("/api/test/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token));

        // Assert
        response.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(errorCode));
    }

    private UserAccess access(Long userId, UserRole role, UserStatus status, String... permissions) {
        return UserAccess.builder()
                .userId(userId)
                .username("current-user")
                .fullName("Current User")
                .role(role)
                .status(status)
                .permissionCodes(Set.of(permissions))
                .build();
    }

    @RestController
    static class DummyController {

        private final CurrentUserProvider currentUserProvider;

        DummyController(CurrentUserProvider currentUserProvider) {
            this.currentUserProvider = currentUserProvider;
        }

        @GetMapping("/api/test/me")
        ApiResponse<String> me() {
            return ApiResponse.ok(currentUserProvider.getCurrentUsername());
        }

        @PreAuthorize("hasRole('ADMIN')")
        @GetMapping("/api/test/admin-only")
        ApiResponse<String> adminOnly() {
            return ApiResponse.ok(
                    currentUserProvider.getCurrentUsername()
                            + ":" + currentUserProvider.getCurrentUserId()
                            + ":" + currentUserProvider.getCurrentUserRole()
            );
        }

        @PreAuthorize("hasAuthority('" + PermissionCodes.USER_ROLE_ASSIGN + "')")
        @GetMapping("/api/test/role-assignment")
        ApiResponse<String> roleAssignment() {
            return ApiResponse.ok(currentUserProvider.getCurrentUsername());
        }
    }
}
