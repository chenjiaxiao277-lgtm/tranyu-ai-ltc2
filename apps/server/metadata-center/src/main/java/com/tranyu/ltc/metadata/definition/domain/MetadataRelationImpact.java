package com.tranyu.ltc.metadata.definition.domain;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.util.List;

public record MetadataRelationImpact(
        @JsonFormat(shape = JsonFormat.Shape.STRING) Long relationId,
        MetadataRelation inverseRelation,
        List<MetadataField> dependentFields,
        boolean deletable) {
}
