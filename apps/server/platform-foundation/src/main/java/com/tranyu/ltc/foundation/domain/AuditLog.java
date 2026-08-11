package com.tranyu.ltc.foundation.domain;

import java.time.LocalDateTime;

public record AuditLog(Long id, Long tenantId, Long operatorId, String requestId, String action,
                       String resourceType, String resourceId, String result, String clientIp,
                       long durationMs, LocalDateTime createdAt) {
}
