package com.fpt.cmls.modules.user.controller;

import com.fpt.cmls.common.dto.PageResponse;
import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.common.exception.ErrorCode;
import com.fpt.cmls.common.exception.GlobalExceptionHandler;
import com.fpt.cmls.modules.user.dto.CreateUserRequest;
import com.fpt.cmls.modules.user.dto.UpdateUserRequest;
import com.fpt.cmls.modules.user.dto.UserDetailResponse;
import com.fpt.cmls.modules.user.dto.UserFilterRequest;
import com.fpt.cmls.modules.user.dto.UserSummaryResponse;
import com.fpt.cmls.modules.user.model.enums.UserRole;
import com.fpt.cmls.modules.user.model.enums.UserStatus;
import com.fpt.cmls.modules.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;

    @InjectMocks
    private UserController userController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(userController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .build();
    }

    @Test
    void getUsers_returns200WithPageResponse() throws Exception {
        UserSummaryResponse summary = new UserSummaryResponse(
                2L, "sales01", "sales01@dunghien-vlxd.vn", "Lê Thị Minh Anh",
                "0905100002", null, UserRole.SALES, UserStatus.ACTIVE,
                null, Instant.now(), Instant.now()
        );
        PageResponse<UserSummaryResponse> page = PageResponse.<UserSummaryResponse>builder()
                .items(List.of(summary))
                .page(0)
                .size(20)
                .totalElements(1)
                .totalPages(1)
                .first(true)
                .last(true)
                .build();

        when(userService.getUsers(any(UserFilterRequest.class), any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/users")
                        .param("keyword", "sales")
                        .param("role", "SALES")
                        .param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.items[0].username").value("sales01"))
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    void getUserById_notFound_returns404() throws Exception {
        when(userService.getUserById(99L))
                .thenThrow(new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng"));

        mockMvc.perform(get("/api/users/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("COMMON_404"));
    }

    @Test
    void createUser_validPayload_returns201() throws Exception {
        UserDetailResponse created = new UserDetailResponse(
                10L, "sales02", "sales02@dunghien-vlxd.vn", "Nguyễn Văn A",
                "0905123456", null, UserRole.SALES, UserStatus.ACTIVE,
                null, 1L, "Nguyễn Văn Dũng", 1L, "Nguyễn Văn Dũng",
                Instant.now(), Instant.now(), null
        );
        when(userService.createUser(any(CreateUserRequest.class))).thenReturn(created);

        String body = """
                {
                  "username": "sales02",
                  "email": "sales02@dunghien-vlxd.vn",
                  "password": "Password@123",
                  "fullName": "Nguyễn Văn A",
                  "phone": "0905123456",
                  "role": "SALES"
                }
                """;

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(10))
                .andExpect(jsonPath("$.data.username").value("sales02"));
    }

    @Test
    void createUser_invalidPayload_returns400WithFieldErrors() throws Exception {
        String body = """
                {
                  "username": "ab",
                  "email": "not-an-email",
                  "password": "123",
                  "fullName": "",
                  "role": null
                }
                """;

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("COMMON_400_VALIDATION"))
                .andExpect(jsonPath("$.fieldErrors.username").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void updateUser_validPayload_returns200() throws Exception {
        UserDetailResponse updated = new UserDetailResponse(
                2L, "sales01", "sales01@dunghien-vlxd.vn", "Minh Anh",
                "0905100002", null, UserRole.DISPATCHER, UserStatus.ACTIVE,
                null, 1L, "Admin", 1L, "Admin", Instant.now(), Instant.now(), null
        );
        when(userService.updateUser(eq(2L), any(UpdateUserRequest.class))).thenReturn(updated);

        String body = """
                {
                  "fullName": "Minh Anh",
                  "email": "sales01@dunghien-vlxd.vn",
                  "phone": "0905100002",
                  "role": "DISPATCHER",
                  "reason": "Điều chuyển bộ phận"
                }
                """;

        mockMvc.perform(put("/api/users/2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("DISPATCHER"));
    }

    @Test
    void lockAndUnlockUser_returns200() throws Exception {
        UserDetailResponse locked = new UserDetailResponse(
                2L, "sales01", "sales01@dunghien-vlxd.vn", "Minh Anh",
                null, null, UserRole.SALES, UserStatus.LOCKED,
                null, 1L, "Admin", 1L, "Admin", Instant.now(), Instant.now(), null
        );
        UserDetailResponse unlocked = new UserDetailResponse(
                2L, "sales01", "sales01@dunghien-vlxd.vn", "Minh Anh",
                null, null, UserRole.SALES, UserStatus.ACTIVE,
                null, 1L, "Admin", 1L, "Admin", Instant.now(), Instant.now(), null
        );
        when(userService.lockUser(2L, "Tạm khóa")).thenReturn(locked);
        when(userService.unlockUser(2L, "Mở lại")).thenReturn(unlocked);

        mockMvc.perform(patch("/api/users/2/lock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Tạm khóa\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("LOCKED"));

        mockMvc.perform(patch("/api/users/2/unlock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Mở lại\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
    }
}
