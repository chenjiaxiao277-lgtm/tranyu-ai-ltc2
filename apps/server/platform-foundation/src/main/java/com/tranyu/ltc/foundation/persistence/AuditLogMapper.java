package com.tranyu.ltc.foundation.persistence;

import com.tranyu.ltc.foundation.domain.AuditLog;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface AuditLogMapper {
    @Insert("""
            INSERT INTO l_audit_log
                (tenant_id, operator_id, request_id, action, resource_type, resource_id,
                 result, client_ip, duration_ms, created_at)
            VALUES
                (#{tenantId}, #{operatorId}, #{requestId}, #{action}, #{resourceType}, #{resourceId},
                 #{result}, #{clientIp}, #{durationMs}, CURRENT_TIMESTAMP)
            """)
    void insert(@Param("tenantId") long tenantId,
                @Param("operatorId") Long operatorId,
                @Param("requestId") String requestId,
                @Param("action") String action,
                @Param("resourceType") String resourceType,
                @Param("resourceId") String resourceId,
                @Param("result") String result,
                @Param("clientIp") String clientIp,
                @Param("durationMs") long durationMs);

    @Select("""
            SELECT id, tenant_id, operator_id, request_id, action, resource_type, resource_id,
                   result, client_ip, duration_ms, created_at
              FROM l_audit_log
             WHERE tenant_id = #{tenantId}
             ORDER BY id DESC
             LIMIT #{pageSize}
            """)
    List<AuditLog> findRecent(@Param("tenantId") long tenantId, @Param("pageSize") int pageSize);
}
