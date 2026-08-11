package com.tranyu.ltc.foundation.domain;

public record DataPermission(Long id, Long tenantId, Long roleId, String resourceCode,
                             String scopeType, String scopeExpression) {
}
