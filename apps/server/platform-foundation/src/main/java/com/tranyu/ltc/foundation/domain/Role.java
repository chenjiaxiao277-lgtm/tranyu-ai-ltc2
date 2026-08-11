package com.tranyu.ltc.foundation.domain;

public record Role(Long id, Long tenantId, String roleCode, String roleName, String status) {
}
