package com.project.crisisresponse.audit.dto;

import com.project.crisisresponse.audit.AuditAction;
import com.project.crisisresponse.audit.AuditLog;

import java.time.Instant;
import java.util.UUID;

public record AuditLogResponse(
        UUID id,
        UUID userId,
        String userEmail,
        AuditAction action,
        String entityType,
        UUID entityId,
        String ipAddress,
        String details,
        Instant createdAt
) {
    public static AuditLogResponse from(AuditLog log) {
        return new AuditLogResponse(log.getId(), log.getUserId(), log.getUserEmail(), log.getAction(),
                log.getEntityType(), log.getEntityId(), log.getIpAddress(), log.getDetails(), log.getCreatedAt());
    }
}
