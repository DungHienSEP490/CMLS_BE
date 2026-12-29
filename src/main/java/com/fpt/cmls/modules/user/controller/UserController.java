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
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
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
@Validated
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "User Management", description = "Quản lý tài khoản nhân viên nội bộ và tài xế (FE-08..12)")
public class UserController {

    private final UserService userService;

    @GetMapping
    @Operation(summary = "[FE-08] Danh sách, tìm kiếm và lọc người dùng theo vai trò, trạng thái")
    public ResponseEntity<ApiResponse<PageResponse<UserSummaryResponse>>> getUsers(
            @Parameter(description = "Từ khóa tìm kiếm (username, họ tên, email, SĐT)") @RequestParam(required = false) String keyword,
            @Parameter(description = "Vai trò: ADMIN | SALES | DISPATCHER | ACCOUNTANT | DRIVER") @RequestParam(required = false) UserRole role,
            @Parameter(description = "Trạng thái: ACTIVE | LOCKED | INACTIVE") @RequestParam(required = false) UserStatus status,
            @Parameter(description = "Số trang (bắt đầu từ 0)") @RequestParam(defaultValue = "0") @Min(value = 0, message = "Số trang phải lớn hơn hoặc bằng 0") int page,
            @Parameter(description = "Số bản ghi mỗi trang (1..100)") @RequestParam(defaultValue = "20") @Min(value = 1, message = "Kích thước trang phải lớn hơn hoặc bằng 1") @Max(value = 100, message = "Kích thước trang tối đa là 100") int size,
            @Parameter(description = "Trường sắp xếp: id, username, email, fullName, role, status, lastLoginAt, createdAt, updatedAt") @RequestParam(defaultValue = "createdAt") String sortBy,
            @Parameter(description = "Chiều sắp xếp: asc | desc") @RequestParam(defaultValue = "desc") String sortDir
    ) {
        UserFilterRequest filter = new UserFilterRequest(keyword, role, status);
        return ResponseEntity.ok(ApiResponse.ok(
                userService.getUsers(filter, page, size, sortBy, sortDir),
                "Lấy danh sách người dùng thành công"
        ));
    }

    @GetMapping("/{id}")
    @Operation(summary = "[FE-09] Xem chi tiết tài khoản người dùng")
    public ResponseEntity<ApiResponse<UserDetailResponse>> getUserById(
            @PathVariable @Positive(message = "ID người dùng phải lớn hơn 0") Long id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getUserById(id), "Lấy chi tiết người dùng thành công"));
    }

    @PostMapping
    @Operation(summary = "[FE-10] Tạo mới tài khoản nhân viên nội bộ hoặc tài xế")
    public ResponseEntity<ApiResponse<UserDetailResponse>> createUser(
            @Valid @RequestBody CreateUserRequest request
    ) {
        UserDetailResponse created = userService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Tạo tài khoản người dùng thành công"));
    }

    @PutMapping("/{id}")
    @Operation(summary = "[FE-11] Cập nhật thông tin tài khoản và phân công lại vai trò")
    public ResponseEntity<ApiResponse<UserDetailResponse>> updateUser(
            @PathVariable @Positive(message = "ID người dùng phải lớn hơn 0") Long id,
            @Valid @RequestBody UpdateUserRequest request
    ) {
        UserDetailResponse updated = userService.updateUser(id, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Cập nhật thông tin người dùng thành công"));
    }

    @PatchMapping("/{id}/lock")
    @Operation(summary = "[FE-12] Khóa tài khoản người dùng và thu hồi phiên đăng nhập ngay lập tức")
    public ResponseEntity<ApiResponse<UserDetailResponse>> lockUser(
            @PathVariable @Positive(message = "ID người dùng phải lớn hơn 0") Long id,
            @RequestBody(required = false) UserStatusActionRequest request
    ) {
        String reason = request != null ? request.reason() : null;
        UserDetailResponse locked = userService.lockUser(id, reason);
        return ResponseEntity.ok(ApiResponse.ok(locked, "Khóa tài khoản người dùng thành công"));
    }

    @PatchMapping("/{id}/unlock")
    @Operation(summary = "[FE-12] Mở khóa tài khoản người dùng để khôi phục quyền truy cập")
    public ResponseEntity<ApiResponse<UserDetailResponse>> unlockUser(
            @PathVariable @Positive(message = "ID người dùng phải lớn hơn 0") Long id,
            @RequestBody(required = false) UserStatusActionRequest request
    ) {
        String reason = request != null ? request.reason() : null;
        UserDetailResponse unlocked = userService.unlockUser(id, reason);
        return ResponseEntity.ok(ApiResponse.ok(unlocked, "Mở khóa tài khoản người dùng thành công"));
    }
}
