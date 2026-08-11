package com.tranyu.ltc.metadata.definition.domain;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public record MetadataVersion(@JsonFormat(shape = JsonFormat.Shape.STRING) Long id,
                              @JsonFormat(shape = JsonFormat.Shape.STRING) Long tenantId,
                              @JsonFormat(shape = JsonFormat.Shape.STRING) Long modelId,
                              Integer versionNo, String status,
                              @JsonFormat(shape = JsonFormat.Shape.STRING) Long basedOnVersionId,
                              String changeSummary,
                              String definitionHash, LocalDateTime createdAt,
                              LocalDateTime updatedAt) {
}
