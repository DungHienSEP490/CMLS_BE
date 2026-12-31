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
@Tag(name = "Audit Logs", description = "View and filter system audit logs (FE-13..14)")
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    @Operation(summary = "[FE-13, FE-14] List and filter system audit logs by user, module, action, and date range")
    public ResponseEntity<ApiResponse<PageResponse<AuditLogResponse>>> getAuditLogs(
            @Parameter(description = "Actor user ID") @RequestParam(required = false) Long actorUserId,
            @Parameter(description = "Audit module") @RequestParam(required = false) AuditModule module,
            @Parameter(description = "Action keyword (case-insensitive)") @RequestParam(required = false) String action,
            @Parameter(description = "Target entity type") @RequestParam(required = false) String entityType,
            @Parameter(description = "Target entity ID") @RequestParam(required = false) Long entityId,
            @Parameter(description = "Start timestamp (ISO-8601 UTC)") @RequestParam(required = false) Instant fromDate,
            @Parameter(description = "End timestamp (ISO-8601 UTC)") @RequestParam(required = false) Instant toDate,
            @Parameter(description = "Zero-based page index") @RequestParam(defaultValue = "0") @Min(value = 0, message = "Page index must be greater than or equal to 0") int page,
            @Parameter(description = "Page size (1..100)") @RequestParam(defaultValue = "20") @Min(value = 1, message = "Page size must be at least 1") @Max(value = 100, message = "Page size must not exceed 100") int size,
            @Parameter(description = "Sort field: id, module, action, entityType, entityId, createdAt") @RequestParam(defaultValue = "createdAt") String sortBy,
            @Parameter(description = "Sort direction: asc | desc") @RequestParam(defaultValue = "desc") String sortDir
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
                "Fetched audit logs successfully"
        ));
    }

    @GetMapping("/{id}")
    @Operation(summary = "[FE-13] Get detailed information for a single audit log entry")
    public ResponseEntity<ApiResponse<AuditLogResponse>> getAuditLogById(
            @PathVariable @Positive(message = "Audit log ID must be greater than 0") Long id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                auditLogService.getAuditLogById(id),
                "Fetched audit log details successfully"
        ));
    }
}
