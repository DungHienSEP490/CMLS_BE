package com.fpt.cmls.modules.user.controller;

import com.fpt.cmls.common.dto.ApiResponse;
import com.fpt.cmls.common.dto.PageResponse;
import com.fpt.cmls.modules.user.dto.AuditLogFilterRequest;
import com.fpt.cmls.modules.user.dto.AuditLogResponse;
import com.fpt.cmls.modules.user.model.enums.AuditModule;
import com.fpt.cmls.modules.user.service.AuditLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/audit-logs")
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasAnyRole('ADMIN', 'ACCOUNTANT')")
@Tag(name = "Audit Logs", description = "Tra cứu và lọc nhật ký kiểm toán hệ thống (FE-13..14)")
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    @Operation(summary = "[FE-13, FE-14] Danh sách và lọc nhật ký hệ thống theo người dùng, phân hệ, hành động và khoảng thời gian")
    public ResponseEntity<ApiResponse<PageResponse<AuditLogResponse>>> getAuditLogs(
            @Parameter(description = "ID người thực hiện") @RequestParam(required = false) Long actorUserId,
            @Parameter(description = "Phân hệ nghiệp vụ") @RequestParam(required = false) AuditModule module,
            @Parameter(description = "Loại hành động (tìm kiếm không phân biệt hoa/thường)") @RequestParam(required = false) String action,
            @Parameter(description = "Loại đối tượng") @RequestParam(required = false) String entityType,
            @Parameter(description = "ID đối tượng") @RequestParam(required = false) Long entityId,
            @Parameter(description = "Từ thời điểm (ISO-8601 UTC)") @RequestParam(required = false) Instant fromDate,
            @Parameter(description = "Đến thời điểm (ISO-8601 UTC)") @RequestParam(required = false) Instant toDate,
            @Parameter(description = "Số trang (bắt đầu từ 0)") @RequestParam(defaultValue = "0") @Min(value = 0, message = "Số trang phải lớn hơn hoặc bằng 0") int page,
            @Parameter(description = "Số bản ghi mỗi trang (1..100)") @RequestParam(defaultValue = "20") @Min(value = 1, message = "Kích thước trang phải lớn hơn hoặc bằng 1") @Max(value = 100, message = "Kích thước trang tối đa là 100") int size,
            @Parameter(description = "Trường sắp xếp: id, module, action, entityType, entityId, createdAt") @RequestParam(defaultValue = "createdAt") String sortBy,
            @Parameter(description = "Chiều sắp xếp: asc | desc") @RequestParam(defaultValue = "desc") String sortDir
    ) {
        AuditLogFilterRequest filter = new AuditLogFilterRequest(
                actorUserId,
                module,
                action,
                entityType,
                entityId,
                fromDate,
                toDate
        );
        return ResponseEntity.ok(ApiResponse.ok(
                auditLogService.getAuditLogs(filter, page, size, sortBy, sortDir),
                "Lấy nhật ký hệ thống thành công"
        ));
    }

    @GetMapping("/{id}")
    @Operation(summary = "[FE-13] Xem chi tiết một bản ghi nhật ký hệ thống")
    public ResponseEntity<ApiResponse<AuditLogResponse>> getAuditLogById(
            @PathVariable @Positive(message = "ID nhật ký phải lớn hơn 0") Long id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                auditLogService.getAuditLogById(id),
                "Lấy chi tiết nhật ký hệ thống thành công"
        ));
    }
}
