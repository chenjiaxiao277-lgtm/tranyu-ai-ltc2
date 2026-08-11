package com.tranyu.ltc.metadata.definition.domain;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public record MetadataModel(@JsonFormat(shape = JsonFormat.Shape.STRING) Long id,
                            @JsonFormat(shape = JsonFormat.Shape.STRING) Long tenantId,
                            String modelCode, String modelName,
                            String modelType, String description, String status,
                            @JsonFormat(shape = JsonFormat.Shape.STRING) Long currentPublishedVersionId,
                            LocalDateTime createdAt,
                            LocalDateTime updatedAt) {
}
