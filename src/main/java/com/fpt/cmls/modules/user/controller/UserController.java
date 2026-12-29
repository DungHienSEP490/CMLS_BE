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
@Tag(name = "User Management", description = "Manage internal staff and driver accounts (FE-08..12)")
public class UserController {

    private final UserService userService;

    @GetMapping
    @Operation(summary = "[FE-08] List, search, and filter users by role and status")
    public ResponseEntity<ApiResponse<PageResponse<UserSummaryResponse>>> getUsers(
            @Parameter(description = "Search keyword (username, full name, email, phone)") @RequestParam(required = false) String keyword,
            @Parameter(description = "Role: ADMIN | SALES | DISPATCHER | ACCOUNTANT | DRIVER") @RequestParam(required = false) UserRole role,
            @Parameter(description = "Status: ACTIVE | LOCKED | INACTIVE") @RequestParam(required = false) UserStatus status,
            @Parameter(description = "Zero-based page index") @RequestParam(defaultValue = "0") @Min(value = 0, message = "Page index must be greater than or equal to 0") int page,
            @Parameter(description = "Page size (1..100)") @RequestParam(defaultValue = "20") @Min(value = 1, message = "Page size must be at least 1") @Max(value = 100, message = "Page size must not exceed 100") int size,
            @Parameter(description = "Sort field: id, username, email, fullName, role, status, lastLoginAt, createdAt, updatedAt") @RequestParam(defaultValue = "createdAt") String sortBy,
            @Parameter(description = "Sort direction: asc | desc") @RequestParam(defaultValue = "desc") String sortDir
    ) {
        UserFilterRequest filter = new UserFilterRequest(keyword, role, status);
        return ResponseEntity.ok(ApiResponse.ok(
                userService.getUsers(filter, page, size, sortBy, sortDir),
                "Fetched user list successfully"
        ));
    }

    @GetMapping("/{id}")
    @Operation(summary = "[FE-09] Get detailed user account information")
    public ResponseEntity<ApiResponse<UserDetailResponse>> getUserById(
            @PathVariable @Positive(message = "User ID must be greater than 0") Long id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getUserById(id), "Fetched user details successfully"));
    }

    @PostMapping
    @Operation(summary = "[FE-10] Create a new internal staff or driver account")
    public ResponseEntity<ApiResponse<UserDetailResponse>> createUser(
            @Valid @RequestBody CreateUserRequest request
    ) {
        UserDetailResponse created = userService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "User account created successfully"));
    }

    @PutMapping("/{id}")
    @Operation(summary = "[FE-11] Update user details and reassign operational role")
    public ResponseEntity<ApiResponse<UserDetailResponse>> updateUser(
            @PathVariable @Positive(message = "User ID must be greater than 0") Long id,
            @Valid @RequestBody UpdateUserRequest request
    ) {
        UserDetailResponse updated = userService.updateUser(id, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "User account updated successfully"));
    }

    @PatchMapping("/{id}/lock")
    @Operation(summary = "[FE-12] Lock user account and revoke active refresh tokens immediately")
    public ResponseEntity<ApiResponse<UserDetailResponse>> lockUser(
            @PathVariable @Positive(message = "User ID must be greater than 0") Long id,
            @RequestBody(required = false) UserStatusActionRequest request
    ) {
        String reason = request != null ? request.reason() : null;
        UserDetailResponse locked = userService.lockUser(id, reason);
        return ResponseEntity.ok(ApiResponse.ok(locked, "User account locked successfully"));
    }

    @PatchMapping("/{id}/unlock")
    @Operation(summary = "[FE-12] Unlock user account to restore system access")
    public ResponseEntity<ApiResponse<UserDetailResponse>> unlockUser(
            @PathVariable @Positive(message = "User ID must be greater than 0") Long id,
            @RequestBody(required = false) UserStatusActionRequest request
    ) {
        String reason = request != null ? request.reason() : null;
        UserDetailResponse unlocked = userService.unlockUser(id, reason);
        return ResponseEntity.ok(ApiResponse.ok(unlocked, "User account unlocked successfully"));
    }
}
