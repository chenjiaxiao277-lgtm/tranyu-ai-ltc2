package com.tranyu.ltc.foundation.security;

import com.tranyu.ltc.foundation.error.BusinessException;
import com.tranyu.ltc.foundation.persistence.RoleMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DataScopeServiceTest {
    @Mock
    private RoleMapper roleMapper;

    private DataScopeService service;

    @BeforeEach
    void setUp() {
        service = new DataScopeService(roleMapper);
        TenantPrincipal principal = new TenantPrincipal(7L, 3L, 11L, "tester", "hash", true, List.of());
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(principal, principal.getPassword(), List.of()));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldPreferAllScope() {
        when(roleMapper.findUserScopeTypes(3L, 7L, "foundation:user"))
                .thenReturn(List.of("SELF", "ALL"));

        ResolvedDataScope scope = service.resolve("foundation:user");

        assertThat(scope.type()).isEqualTo(ResolvedDataScope.ScopeType.ALL);
        assertThat(scope.organizationId()).isNull();
        assertThat(scope.userId()).isNull();
    }

    @Test
    void shouldResolveOrganizationScopeWithoutExecutingExpressions() {
        when(roleMapper.findUserScopeTypes(3L, 7L, "foundation:user"))
                .thenReturn(List.of("ORGANIZATION"));

        ResolvedDataScope scope = service.resolve("foundation:user");

        assertThat(scope.type()).isEqualTo(ResolvedDataScope.ScopeType.ORGANIZATION);
        assertThat(scope.organizationId()).isEqualTo(11L);
    }

    @Test
    void shouldDenyWhenNoScopeExists() {
        when(roleMapper.findUserScopeTypes(3L, 7L, "foundation:user")).thenReturn(List.of());

        assertThatThrownBy(() -> service.resolve("foundation:user"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("没有");
    }
}
