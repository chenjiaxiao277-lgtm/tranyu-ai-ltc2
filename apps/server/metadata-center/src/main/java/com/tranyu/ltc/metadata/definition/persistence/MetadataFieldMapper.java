package com.tranyu.ltc.metadata.definition.persistence;

import com.tranyu.ltc.metadata.definition.domain.MetadataField;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface MetadataFieldMapper {
    @Select("""
            SELECT id, tenant_id, model_id, version_id, field_code, field_name, field_type,
                   required_flag, unique_flag, searchable_flag, sensitive_level,
                   CAST(default_value_json AS CHAR) AS default_value_json,
                   CAST(validation_json AS CHAR) AS validation_json,
                   CAST(display_json AS CHAR) AS display_json,
                   CAST(semantic_json AS CHAR) AS semantic_json,
                   sort_order, created_at, updated_at
              FROM l_meta_field
             WHERE tenant_id = #{tenantId} AND model_id = #{modelId}
               AND version_id = #{versionId} AND deleted = 0
             ORDER BY sort_order, id
            """)
    List<MetadataField> findAll(@Param("tenantId") long tenantId,
                                @Param("modelId") long modelId,
                                @Param("versionId") long versionId);

    @Select("""
            SELECT id, tenant_id, model_id, version_id, field_code, field_name, field_type,
                   required_flag, unique_flag, searchable_flag, sensitive_level,
                   CAST(default_value_json AS CHAR) AS default_value_json,
                   CAST(validation_json AS CHAR) AS validation_json,
                   CAST(display_json AS CHAR) AS display_json,
                   CAST(semantic_json AS CHAR) AS semantic_json,
                   sort_order, created_at, updated_at
              FROM l_meta_field
             WHERE tenant_id = #{tenantId} AND model_id = #{modelId}
               AND version_id = #{versionId} AND id = #{fieldId} AND deleted = 0
            """)
    MetadataField findById(@Param("tenantId") long tenantId,
                           @Param("modelId") long modelId,
                           @Param("versionId") long versionId,
                           @Param("fieldId") long fieldId);

    @Select("""
            SELECT COUNT(*)
              FROM l_meta_field
             WHERE tenant_id = #{tenantId} AND version_id = #{versionId}
               AND field_code = #{fieldCode} AND deleted = 0
            """)
    int countByCode(@Param("tenantId") long tenantId,
                    @Param("versionId") long versionId,
                    @Param("fieldCode") String fieldCode);

    @Insert("""
            INSERT INTO l_meta_field
                (id, tenant_id, model_id, version_id, field_code, field_name, field_type,
                 required_flag, unique_flag, searchable_flag, sensitive_level,
                 default_value_json, validation_json, display_json, semantic_json, sort_order,
                 created_by, updated_by)
            VALUES
                (#{id}, #{tenantId}, #{modelId}, #{versionId}, #{fieldCode}, #{fieldName},
                 #{fieldType}, #{required}, #{unique}, #{searchable}, #{sensitiveLevel},
                 #{defaultValueJson}, #{validationJson}, #{displayJson}, #{semanticJson}, #{sortOrder},
                 #{operatorId}, #{operatorId})
            """)
    int insert(@Param("id") long id, @Param("tenantId") long tenantId,
               @Param("modelId") long modelId, @Param("versionId") long versionId,
               @Param("fieldCode") String fieldCode, @Param("fieldName") String fieldName,
               @Param("fieldType") String fieldType, @Param("required") boolean required,
               @Param("unique") boolean unique, @Param("searchable") boolean searchable,
               @Param("sensitiveLevel") String sensitiveLevel,
               @Param("defaultValueJson") String defaultValueJson,
               @Param("validationJson") String validationJson,
               @Param("displayJson") String displayJson, @Param("semanticJson") String semanticJson,
               @Param("sortOrder") int sortOrder,
               @Param("operatorId") long operatorId);

    @Update("""
            UPDATE l_meta_field
               SET field_name = #{fieldName}, field_type = #{fieldType},
                   required_flag = #{required}, unique_flag = #{unique},
                   searchable_flag = #{searchable}, sensitive_level = #{sensitiveLevel},
                   default_value_json = #{defaultValueJson}, validation_json = #{validationJson},
                   display_json = #{displayJson}, semantic_json = #{semanticJson}, sort_order = #{sortOrder},
                   updated_by = #{operatorId}, updated_at = CURRENT_TIMESTAMP(3)
             WHERE tenant_id = #{tenantId} AND model_id = #{modelId}
               AND version_id = #{versionId} AND id = #{fieldId} AND deleted = 0
            """)
    int update(@Param("tenantId") long tenantId, @Param("modelId") long modelId,
               @Param("versionId") long versionId, @Param("fieldId") long fieldId,
               @Param("fieldName") String fieldName, @Param("fieldType") String fieldType,
               @Param("required") boolean required, @Param("unique") boolean unique,
               @Param("searchable") boolean searchable,
               @Param("sensitiveLevel") String sensitiveLevel,
               @Param("defaultValueJson") String defaultValueJson,
               @Param("validationJson") String validationJson,
               @Param("displayJson") String displayJson, @Param("semanticJson") String semanticJson,
               @Param("sortOrder") int sortOrder,
               @Param("operatorId") long operatorId);
}
