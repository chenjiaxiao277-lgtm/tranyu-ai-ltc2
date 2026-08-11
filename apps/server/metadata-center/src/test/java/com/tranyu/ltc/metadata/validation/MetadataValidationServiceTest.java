package com.tranyu.ltc.metadata.validation;

import com.tranyu.ltc.metadata.definition.domain.MetadataField;
import com.tranyu.ltc.metadata.definition.domain.MetadataRelation;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MetadataValidationServiceTest {
    private final MetadataValidationService service = new MetadataValidationService(new ObjectMapper());

    @Test
    void shouldRejectModelWithoutFields() {
        MetadataValidationResult result = service.validate(List.of());

        assertThat(result.valid()).isFalse();
        assertThat(result.issues()).extracting(MetadataValidationIssue::code)
                .containsExactly("METADATA_FIELD_REQUIRED");
    }

    @Test
    void shouldRejectEnumWithoutOptionsAndUnsearchableUniqueField() {
        MetadataField field = field("priority", "ENUM", true, false, "{}");

        MetadataValidationResult result = service.validate(List.of(field));

        assertThat(result.valid()).isFalse();
        assertThat(result.issues()).extracting(MetadataValidationIssue::code)
                .contains("METADATA_ENUM_OPTIONS_REQUIRED", "METADATA_UNIQUE_FIELD_NOT_SEARCHABLE");
    }

    @Test
    void shouldAcceptSupportedAmountAndConfiguredEnumFields() {
        MetadataField amount = field("contractAmount", "AMOUNT", false, true, null);
        MetadataField priority = field("priority", "ENUM", false, true,
                "{\"options\":[{\"value\":\"HIGH\",\"label\":\"高\"}]}");

        MetadataValidationResult result = service.validate(List.of(amount, priority));

        assertThat(result.valid()).isTrue();
        assertThat(result.issues()).isEmpty();
    }

    @Test
    void shouldRejectWritableCalculatedFieldAndMissingDependency() {
        MetadataField calculated = new MetadataField(1L, 1L, 1L, 1L, "netAmount", "不含税金额", "AMOUNT",
                false, false, true, "NONE", null, null, null,
                "{\"dataSource\":\"REGISTERED_CALCULATOR\",\"readOnly\":false,"
                        + "\"calculatorCode\":\"contract.netAmount\",\"dependencies\":[\"taxRate\"]}",
                0, null, null);

        MetadataValidationResult result = service.validate(List.of(calculated));

        assertThat(result.valid()).isFalse();
        assertThat(result.issues()).extracting(MetadataValidationIssue::code)
                .contains("METADATA_DERIVED_FIELD_MUST_BE_READ_ONLY", "METADATA_DEPENDENCY_NOT_FOUND");
    }

    @Test
    void shouldRejectRelationWithUnknownSourceField() {
        MetadataField field = field("contractName", "TEXT", false, true, null);
        MetadataRelation relation = new MetadataRelation(2L, 1L, 1L, 1L, "customer", "关联客户",
                "MANY_TO_ONE", "customerId", 2L, null, "id", "customerName",
                null, false, "RESTRICT", null, null, null);

        MetadataValidationResult result = service.validate(List.of(field), List.of(relation));

        assertThat(result.valid()).isFalse();
        assertThat(result.issues()).extracting(MetadataValidationIssue::code)
                .contains("METADATA_RELATION_SOURCE_FIELD_NOT_FOUND");
    }

    @Test
    void shouldRejectOneToOneWithNonUniqueSourceField() {
        MetadataField source = field("contractId", "REFERENCE", false, true, null);
        MetadataRelation relation = relation("contract", "ONE_TO_ONE", "contractId");

        MetadataValidationResult result = service.validate(List.of(source), List.of(relation));

        assertThat(result.issues()).extracting(MetadataValidationIssue::code)
                .contains("METADATA_ONE_TO_ONE_SOURCE_FIELD_NOT_UNIQUE");
    }

    @Test
    void shouldRejectConflictingSourceFieldBindings() {
        MetadataField source = field("customerId", "REFERENCE", false, true, null);
        MetadataRelation customer = relation("customer", "MANY_TO_ONE", "customerId");
        MetadataRelation account = relation("account", "MANY_TO_ONE", "customerId");

        MetadataValidationResult result = service.validate(List.of(source), List.of(customer, account));

        assertThat(result.issues()).extracting(MetadataValidationIssue::code)
                .contains("METADATA_RELATION_SOURCE_FIELD_CONFLICT");
    }

    private MetadataRelation relation(String code, String type, String sourceFieldCode) {
        return new MetadataRelation(2L, 1L, 1L, 1L, code, code, type, sourceFieldCode,
                2L, null, null, null, null, false, "RESTRICT", null, null, null);
    }

    private MetadataField field(String code, String type, boolean unique,
                                boolean searchable, String validationJson) {
        return new MetadataField(1L, 1L, 1L, 1L, code, code, type,
                false, unique, searchable, "NONE", null, validationJson,
                null, null, 0, null, null);
    }
}
