package com.tranyu.ltc.metadata.definition.web;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SaveMetadataFieldRequest(
        @NotBlank
        @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_]{1,63}$")
        String fieldCode,
        @NotBlank @Size(max = 128) String fieldName,
        @NotBlank String fieldType,
        @NotNull Boolean required,
        @NotNull Boolean unique,
        @NotNull Boolean searchable,
        @NotBlank String sensitiveLevel,
        Object defaultValue,
        Object validation,
        Object display,
        Object semantic,
        @NotNull @Min(0) Integer sortOrder) {
}
