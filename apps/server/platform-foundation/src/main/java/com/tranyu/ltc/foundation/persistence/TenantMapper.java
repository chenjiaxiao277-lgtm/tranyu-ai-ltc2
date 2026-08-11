package com.tranyu.ltc.foundation.persistence;

import com.tranyu.ltc.foundation.domain.Tenant;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface TenantMapper {
    @Select("""
            SELECT id, tenant_code, tenant_name, status
              FROM l_tenant
             WHERE id = #{tenantId} AND deleted = 0
            """)
    Tenant findById(@Param("tenantId") long tenantId);
}
