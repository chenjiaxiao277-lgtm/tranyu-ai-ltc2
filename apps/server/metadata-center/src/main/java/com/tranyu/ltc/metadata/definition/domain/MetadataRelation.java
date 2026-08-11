package com.tranyu.ltc.metadata.definition.domain;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public record MetadataRelation(@JsonFormat(shape = JsonFormat.Shape.STRING) Long id,
                               @JsonFormat(shape = JsonFormat.Shape.STRING) Long tenantId,
                               @JsonFormat(shape = JsonFormat.Shape.STRING) Long modelId,
                               @JsonFormat(shape = JsonFormat.Shape.STRING) Long versionId,
                               String relationCode, String relationName, String relationType,
                               String sourceFieldCode,
                               @JsonFormat(shape = JsonFormat.Shape.STRING) Long targetModelId,
                               @JsonFormat(shape = JsonFormat.Shape.STRING) Long targetVersionId,
                               String targetFieldCode, String displayFieldCode,
                               @JsonFormat(shape = JsonFormat.Shape.STRING) Long inverseRelationId,
                               Boolean requiredFlag, String deleteRule, String configJson,
                               LocalDateTime createdAt, LocalDateTime updatedAt) {
}
