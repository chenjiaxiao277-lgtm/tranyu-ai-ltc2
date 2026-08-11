package com.tranyu.ltc.metadata.validation;

import java.util.List;

public record MetadataValidationResult(boolean valid, List<MetadataValidationIssue> issues) {
    public MetadataValidationResult {
        issues = List.copyOf(issues);
    }
}
