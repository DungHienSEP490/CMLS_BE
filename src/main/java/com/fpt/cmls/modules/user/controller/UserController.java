package com.fpt.cmls.modules.user.controller;

import com.fpt.cmls.common.dto.ApiResponse;
import com.fpt.cmls.common.dto.PageResponse;
import com.fpt.cmls.modules.user.dto.CreateUserRequest;
import com.fpt.cmls.modules.user.dto.UpdateUserRequest;
import com.fpt.cmls.modules.user.dto.UserDetailResponse;
import com.fpt.cmls.modules.user.dto.UserFilterRequest;
import com.fpt.cmls.modules.user.dto.UserStatusActionRequest;
import com.fpt.cmls.modules.user.dto.UserSummaryResponse;
import com.fpt.cmls.modules.user.model.enums.UserRole;
import com.fpt.cmls.modules.user.model.enums.UserStatus;
import com.fpt.cmls.modules.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "User Management", description = "Quản lý tài khoản nhân viên nội bộ và tài xế")
public class UserController {

    private final UserService userService;

    @GetMapping
    @Operation(summary = "Danh sách, tìm kiếm và lọc người dùng theo vai trò, trạng thái")
    public ResponseEntity<ApiResponse<PageResponse<UserSummaryResponse>>> getUsers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) UserRole role,
            @RequestParam(required = false) UserStatus status,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        UserFilterRequest filter = new UserFilterRequest(keyword, role, status);
        return ResponseEntity.ok(ApiResponse.ok(userService.getUsers(filter, pageable)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Xem chi tiết tài khoản người dùng")
    public ResponseEntity<ApiResponse<UserDetailResponse>> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getUserById(id)));
    }

    @PostMapping
    @Operation(summary = "Tạo mới tài khoản nhân viên nội bộ hoặc tài xế")
    public ResponseEntity<ApiResponse<UserDetailResponse>> createUser(
            @Valid @RequestBody CreateUserRequest request
    ) {
        UserDetailResponse created = userService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Tạo tài khoản người dùng thành công"));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật thông tin tài khoản và phân công lại vai trò")
    public ResponseEntity<ApiResponse<UserDetailResponse>> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRequest request
    ) {
        UserDetailResponse updated = userService.updateUser(id, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Cập nhật thông tin người dùng thành công"));
    }

    @PatchMapping("/{id}/lock")
    @Operation(summary = "Khóa tài khoản người dùng và thu hồi phiên đăng nhập ngay lập tức")
    public ResponseEntity<ApiResponse<UserDetailResponse>> lockUser(
            @PathVariable Long id,
            @RequestBody(required = false) UserStatusActionRequest request
    ) {
        String reason = request != null ? request.reason() : null;
        UserDetailResponse locked = userService.lockUser(id, reason);
        return ResponseEntity.ok(ApiResponse.ok(locked, "Khóa tài khoản người dùng thành công"));
    }

    @PatchMapping("/{id}/unlock")
    @Operation(summary = "Mở khóa tài khoản người dùng để khôi phục quyền truy cập")
    public ResponseEntity<ApiResponse<UserDetailResponse>> unlockUser(
            @PathVariable Long id,
            @RequestBody(required = false) UserStatusActionRequest request
    ) {
        String reason = request != null ? request.reason() : null;
        UserDetailResponse unlocked = userService.unlockUser(id, reason);
        return ResponseEntity.ok(ApiResponse.ok(unlocked, "Mở khóa tài khoản người dùng thành công"));
    }
}
