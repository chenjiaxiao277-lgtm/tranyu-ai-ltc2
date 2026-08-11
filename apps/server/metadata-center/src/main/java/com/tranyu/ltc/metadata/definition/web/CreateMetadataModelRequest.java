package com.tranyu.ltc.metadata.definition.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateMetadataModelRequest(
        @NotBlank
        @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_]{1,63}$")
        String modelCode,
        @NotBlank @Size(max = 128) String modelName,
        @Size(max = 512) String description) {
}
