package com.fpt.cmls.modules.user.service;

import com.fpt.cmls.common.dto.PageResponse;
import com.fpt.cmls.modules.user.dto.AuditLogFilterRequest;
import com.fpt.cmls.modules.user.dto.AuditLogResponse;
import com.fpt.cmls.modules.user.model.entity.AuditLog;
import com.fpt.cmls.modules.user.model.enums.AuditModule;
import org.springframework.data.domain.Pageable;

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

    PageResponse<AuditLogResponse> getAuditLogs(AuditLogFilterRequest filter, Pageable pageable);

    AuditLogResponse getAuditLogById(Long id);
}
