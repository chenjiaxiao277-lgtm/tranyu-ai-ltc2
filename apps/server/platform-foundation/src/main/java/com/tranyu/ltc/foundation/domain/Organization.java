package com.tranyu.ltc.foundation.domain;

public record Organization(Long id, Long tenantId, Long parentId, String organizationCode,
                           String organizationName, String organizationType, String status) {
}
