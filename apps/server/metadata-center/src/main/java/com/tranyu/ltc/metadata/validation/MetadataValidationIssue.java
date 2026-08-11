package com.tranyu.ltc.metadata.validation;

public record MetadataValidationIssue(String level, String code, String path, String message) {
}
