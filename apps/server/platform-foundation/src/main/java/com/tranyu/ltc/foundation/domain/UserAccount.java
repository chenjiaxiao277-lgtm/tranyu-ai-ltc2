package com.tranyu.ltc.foundation.domain;

public record UserAccount(Long id, Long tenantId, Long organizationId, String username,
                          String displayName, String mobileMasked, String emailMasked, String status) {
}
