package com.fpt.cmls.modules.user.dto;

import com.fpt.cmls.modules.user.model.entity.AuditLog;
import com.fpt.cmls.modules.user.model.entity.User;
import com.fpt.cmls.modules.user.model.enums.AuditModule;
import com.fpt.cmls.modules.user.model.enums.UserRole;

import java.time.Instant;
import java.util.Map;

public record AuditLogResponse(
        Long id,
        Long actorUserId,
        String actorUsername,
        String actorFullName,
        UserRole actorRole,
        AuditModule module,
        String action,
        String entityType,
        Long entityId,
        Map<String, Object> oldValues,
        Map<String, Object> newValues,
        String reason,
        String ipAddress,
        Instant createdAt
) {
    public static AuditLogResponse from(AuditLog log) {
        User actor = log.getActorUser();
        return new AuditLogResponse(
                log.getId(),
                actor != null ? actor.getId() : null,
                actor != null ? actor.getUsername() : null,
                actor != null ? actor.getFullName() : null,
                actor != null ? actor.getRole().getCode() : null,
                log.getModule(),
                log.getAction(),
                log.getEntityType(),
                log.getEntityId(),
                log.getOldValues(),
                log.getNewValues(),
                log.getReason(),
                log.getIpAddress(),
                log.getCreatedAt()
        );
    }
}
