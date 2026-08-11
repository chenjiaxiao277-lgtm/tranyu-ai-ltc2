package com.tranyu.ltc.foundation.context;

import java.util.Optional;

public final class TenantContext {
    private static final ThreadLocal<Long> CURRENT = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(Long tenantId) {
        CURRENT.set(tenantId);
    }

    public static Optional<Long> currentTenantId() {
        return Optional.ofNullable(CURRENT.get());
    }

    public static long requireTenantId() {
        return currentTenantId().orElseThrow(() ->
                new IllegalStateException("Tenant context is required"));
    }

    public static void clear() {
        CURRENT.remove();
    }
}
