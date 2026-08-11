package com.tranyu.ltc.metadata.definition.domain;

import java.util.List;

public record MetadataModelDetail(MetadataModel model, MetadataVersion version,
                                  List<MetadataField> fields, List<MetadataRelation> relations) {
    public MetadataModelDetail {
        fields = List.copyOf(fields);
        relations = List.copyOf(relations);
    }
}
