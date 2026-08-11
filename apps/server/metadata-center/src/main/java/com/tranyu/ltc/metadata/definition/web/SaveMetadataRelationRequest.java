package com.tranyu.ltc.metadata.definition.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SaveMetadataRelationRequest(
        @NotBlank @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_]{1,63}$") String relationCode,
        @NotBlank @Size(max = 128) String relationName,
        @NotBlank String relationType,
        @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_]{1,63}$") String sourceFieldCode,
        @NotNull Long targetModelId,
        Long targetVersionId,
        @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_]{1,63}$") String targetFieldCode,
        @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_]{1,63}$") String displayFieldCode,
        Long inverseRelationId,
        @NotNull Boolean required,
        @NotBlank String deleteRule,
        Object config) {
}
