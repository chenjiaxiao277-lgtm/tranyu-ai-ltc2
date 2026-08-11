package com.tranyu.ltc.metadata.validation;

import com.tranyu.ltc.metadata.definition.domain.MetadataField;
import com.tranyu.ltc.metadata.definition.domain.MetadataRelation;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.regex.Pattern;

@Service
public class MetadataValidationService {
    public static final Set<String> SUPPORTED_FIELD_TYPES = Set.of(
            "TEXT", "LONG_TEXT", "INTEGER", "DECIMAL", "AMOUNT", "DATE", "DATETIME",
            "BOOLEAN", "ENUM", "USER", "ORGANIZATION", "REFERENCE", "ATTACHMENT", "PERCENTAGE");
    public static final Set<String> SUPPORTED_SENSITIVE_LEVELS = Set.of("NONE", "INTERNAL", "SENSITIVE");
    public static final Set<String> SUPPORTED_DATA_SOURCES = Set.of(
            "MANUAL", "SYSTEM", "RELATION_AGGREGATE", "REGISTERED_CALCULATOR");
    public static final Set<String> SUPPORTED_VALUE_MODES = Set.of("SINGLE", "MULTIPLE");
    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Za-z][A-Za-z0-9_]{1,63}$");

    private final ObjectMapper objectMapper;

    public MetadataValidationService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public MetadataValidationResult validate(List<MetadataField> fields) {
        return validate(fields, List.of());
    }

    public MetadataValidationResult validate(List<MetadataField> fields, List<MetadataRelation> relations) {
        List<MetadataValidationIssue> issues = new ArrayList<>();
        if (fields.isEmpty()) {
            issues.add(error("METADATA_FIELD_REQUIRED", "fields", "模型至少需要一个字段"));
            return new MetadataValidationResult(false, issues);
        }

        Set<String> allCodes = new HashSet<>();
        fields.forEach(field -> allCodes.add(field.fieldCode()));
        Set<String> codes = new HashSet<>();
        for (MetadataField field : fields) {
            String path = "fields." + field.fieldCode();
            if (!CODE_PATTERN.matcher(field.fieldCode()).matches()) {
                issues.add(error("METADATA_FIELD_CODE_INVALID", path + ".fieldCode", "字段编码格式无效"));
            }
            if (!codes.add(field.fieldCode())) {
                issues.add(error("METADATA_FIELD_CODE_DUPLICATED", path + ".fieldCode", "字段编码重复"));
            }
            if (!SUPPORTED_FIELD_TYPES.contains(field.fieldType())) {
                issues.add(error("METADATA_FIELD_TYPE_UNSUPPORTED", path + ".fieldType", "字段类型不受支持"));
            }
            if (!SUPPORTED_SENSITIVE_LEVELS.contains(field.sensitiveLevel())) {
                issues.add(error("METADATA_SENSITIVE_LEVEL_INVALID", path + ".sensitiveLevel", "敏感级别无效"));
            }
            if ("ENUM".equals(field.fieldType()) && !hasEnumOptions(field.validationJson())) {
                issues.add(error("METADATA_ENUM_OPTIONS_REQUIRED", path + ".validation.options",
                        "枚举字段必须配置至少一个选项"));
            }
            if (Boolean.TRUE.equals(field.uniqueFlag()) && !Boolean.TRUE.equals(field.searchableFlag())) {
                issues.add(error("METADATA_UNIQUE_FIELD_NOT_SEARCHABLE", path + ".searchable",
                        "唯一字段必须启用类型化检索索引"));
            }
            validateSemantics(field, allCodes, issues, path);
        }
        validateRelations(fields, relations, issues);
        return new MetadataValidationResult(issues.stream().noneMatch(issue -> "ERROR".equals(issue.level())), issues);
    }

    private void validateSemantics(MetadataField field, Set<String> knownCodes,
                                   List<MetadataValidationIssue> issues, String path) {
        if (field.semanticJson() == null || field.semanticJson().isBlank()) return;
        try {
            var semantic = objectMapper.readTree(field.semanticJson());
            String dataSource = semantic.path("dataSource").asText("MANUAL");
            String valueMode = semantic.path("valueMode").asText("SINGLE");
            if (!SUPPORTED_DATA_SOURCES.contains(dataSource)) {
                issues.add(error("METADATA_DATA_SOURCE_INVALID", path + ".semantic.dataSource", "字段数据来源无效"));
            }
            if (!SUPPORTED_VALUE_MODES.contains(valueMode)) {
                issues.add(error("METADATA_VALUE_MODE_INVALID", path + ".semantic.valueMode", "字段值模式无效"));
            }
            if (!"MANUAL".equals(dataSource) && !semantic.path("readOnly").asBoolean(false)) {
                issues.add(error("METADATA_DERIVED_FIELD_MUST_BE_READ_ONLY", path + ".semantic.readOnly",
                        "非人工录入字段必须设置为只读"));
            }
            if ("REGISTERED_CALCULATOR".equals(dataSource)
                    && semantic.path("calculatorCode").asText("").isBlank()) {
                issues.add(error("METADATA_CALCULATOR_REQUIRED", path + ".semantic.calculatorCode",
                        "注册计算器来源必须指定计算器编码"));
            }
            if ("MULTIPLE".equals(valueMode)
                    && !("USER".equals(field.fieldType()) || "ORGANIZATION".equals(field.fieldType())
                    || "REFERENCE".equals(field.fieldType()) || "ATTACHMENT".equals(field.fieldType()))) {
                issues.add(error("METADATA_MULTI_VALUE_TYPE_UNSUPPORTED", path + ".semantic.valueMode",
                        "当前字段类型不支持多值集合"));
            }
            var dependencies = semantic.path("dependencies");
            if (dependencies.isArray()) {
                dependencies.forEach(node -> {
                    String dependency = node.asText();
                    if (!dependency.isBlank() && !knownCodes.contains(dependency)) {
                        issues.add(error("METADATA_DEPENDENCY_NOT_FOUND", path + ".semantic.dependencies",
                                "依赖字段不存在：" + dependency));
                    }
                    if (field.fieldCode().equals(dependency)) {
                        issues.add(error("METADATA_DEPENDENCY_SELF_REFERENCE", path + ".semantic.dependencies",
                                "字段不能依赖自身"));
                    }
                });
            }
        } catch (Exception ignored) {
            issues.add(error("METADATA_SEMANTIC_JSON_INVALID", path + ".semantic", "业务语义配置不是有效 JSON"));
        }
    }

    private void validateRelations(List<MetadataField> fields, List<MetadataRelation> relations,
                                   List<MetadataValidationIssue> issues) {
        Set<String> fieldCodes = new HashSet<>();
        fields.forEach(field -> fieldCodes.add(field.fieldCode()));
        Map<String, MetadataField> fieldsByCode = fields.stream()
                .collect(Collectors.toMap(MetadataField::fieldCode, Function.identity(), (left, right) -> left));
        Set<String> relationCodes = new HashSet<>();
        Set<String> boundSourceFields = new HashSet<>();
        for (MetadataRelation relation : relations) {
            String path = "relations." + relation.relationCode();
            if (!relationCodes.add(relation.relationCode())) {
                issues.add(error("METADATA_RELATION_CODE_DUPLICATED", path + ".relationCode", "关系编码重复"));
            }
            if (relation.sourceFieldCode() != null && !fieldCodes.contains(relation.sourceFieldCode())) {
                issues.add(error("METADATA_RELATION_SOURCE_FIELD_NOT_FOUND", path + ".sourceFieldCode",
                        "关系引用的源字段不存在"));
            }
            if (("MANY_TO_ONE".equals(relation.relationType()) || "ONE_TO_ONE".equals(relation.relationType()))
                    && (relation.sourceFieldCode() == null || relation.sourceFieldCode().isBlank())) {
                issues.add(error("METADATA_RELATION_SOURCE_FIELD_REQUIRED", path + ".sourceFieldCode",
                        "当前关系类型必须配置源引用字段"));
            }
            if (relation.sourceFieldCode() != null && !boundSourceFields.add(relation.sourceFieldCode())) {
                issues.add(error("METADATA_RELATION_SOURCE_FIELD_CONFLICT", path + ".sourceFieldCode",
                        "同一个源引用字段不能绑定多个关系"));
            }
            MetadataField sourceField = fieldsByCode.get(relation.sourceFieldCode());
            if (sourceField != null && !"REFERENCE".equals(sourceField.fieldType())) {
                issues.add(error("METADATA_RELATION_SOURCE_FIELD_TYPE_INVALID", path + ".sourceFieldCode",
                        "源引用字段必须使用关联类型"));
            }
            if ("ONE_TO_ONE".equals(relation.relationType()) && sourceField != null
                    && !Boolean.TRUE.equals(sourceField.uniqueFlag())) {
                issues.add(error("METADATA_ONE_TO_ONE_SOURCE_FIELD_NOT_UNIQUE", path + ".sourceFieldCode",
                        "一对一关系的源引用字段必须配置唯一约束"));
            }
            if (Boolean.TRUE.equals(relation.requiredFlag()) && "ONE_TO_MANY".equals(relation.relationType())) {
                issues.add(error("METADATA_REQUIRED_COLLECTION_RELATION_UNSUPPORTED", path + ".required",
                        "一对多集合关系不能直接声明为必填"));
            }
        }
    }

    private boolean hasEnumOptions(String validationJson) {
        if (validationJson == null || validationJson.isBlank()) {
            return false;
        }
        try {
            var options = objectMapper.readTree(validationJson).path("options");
            return options.isArray() && !options.isEmpty();
        } catch (Exception ignored) {
            return false;
        }
    }

    private MetadataValidationIssue error(String code, String path, String message) {
        return new MetadataValidationIssue("ERROR", code, path, message);
    }
}
