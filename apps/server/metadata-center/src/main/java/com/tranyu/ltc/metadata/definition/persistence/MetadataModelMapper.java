package com.tranyu.ltc.metadata.definition.persistence;

import com.tranyu.ltc.metadata.definition.domain.MetadataModel;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface MetadataModelMapper {
    @Select("""
            <script>
            SELECT id, tenant_id, model_code, model_name, model_type, description, status,
                   current_published_version_id, created_at, updated_at
              FROM l_meta_model
             WHERE tenant_id = #{tenantId} AND deleted = 0
             <if test="keyword != null and keyword != ''">
               AND (model_code LIKE CONCAT('%', #{keyword}, '%')
                    OR model_name LIKE CONCAT('%', #{keyword}, '%'))
             </if>
             <if test="status == 'DRAFT'">
               AND status = 'ACTIVE' AND current_published_version_id IS NULL
             </if>
             <if test="status == 'PUBLISHED'">
               AND status = 'ACTIVE' AND current_published_version_id IS NOT NULL
             </if>
             <if test="status == 'INACTIVE'">
               AND status = 'INACTIVE'
             </if>
             ORDER BY updated_at DESC, id DESC
             LIMIT #{offset}, #{pageSize}
            </script>
            """)
    List<MetadataModel> findPage(@Param("tenantId") long tenantId,
                                 @Param("keyword") String keyword,
                                 @Param("status") String status,
                                 @Param("offset") long offset,
                                 @Param("pageSize") int pageSize);

    @Select("""
            <script>
            SELECT COUNT(*)
              FROM l_meta_model
             WHERE tenant_id = #{tenantId} AND deleted = 0
             <if test="keyword != null and keyword != ''">
               AND (model_code LIKE CONCAT('%', #{keyword}, '%')
                    OR model_name LIKE CONCAT('%', #{keyword}, '%'))
             </if>
             <if test="status == 'DRAFT'">
               AND status = 'ACTIVE' AND current_published_version_id IS NULL
             </if>
             <if test="status == 'PUBLISHED'">
               AND status = 'ACTIVE' AND current_published_version_id IS NOT NULL
             </if>
             <if test="status == 'INACTIVE'">
               AND status = 'INACTIVE'
             </if>
            </script>
            """)
    long count(@Param("tenantId") long tenantId, @Param("keyword") String keyword,
               @Param("status") String status);

    @Select("""
            SELECT id, tenant_id, model_code, model_name, model_type, description, status,
                   current_published_version_id, created_at, updated_at
              FROM l_meta_model
             WHERE tenant_id = #{tenantId} AND id = #{modelId} AND deleted = 0
            """)
    MetadataModel findById(@Param("tenantId") long tenantId, @Param("modelId") long modelId);

    @Select("""
            SELECT COUNT(*)
              FROM l_meta_model
             WHERE tenant_id = #{tenantId} AND model_code = #{modelCode} AND deleted = 0
            """)
    int countByCode(@Param("tenantId") long tenantId, @Param("modelCode") String modelCode);

    @Insert("""
            INSERT INTO l_meta_model
                (id, tenant_id, model_code, model_name, model_type, description, status,
                 current_published_version_id, created_by, updated_by)
            VALUES
                (#{id}, #{tenantId}, #{modelCode}, #{modelName}, 'EXTENSION', #{description},
                 'ACTIVE', NULL, #{operatorId}, #{operatorId})
            """)
    int insert(@Param("id") long id, @Param("tenantId") long tenantId,
               @Param("modelCode") String modelCode, @Param("modelName") String modelName,
               @Param("description") String description, @Param("operatorId") long operatorId);
}
