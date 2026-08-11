package com.tranyu.ltc.metadata.definition.domain;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public record MetadataField(@JsonFormat(shape = JsonFormat.Shape.STRING) Long id,
                            @JsonFormat(shape = JsonFormat.Shape.STRING) Long tenantId,
                            @JsonFormat(shape = JsonFormat.Shape.STRING) Long modelId,
                            @JsonFormat(shape = JsonFormat.Shape.STRING) Long versionId,
                            String fieldCode, String fieldName, String fieldType,
                            Boolean requiredFlag, Boolean uniqueFlag, Boolean searchableFlag,
                            String sensitiveLevel, String defaultValueJson, String validationJson,
                            String displayJson, String semanticJson, Integer sortOrder, LocalDateTime createdAt,
                            LocalDateTime updatedAt) {
}
