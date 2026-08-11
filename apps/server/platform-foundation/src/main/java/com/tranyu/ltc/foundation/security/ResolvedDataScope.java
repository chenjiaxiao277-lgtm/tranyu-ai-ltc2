package com.tranyu.ltc.foundation.security;

public record ResolvedDataScope(ScopeType type, Long organizationId, Long userId) {
    public enum ScopeType {
        ALL,
        ORGANIZATION,
        SELF
    }
}
