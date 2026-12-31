package com.fpt.cmls.modules.user.service;

import com.fpt.cmls.common.dto.PageResponse;
import com.fpt.cmls.modules.user.dto.AuditLogFilterRequest;
import com.fpt.cmls.modules.user.dto.AuditLogResponse;
import com.fpt.cmls.modules.user.model.entity.AuditLog;
import com.fpt.cmls.modules.user.model.enums.AuditModule;

import java.util.Map;

public interface AuditLogService {

    AuditLog record(
            AuditModule module,
            String action,
            String entityType,
            Long entityId,
            Map<String, Object> oldValues,
            Map<String, Object> newValues,
            String reason
    );

    PageResponse<AuditLogResponse> getAuditLogs(
            AuditLogFilterRequest filter,
            int page,
            int size,
            String sortBy,
            String sortDir
    );

    AuditLogResponse getAuditLogById(Long id);
}
