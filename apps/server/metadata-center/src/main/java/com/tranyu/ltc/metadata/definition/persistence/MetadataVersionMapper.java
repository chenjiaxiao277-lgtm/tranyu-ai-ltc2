package com.tranyu.ltc.metadata.definition.persistence;

import com.tranyu.ltc.metadata.definition.domain.MetadataVersion;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface MetadataVersionMapper {
    @Select("""
            SELECT id, tenant_id, model_id, version_no, status, based_on_version_id,
                   change_summary, definition_hash, created_at, updated_at
              FROM l_meta_version
             WHERE tenant_id = #{tenantId} AND model_id = #{modelId}
               AND id = #{versionId} AND deleted = 0
            """)
    MetadataVersion findById(@Param("tenantId") long tenantId,
                             @Param("modelId") long modelId,
                             @Param("versionId") long versionId);

    @Select("""
            SELECT id, tenant_id, model_id, version_no, status, based_on_version_id,
                   change_summary, definition_hash, created_at, updated_at
              FROM l_meta_version
             WHERE tenant_id = #{tenantId} AND model_id = #{modelId}
               AND status = 'DRAFT' AND deleted = 0
             ORDER BY version_no DESC
             LIMIT 1
            """)
    MetadataVersion findDraft(@Param("tenantId") long tenantId, @Param("modelId") long modelId);

    @Insert("""
            INSERT INTO l_meta_version
                (id, tenant_id, model_id, version_no, status, based_on_version_id,
                 change_summary, created_by, updated_by)
            VALUES
                (#{id}, #{tenantId}, #{modelId}, #{versionNo}, 'DRAFT', #{basedOnVersionId},
                 #{changeSummary}, #{operatorId}, #{operatorId})
            """)
    int insert(@Param("id") long id, @Param("tenantId") long tenantId,
               @Param("modelId") long modelId, @Param("versionNo") int versionNo,
               @Param("basedOnVersionId") Long basedOnVersionId,
               @Param("changeSummary") String changeSummary,
               @Param("operatorId") long operatorId);
}
