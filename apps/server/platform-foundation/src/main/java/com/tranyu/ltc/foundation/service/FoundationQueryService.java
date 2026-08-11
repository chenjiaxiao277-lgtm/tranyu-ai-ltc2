package com.tranyu.ltc.foundation.service;

import com.tranyu.ltc.foundation.api.PageResponse;
import com.tranyu.ltc.foundation.context.TenantContext;
import com.tranyu.ltc.foundation.domain.AuditLog;
import com.tranyu.ltc.foundation.domain.DataPermission;
import com.tranyu.ltc.foundation.domain.Organization;
import com.tranyu.ltc.foundation.domain.Role;
import com.tranyu.ltc.foundation.domain.Tenant;
import com.tranyu.ltc.foundation.domain.UserAccount;
import com.tranyu.ltc.foundation.error.BusinessException;
import com.tranyu.ltc.foundation.persistence.AuditLogMapper;
import com.tranyu.ltc.foundation.persistence.OrganizationMapper;
import com.tranyu.ltc.foundation.persistence.RoleMapper;
import com.tranyu.ltc.foundation.persistence.TenantMapper;
import com.tranyu.ltc.foundation.persistence.UserMapper;
import com.tranyu.ltc.foundation.security.DataScopeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class FoundationQueryService {
    private final TenantMapper tenantMapper;
    private final OrganizationMapper organizationMapper;
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final AuditLogMapper auditLogMapper;
    private final DataScopeService dataScopeService;

    public FoundationQueryService(TenantMapper tenantMapper, OrganizationMapper organizationMapper,
                                  UserMapper userMapper, RoleMapper roleMapper, AuditLogMapper auditLogMapper,
                                  DataScopeService dataScopeService) {
        this.tenantMapper = tenantMapper;
        this.organizationMapper = organizationMapper;
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.auditLogMapper = auditLogMapper;
        this.dataScopeService = dataScopeService;
    }

    public Tenant currentTenant() {
        Tenant tenant = tenantMapper.findById(TenantContext.requireTenantId());
        if (tenant == null) {
            throw new BusinessException("TENANT_NOT_FOUND", "租户不存在或已停用");
        }
        return tenant;
    }

    public List<Organization> organizations() {
        return organizationMapper.findAll(TenantContext.requireTenantId());
    }

    public PageResponse<UserAccount> users(int page, int pageSize) {
        int safePage = Math.max(page, 1);
        int safePageSize = Math.min(Math.max(pageSize, 1), 100);
        long tenantId = TenantContext.requireTenantId();
        var scope = dataScopeService.resolve("foundation:user");
        return new PageResponse<>(userMapper.findPage(tenantId, scope.organizationId(), scope.userId(),
                (long) (safePage - 1) * safePageSize, safePageSize),
                userMapper.count(tenantId, scope.organizationId(), scope.userId()), safePage, safePageSize);
    }

    public List<Role> roles() {
        return roleMapper.findAll(TenantContext.requireTenantId());
    }

    public List<DataPermission> dataPermissions() {
        return roleMapper.findDataPermissions(TenantContext.requireTenantId());
    }

    public List<AuditLog> recentAudits(int size) {
        return auditLogMapper.findRecent(TenantContext.requireTenantId(), Math.min(Math.max(size, 1), 100));
    }
}
