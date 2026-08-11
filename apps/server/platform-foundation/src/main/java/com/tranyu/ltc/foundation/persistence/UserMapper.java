package com.tranyu.ltc.foundation.persistence;

import com.tranyu.ltc.foundation.domain.UserAccount;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserMapper {
    @Select("""
            <script>
            SELECT id, tenant_id, organization_id, username, display_name,
                   CASE WHEN mobile IS NULL OR mobile = '' THEN NULL ELSE CONCAT(LEFT(mobile, 3), '****', RIGHT(mobile, 4)) END AS mobile_masked,
                   CASE WHEN email IS NULL OR email = '' THEN NULL ELSE CONCAT(LEFT(email, 2), '***@', SUBSTRING_INDEX(email, '@', -1)) END AS email_masked,
                   status
             FROM l_user
             WHERE tenant_id = #{tenantId} AND deleted = 0
             <if test="organizationId != null">AND organization_id = #{organizationId}</if>
             <if test="userId != null">AND id = #{userId}</if>
             ORDER BY id DESC
             LIMIT #{offset}, #{pageSize}
            </script>
            """)
    List<UserAccount> findPage(@Param("tenantId") long tenantId,
                               @Param("organizationId") Long organizationId,
                               @Param("userId") Long userId,
                               @Param("offset") long offset,
                               @Param("pageSize") int pageSize);

    @Select("""
            <script>
            SELECT COUNT(*) FROM l_user
             WHERE tenant_id = #{tenantId} AND deleted = 0
             <if test="organizationId != null">AND organization_id = #{organizationId}</if>
             <if test="userId != null">AND id = #{userId}</if>
            </script>
            """)
    long count(@Param("tenantId") long tenantId,
               @Param("organizationId") Long organizationId,
               @Param("userId") Long userId);

    @Select("""
            SELECT id, tenant_id, organization_id, username, password_hash, display_name, status
              FROM l_user
             WHERE tenant_id = #{tenantId} AND username = #{username} AND deleted = 0
            """)
    UserCredential findCredential(@Param("tenantId") long tenantId, @Param("username") String username);

    @Select("""
            SELECT p.permission_code
              FROM l_user_role ur
              JOIN l_role_permission rp ON rp.tenant_id = ur.tenant_id AND rp.role_id = ur.role_id
              JOIN l_permission p ON p.id = rp.permission_id AND p.deleted = 0
             WHERE ur.tenant_id = #{tenantId} AND ur.user_id = #{userId}
            """)
    List<String> findPermissionCodes(@Param("tenantId") long tenantId, @Param("userId") long userId);
}
