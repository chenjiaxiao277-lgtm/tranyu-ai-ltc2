package com.tranyu.ltc.foundation.security;

import com.tranyu.ltc.foundation.context.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TenantGuardInterceptorTest {
    private final TenantGuardInterceptor interceptor = new TenantGuardInterceptor();

    @AfterEach
    void clearContexts() {
        TenantContext.clear();
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldAllowMatchingTenant() {
        authenticateTenant(8L);
        TenantContext.set(8L);

        boolean allowed = interceptor.preHandle(new MockHttpServletRequest(), new MockHttpServletResponse(), new Object());

        assertThat(allowed).isTrue();
    }

    @Test
    void shouldDenyTenantHeaderSwitching() {
        authenticateTenant(8L);
        TenantContext.set(9L);

        assertThatThrownBy(() -> interceptor.preHandle(
                new MockHttpServletRequest(), new MockHttpServletResponse(), new Object()))
                .isInstanceOf(AccessDeniedException.class);
    }

    private void authenticateTenant(long tenantId) {
        TenantPrincipal principal = new TenantPrincipal(1L, tenantId, 2L, "tester", "hash", true, List.of());
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(principal, principal.getPassword(), List.of()));
    }
}
