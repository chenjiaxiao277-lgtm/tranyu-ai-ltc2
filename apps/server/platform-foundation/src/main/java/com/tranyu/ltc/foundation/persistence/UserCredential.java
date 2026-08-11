package com.tranyu.ltc.foundation.persistence;

public record UserCredential(Long id, Long tenantId, Long organizationId, String username, String passwordHash,
                             String displayName, String status) {
}
