package com.tranyu.ltc.foundation.security;

import com.tranyu.ltc.foundation.error.BusinessException;
import com.tranyu.ltc.foundation.persistence.RoleMapper;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class DataScopeService {
    private final RoleMapper roleMapper;

    public DataScopeService(RoleMapper roleMapper) {
        this.roleMapper = roleMapper;
    }

    public ResolvedDataScope resolve(String resourceCode) {
        Object principalValue = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (!(principalValue instanceof TenantPrincipal principal)) {
            throw new BusinessException("DATA_SCOPE_DENIED", "无法确认当前用户的数据范围");
        }
        var scopeTypes = roleMapper.findUserScopeTypes(principal.tenantId(), principal.userId(), resourceCode);
        if (scopeTypes.contains("ALL")) {
            return new ResolvedDataScope(ResolvedDataScope.ScopeType.ALL, null, null);
        }
        if (scopeTypes.contains("ORGANIZATION")) {
            return new ResolvedDataScope(ResolvedDataScope.ScopeType.ORGANIZATION, principal.organizationId(), null);
        }
        if (scopeTypes.contains("SELF")) {
            return new ResolvedDataScope(ResolvedDataScope.ScopeType.SELF, null, principal.userId());
        }
        throw new BusinessException("DATA_SCOPE_DENIED", "当前用户没有该资源的数据访问范围");
    }
}
