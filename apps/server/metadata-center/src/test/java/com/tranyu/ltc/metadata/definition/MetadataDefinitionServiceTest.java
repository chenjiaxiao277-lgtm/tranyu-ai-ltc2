package com.tranyu.ltc.metadata.definition;

import com.tranyu.ltc.foundation.context.TenantContext;
import com.tranyu.ltc.foundation.error.BusinessException;
import com.tranyu.ltc.metadata.definition.domain.MetadataField;
import com.tranyu.ltc.metadata.definition.domain.MetadataModel;
import com.tranyu.ltc.metadata.definition.domain.MetadataRelation;
import com.tranyu.ltc.metadata.definition.domain.MetadataVersion;
import com.tranyu.ltc.metadata.definition.persistence.MetadataFieldMapper;
import com.tranyu.ltc.metadata.definition.persistence.MetadataModelMapper;
import com.tranyu.ltc.metadata.definition.persistence.MetadataRelationMapper;
import com.tranyu.ltc.metadata.definition.persistence.MetadataVersionMapper;
import com.tranyu.ltc.metadata.definition.web.SaveMetadataRelationRequest;
import com.tranyu.ltc.metadata.validation.MetadataValidationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MetadataDefinitionServiceTest {
    private static final long TENANT_ID = 1L;
    private static final long SOURCE_MODEL_ID = 10L;
    private static final long SOURCE_VERSION_ID = 100L;
    private static final long TARGET_MODEL_ID = 20L;
    private static final long TARGET_VERSION_ID = 200L;

    @Mock private MetadataModelMapper modelMapper;
    @Mock private MetadataVersionMapper versionMapper;
    @Mock private MetadataFieldMapper fieldMapper;
    @Mock private MetadataRelationMapper relationMapper;
    @Mock private MetadataIdGenerator idGenerator;

    private MetadataDefinitionService service;

    @BeforeEach
    void setUp() {
        TenantContext.set(TENANT_ID);
        ObjectMapper objectMapper = new ObjectMapper();
        service = new MetadataDefinitionService(modelMapper, versionMapper, fieldMapper, relationMapper,
                new MetadataValidationService(objectMapper), idGenerator, objectMapper);

        when(modelMapper.findById(TENANT_ID, SOURCE_MODEL_ID)).thenReturn(model(SOURCE_MODEL_ID, "source"));
        when(modelMapper.findById(TENANT_ID, TARGET_MODEL_ID)).thenReturn(model(TARGET_MODEL_ID, "target"));
        when(versionMapper.findById(TENANT_ID, SOURCE_MODEL_ID, SOURCE_VERSION_ID))
                .thenReturn(version(SOURCE_MODEL_ID, SOURCE_VERSION_ID));
        when(versionMapper.findById(TENANT_ID, TARGET_MODEL_ID, TARGET_VERSION_ID))
                .thenReturn(version(TARGET_MODEL_ID, TARGET_VERSION_ID));
        when(relationMapper.findAll(anyLong(), anyLong(), anyLong())).thenReturn(List.of());
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void shouldAcceptNonUniqueReferenceAsOneToManyTargetBacklink() {
        MetadataField backlink = field(TARGET_MODEL_ID, TARGET_VERSION_ID, "customerId", "REFERENCE", false);
        when(fieldMapper.findAll(TENANT_ID, TARGET_MODEL_ID, TARGET_VERSION_ID)).thenReturn(List.of(backlink));
        when(idGenerator.nextId()).thenReturn(300L);
        when(relationMapper.findById(TENANT_ID, SOURCE_MODEL_ID, SOURCE_VERSION_ID, 300L))
                .thenReturn(relation(300L, SOURCE_MODEL_ID, SOURCE_VERSION_ID, "items", "ONE_TO_MANY",
                        null, TARGET_MODEL_ID, TARGET_VERSION_ID, "customerId", null));

        assertThatCode(() -> service.addRelation(SOURCE_MODEL_ID, SOURCE_VERSION_ID,
                request("items", "ONE_TO_MANY", null, "customerId", null), 9L))
                .doesNotThrowAnyException();

        verify(relationMapper).insert(300L, TENANT_ID, SOURCE_MODEL_ID, SOURCE_VERSION_ID,
                "items", "items", "ONE_TO_MANY", null, TARGET_MODEL_ID, TARGET_VERSION_ID,
                "customerId", null, null, false, "RESTRICT", null, 9L);
    }

    @Test
    void shouldRejectNonReferenceOneToManyTargetBacklink() {
        MetadataField backlink = field(TARGET_MODEL_ID, TARGET_VERSION_ID, "customerId", "TEXT", false);
        when(fieldMapper.findAll(TENANT_ID, TARGET_MODEL_ID, TARGET_VERSION_ID)).thenReturn(List.of(backlink));

        assertThatThrownBy(() -> service.addRelation(SOURCE_MODEL_ID, SOURCE_VERSION_ID,
                request("items", "ONE_TO_MANY", null, "customerId", null), 9L))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo("METADATA_RELATION_TARGET_BACKLINK_TYPE_INVALID");

        verify(relationMapper, never()).insert(anyLong(), anyLong(), anyLong(), anyLong(), any(), any(), any(),
                any(), anyLong(), any(), any(), any(), any(), any(Boolean.class), any(), any(), anyLong());
    }

    @Test
    void shouldAtomicallyUnbindPreviousInverseAndBindNewInverseOnUpdate() {
        MetadataField sourceField = field(SOURCE_MODEL_ID, SOURCE_VERSION_ID, "customerId", "REFERENCE", false);
        when(fieldMapper.findAll(TENANT_ID, SOURCE_MODEL_ID, SOURCE_VERSION_ID)).thenReturn(List.of(sourceField));
        when(fieldMapper.findAll(TENANT_ID, TARGET_MODEL_ID, TARGET_VERSION_ID)).thenReturn(List.of());
        MetadataRelation existing = relation(300L, SOURCE_MODEL_ID, SOURCE_VERSION_ID, "customer", "MANY_TO_ONE",
                "customerId", TARGET_MODEL_ID, TARGET_VERSION_ID, "id", 400L);
        MetadataRelation newInverse = relation(500L, TARGET_MODEL_ID, TARGET_VERSION_ID, "items", "ONE_TO_MANY",
                null, SOURCE_MODEL_ID, SOURCE_VERSION_ID, "customerId", null);
        when(relationMapper.findById(TENANT_ID, SOURCE_MODEL_ID, SOURCE_VERSION_ID, 300L)).thenReturn(existing);
        when(relationMapper.findByTenantAndId(TENANT_ID, 500L)).thenReturn(newInverse);

        service.updateRelation(SOURCE_MODEL_ID, SOURCE_VERSION_ID, 300L,
                request("customer", "MANY_TO_ONE", "customerId", "id", 500L), 9L);

        var orderedUpdates = inOrder(relationMapper);
        orderedUpdates.verify(relationMapper).updateInverseRelation(TENANT_ID, 400L, null, 9L);
        orderedUpdates.verify(relationMapper).updateInverseRelation(TENANT_ID, 500L, 300L, 9L);
        orderedUpdates.verify(relationMapper).update(TENANT_ID, SOURCE_MODEL_ID, SOURCE_VERSION_ID, 300L,
                "customer", "MANY_TO_ONE", "customerId", TARGET_MODEL_ID, TARGET_VERSION_ID,
                "id", null, 500L, false, "RESTRICT", null, 9L);
    }

    private SaveMetadataRelationRequest request(String code, String type, String sourceFieldCode,
                                                String targetFieldCode, Long inverseRelationId) {
        return new SaveMetadataRelationRequest(code, code, type, sourceFieldCode, TARGET_MODEL_ID,
                TARGET_VERSION_ID, targetFieldCode, null, inverseRelationId, false, "RESTRICT", null);
    }

    private MetadataModel model(long id, String code) {
        return new MetadataModel(id, TENANT_ID, code, code, "BUSINESS", null, "DRAFT", null, null, null);
    }

    private MetadataVersion version(long modelId, long versionId) {
        return new MetadataVersion(versionId, TENANT_ID, modelId, 1, "DRAFT", null, null, null, null, null);
    }

    private MetadataField field(long modelId, long versionId, String code, String type, boolean unique) {
        return new MetadataField(1L, TENANT_ID, modelId, versionId, code, code, type,
                false, unique, true, "NONE", null, null, null, null, 0, null, null);
    }

    private MetadataRelation relation(long id, long modelId, long versionId, String code, String type,
                                      String sourceFieldCode, long targetModelId, Long targetVersionId,
                                      String targetFieldCode, Long inverseRelationId) {
        return new MetadataRelation(id, TENANT_ID, modelId, versionId, code, code, type, sourceFieldCode,
                targetModelId, targetVersionId, targetFieldCode, null, inverseRelationId,
                false, "RESTRICT", null, null, null);
    }
}
