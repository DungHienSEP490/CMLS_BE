package com.fpt.cmls.modules.user.dto;

import com.fpt.cmls.modules.user.model.enums.AuditModule;

import java.time.Instant;

public record AuditLogFilterRequest(
        Long actorUserId,
        AuditModule module,
        String action,
        String entityType,
        Long entityId,
        Instant fromDate,
        Instant toDate
) {
}
