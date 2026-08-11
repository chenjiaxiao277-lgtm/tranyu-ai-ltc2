package com.tranyu.ltc.metadata.definition.persistence;

import com.tranyu.ltc.metadata.definition.domain.MetadataRelation;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface MetadataRelationMapper {
    String COLUMNS = """
            id, tenant_id, model_id, version_id, relation_code, relation_name, relation_type,
            source_field_code, target_model_id, target_version_id, target_field_code,
            display_field_code, inverse_relation_id, required_flag, delete_rule,
            CAST(config_json AS CHAR) AS config_json,
            created_at, updated_at
            """;

    @Select("SELECT " + COLUMNS + " FROM l_meta_relation WHERE tenant_id = #{tenantId} "
            + "AND model_id = #{modelId} AND version_id = #{versionId} AND deleted = 0 ORDER BY id")
    List<MetadataRelation> findAll(@Param("tenantId") long tenantId,
                                   @Param("modelId") long modelId,
                                   @Param("versionId") long versionId);

    @Select("SELECT " + COLUMNS + " FROM l_meta_relation WHERE tenant_id = #{tenantId} "
            + "AND model_id = #{modelId} AND version_id = #{versionId} "
            + "AND id = #{relationId} AND deleted = 0")
    MetadataRelation findById(@Param("tenantId") long tenantId,
                              @Param("modelId") long modelId,
                              @Param("versionId") long versionId,
                              @Param("relationId") long relationId);

    @Select("SELECT " + COLUMNS + " FROM l_meta_relation WHERE tenant_id = #{tenantId} "
            + "AND id = #{relationId} AND deleted = 0")
    MetadataRelation findByTenantAndId(@Param("tenantId") long tenantId,
                                       @Param("relationId") long relationId);

    @Select("SELECT COUNT(*) FROM l_meta_relation WHERE tenant_id = #{tenantId} "
            + "AND version_id = #{versionId} AND relation_code = #{relationCode} AND deleted = 0")
    int countByCode(@Param("tenantId") long tenantId,
                    @Param("versionId") long versionId,
                    @Param("relationCode") String relationCode);

    @Select("""
            SELECT COUNT(*) FROM l_meta_relation
             WHERE tenant_id = #{tenantId} AND version_id = #{versionId}
               AND source_field_code = #{sourceFieldCode} AND deleted = 0
               AND (#{relationId} IS NULL OR id != #{relationId})
            """)
    int countSourceFieldBindings(@Param("tenantId") long tenantId,
                                 @Param("versionId") long versionId,
                                 @Param("sourceFieldCode") String sourceFieldCode,
                                 @Param("relationId") Long relationId);

    @Insert("""
            INSERT INTO l_meta_relation
                (id, tenant_id, model_id, version_id, relation_code, relation_name, relation_type,
                 source_field_code, target_model_id, target_version_id, target_field_code,
                 display_field_code, inverse_relation_id, required_flag, delete_rule, config_json,
                 created_by, updated_by)
            VALUES
                (#{id}, #{tenantId}, #{modelId}, #{versionId}, #{relationCode}, #{relationName},
                 #{relationType}, #{sourceFieldCode}, #{targetModelId}, #{targetVersionId},
                 #{targetFieldCode}, #{displayFieldCode}, #{inverseRelationId}, #{required},
                 #{deleteRule}, #{configJson},
                 #{operatorId}, #{operatorId})
            """)
    int insert(@Param("id") long id, @Param("tenantId") long tenantId,
               @Param("modelId") long modelId, @Param("versionId") long versionId,
               @Param("relationCode") String relationCode, @Param("relationName") String relationName,
               @Param("relationType") String relationType, @Param("sourceFieldCode") String sourceFieldCode,
               @Param("targetModelId") long targetModelId, @Param("targetVersionId") Long targetVersionId,
               @Param("targetFieldCode") String targetFieldCode,
               @Param("displayFieldCode") String displayFieldCode,
               @Param("inverseRelationId") Long inverseRelationId,
               @Param("required") boolean required, @Param("deleteRule") String deleteRule,
               @Param("configJson") String configJson, @Param("operatorId") long operatorId);

    @Update("""
            UPDATE l_meta_relation
               SET relation_name = #{relationName}, relation_type = #{relationType},
                   source_field_code = #{sourceFieldCode}, target_model_id = #{targetModelId},
                   target_version_id = #{targetVersionId}, target_field_code = #{targetFieldCode},
                   display_field_code = #{displayFieldCode}, inverse_relation_id = #{inverseRelationId},
                   required_flag = #{required},
                   delete_rule = #{deleteRule}, config_json = #{configJson},
                   updated_by = #{operatorId}, updated_at = CURRENT_TIMESTAMP(3)
             WHERE tenant_id = #{tenantId} AND model_id = #{modelId}
               AND version_id = #{versionId} AND id = #{relationId} AND deleted = 0
            """)
    int update(@Param("tenantId") long tenantId, @Param("modelId") long modelId,
               @Param("versionId") long versionId, @Param("relationId") long relationId,
               @Param("relationName") String relationName, @Param("relationType") String relationType,
               @Param("sourceFieldCode") String sourceFieldCode, @Param("targetModelId") long targetModelId,
               @Param("targetVersionId") Long targetVersionId,
               @Param("targetFieldCode") String targetFieldCode,
               @Param("displayFieldCode") String displayFieldCode,
               @Param("inverseRelationId") Long inverseRelationId,
               @Param("required") boolean required, @Param("deleteRule") String deleteRule,
               @Param("configJson") String configJson, @Param("operatorId") long operatorId);

    @Update("""
            UPDATE l_meta_relation
               SET inverse_relation_id = #{inverseRelationId}, updated_by = #{operatorId},
                   updated_at = CURRENT_TIMESTAMP(3)
             WHERE tenant_id = #{tenantId} AND id = #{relationId} AND deleted = 0
            """)
    int updateInverseRelation(@Param("tenantId") long tenantId,
                              @Param("relationId") long relationId,
                              @Param("inverseRelationId") Long inverseRelationId,
                              @Param("operatorId") long operatorId);

    @Update("""
            UPDATE l_meta_relation
               SET deleted = 1, updated_by = #{operatorId}, updated_at = CURRENT_TIMESTAMP(3)
             WHERE tenant_id = #{tenantId} AND model_id = #{modelId}
               AND version_id = #{versionId} AND id = #{relationId} AND deleted = 0
            """)
    int softDelete(@Param("tenantId") long tenantId, @Param("modelId") long modelId,
                   @Param("versionId") long versionId, @Param("relationId") long relationId,
                   @Param("operatorId") long operatorId);
}
