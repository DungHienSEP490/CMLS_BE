package com.fpt.cmls.security.config;

import com.fpt.cmls.common.dto.ApiResponse;
import com.fpt.cmls.common.exception.GlobalExceptionHandler;
import com.fpt.cmls.modules.user.model.enums.UserRole;
import com.fpt.cmls.security.CurrentUserProvider;
import com.fpt.cmls.security.jwt.JwtAccessDeniedHandler;
import com.fpt.cmls.security.jwt.JwtAuthenticationEntryPoint;
import com.fpt.cmls.security.jwt.JwtAuthenticationFilter;
import com.fpt.cmls.security.jwt.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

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

    @Test
    void protectedEndpoint_withoutToken_returns401ApiResponse() throws Exception {
        mockMvc.perform(get("/api/test/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_401"));
    }

    @Test
    void protectedEndpoint_withInvalidToken_returns401InvalidToken() throws Exception {
        mockMvc.perform(get("/api/test/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_401_INVALID_TOKEN"));
    }

    @Test
    void adminEndpoint_withSalesToken_returns403ApiResponse() throws Exception {
        String token = jwtTokenProvider.generateAccessToken(2L, "sales01", "Nhân viên Kinh doanh", UserRole.SALES);

        mockMvc.perform(get("/api/test/admin-only")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_403_FORBIDDEN"));
    }

    @Test
    void adminEndpoint_withAdminToken_returns200AndCurrentUser() throws Exception {
        String token = jwtTokenProvider.generateAccessToken(1L, "admin", "Giám đốc Dũng", UserRole.ADMIN);

        mockMvc.perform(get("/api/test/admin-only")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").value("admin:1:ADMIN"));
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
    }
}
