package com.tranyu.ltc.foundation.persistence;

import com.tranyu.ltc.foundation.domain.Organization;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface OrganizationMapper {
    @Select("""
            SELECT id, tenant_id, parent_id, organization_code, organization_name, organization_type, status
              FROM l_organization
             WHERE tenant_id = #{tenantId} AND deleted = 0
             ORDER BY sort_order, id
            """)
    List<Organization> findAll(@Param("tenantId") long tenantId);
}
