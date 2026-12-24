package com.fpt.cmls.modules.user.controller;

import com.fpt.cmls.common.dto.ApiResponse;
import com.fpt.cmls.common.dto.PageResponse;
import com.fpt.cmls.modules.user.dto.AuditLogFilterRequest;
import com.fpt.cmls.modules.user.dto.AuditLogResponse;
import com.fpt.cmls.modules.user.model.enums.AuditModule;
import com.fpt.cmls.modules.user.service.AuditLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/audit-logs")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'ACCOUNTANT')")
@Tag(name = "Audit Logs", description = "Tra cứu và lọc nhật ký kiểm toán hệ thống")
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    @Operation(summary = "Danh sách và lọc nhật ký hệ thống theo người dùng, phân hệ, hành động và khoảng thời gian")
    public ResponseEntity<ApiResponse<PageResponse<AuditLogResponse>>> getAuditLogs(
            @RequestParam(required = false) Long actorUserId,
            @RequestParam(required = false) AuditModule module,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) Long entityId,
            @RequestParam(required = false) Instant fromDate,
            @RequestParam(required = false) Instant toDate,
            @PageableDefault(size = 20) Pageable pageable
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
        return ResponseEntity.ok(ApiResponse.ok(auditLogService.getAuditLogs(filter, pageable)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Xem chi tiết một bản ghi nhật ký hệ thống")
    public ResponseEntity<ApiResponse<AuditLogResponse>> getAuditLogById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(auditLogService.getAuditLogById(id)));
    }
}
