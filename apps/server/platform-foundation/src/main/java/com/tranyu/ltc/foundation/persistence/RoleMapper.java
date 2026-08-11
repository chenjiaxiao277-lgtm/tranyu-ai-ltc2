package com.tranyu.ltc.foundation.persistence;

import com.tranyu.ltc.foundation.domain.DataPermission;
import com.tranyu.ltc.foundation.domain.Role;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface RoleMapper {
    @Select("""
            SELECT id, tenant_id, role_code, role_name, status
              FROM l_role
             WHERE tenant_id = #{tenantId} AND deleted = 0
             ORDER BY id
            """)
    List<Role> findAll(@Param("tenantId") long tenantId);

    @Select("""
            SELECT id, tenant_id, role_id, resource_code, scope_type, scope_expression
              FROM l_data_permission
             WHERE tenant_id = #{tenantId} AND deleted = 0
             ORDER BY role_id, resource_code
            """)
    List<DataPermission> findDataPermissions(@Param("tenantId") long tenantId);

    @Select("""
            SELECT DISTINCT dp.scope_type
              FROM l_user_role ur
              JOIN l_data_permission dp
                ON dp.tenant_id = ur.tenant_id AND dp.role_id = ur.role_id AND dp.deleted = 0
             WHERE ur.tenant_id = #{tenantId}
               AND ur.user_id = #{userId}
               AND dp.resource_code = #{resourceCode}
            """)
    List<String> findUserScopeTypes(@Param("tenantId") long tenantId,
                                    @Param("userId") long userId,
                                    @Param("resourceCode") String resourceCode);
}
