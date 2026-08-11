package com.tranyu.ltc.metadata.definition;

import com.tranyu.ltc.metadata.definition.web.SaveMetadataRelationRequest;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

class MetadataDefinitionTransactionTest {
    @Test
    void relationWritesShouldKeepExplicitTransactionBoundaries() throws NoSuchMethodException {
        assertThat(MetadataDefinitionService.class.getMethod("addRelation", long.class, long.class,
                SaveMetadataRelationRequest.class, long.class).getAnnotation(Transactional.class)).isNotNull();
        assertThat(MetadataDefinitionService.class.getMethod("updateRelation", long.class, long.class, long.class,
                SaveMetadataRelationRequest.class, long.class).getAnnotation(Transactional.class)).isNotNull();
        assertThat(MetadataDefinitionService.class.getMethod("deleteRelation", long.class, long.class, long.class,
                long.class).getAnnotation(Transactional.class)).isNotNull();
    }
}
