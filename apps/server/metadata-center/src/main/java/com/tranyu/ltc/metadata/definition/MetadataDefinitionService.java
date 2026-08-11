package com.tranyu.ltc.metadata.definition;

import com.tranyu.ltc.foundation.api.PageResponse;
import com.tranyu.ltc.foundation.context.TenantContext;
import com.tranyu.ltc.foundation.error.BusinessException;
import com.tranyu.ltc.metadata.definition.domain.MetadataField;
import com.tranyu.ltc.metadata.definition.domain.MetadataModel;
import com.tranyu.ltc.metadata.definition.domain.MetadataModelDetail;
import com.tranyu.ltc.metadata.definition.domain.MetadataRelation;
import com.tranyu.ltc.metadata.definition.domain.MetadataRelationImpact;
import com.tranyu.ltc.metadata.definition.domain.MetadataVersion;
import com.tranyu.ltc.metadata.definition.persistence.MetadataFieldMapper;
import com.tranyu.ltc.metadata.definition.persistence.MetadataModelMapper;
import com.tranyu.ltc.metadata.definition.persistence.MetadataRelationMapper;
import com.tranyu.ltc.metadata.definition.persistence.MetadataVersionMapper;
import com.tranyu.ltc.metadata.definition.web.CreateMetadataModelRequest;
import com.tranyu.ltc.metadata.definition.web.SaveMetadataFieldRequest;
import com.tranyu.ltc.metadata.definition.web.SaveMetadataRelationRequest;
import com.tranyu.ltc.metadata.validation.MetadataValidationResult;
import com.tranyu.ltc.metadata.validation.MetadataValidationService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class MetadataDefinitionService {
    private static final Set<String> MODEL_DIRECTORY_STATUSES = Set.of("DRAFT", "PUBLISHED", "INACTIVE");
    private static final Set<String> RELATION_TYPES = Set.of("ONE_TO_ONE", "ONE_TO_MANY", "MANY_TO_ONE");
    private static final Set<String> DELETE_RULES = Set.of("RESTRICT", "SET_NULL");
    private final MetadataModelMapper modelMapper;
    private final MetadataVersionMapper versionMapper;
    private final MetadataFieldMapper fieldMapper;
    private final MetadataRelationMapper relationMapper;
    private final MetadataValidationService validationService;
    private final MetadataIdGenerator idGenerator;
    private final ObjectMapper objectMapper;

    public MetadataDefinitionService(MetadataModelMapper modelMapper, MetadataVersionMapper versionMapper,
                                     MetadataFieldMapper fieldMapper, MetadataRelationMapper relationMapper,
                                     MetadataValidationService validationService,
                                     MetadataIdGenerator idGenerator, ObjectMapper objectMapper) {
        this.modelMapper = modelMapper;
        this.versionMapper = versionMapper;
        this.fieldMapper = fieldMapper;
        this.relationMapper = relationMapper;
        this.validationService = validationService;
        this.idGenerator = idGenerator;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<MetadataModel> findModels(String keyword, String status, int page, int pageSize) {
        int safePage = Math.max(page, 1);
        int safePageSize = Math.min(Math.max(pageSize, 1), 100);
        String safeKeyword = keyword == null ? null : keyword.trim();
        String safeStatus = normalizeDirectoryStatus(status);
        long tenantId = TenantContext.requireTenantId();
        long offset = (long) (safePage - 1) * safePageSize;
        return new PageResponse<>(modelMapper.findPage(tenantId, safeKeyword, safeStatus, offset, safePageSize),
                modelMapper.count(tenantId, safeKeyword, safeStatus), safePage, safePageSize);
    }

    @Transactional
    public MetadataModelDetail createModel(CreateMetadataModelRequest request, long operatorId) {
        long tenantId = TenantContext.requireTenantId();
        if (modelMapper.countByCode(tenantId, request.modelCode()) > 0) {
            throw conflict("METADATA_MODEL_CODE_CONFLICT", "模型编码已存在");
        }
        long modelId = idGenerator.nextId();
        long versionId = idGenerator.nextId();
        try {
            modelMapper.insert(modelId, tenantId, request.modelCode(), request.modelName().trim(),
                    trimToNull(request.description()), operatorId);
            versionMapper.insert(versionId, tenantId, modelId, 1, null, "创建模型", operatorId);
        } catch (DuplicateKeyException exception) {
            throw conflict("METADATA_MODEL_CODE_CONFLICT", "模型编码已存在");
        }
        return getModelVersion(modelId, versionId);
    }

    @Transactional(readOnly = true)
    public MetadataModelDetail getModel(long modelId) {
        long tenantId = TenantContext.requireTenantId();
        MetadataModel model = requireModel(tenantId, modelId);
        MetadataVersion version = versionMapper.findDraft(tenantId, modelId);
        if (version == null && model.currentPublishedVersionId() != null) {
            version = versionMapper.findById(tenantId, modelId, model.currentPublishedVersionId());
        }
        if (version == null) {
            throw new BusinessException("METADATA_VERSION_NOT_FOUND", "模型没有可用版本", HttpStatus.NOT_FOUND);
        }
        return detail(model, version, fieldMapper.findAll(tenantId, modelId, version.id()));
    }

    @Transactional(readOnly = true)
    public MetadataModelDetail getModelVersion(long modelId, long versionId) {
        long tenantId = TenantContext.requireTenantId();
        MetadataModel model = requireModel(tenantId, modelId);
        MetadataVersion version = requireVersion(tenantId, modelId, versionId);
        return detail(model, version, fieldMapper.findAll(tenantId, modelId, versionId));
    }

    @Transactional
    public MetadataField addField(long modelId, long versionId,
                                  SaveMetadataFieldRequest request, long operatorId) {
        long tenantId = TenantContext.requireTenantId();
        requireModel(tenantId, modelId);
        requireEditableVersion(tenantId, modelId, versionId);
        String fieldType = normalizeFieldType(request.fieldType());
        String sensitiveLevel = normalizeSensitiveLevel(request.sensitiveLevel());
        if (fieldMapper.countByCode(tenantId, versionId, request.fieldCode()) > 0) {
            throw conflict("METADATA_FIELD_CODE_CONFLICT", "字段编码已存在");
        }
        long fieldId = idGenerator.nextId();
        try {
            fieldMapper.insert(fieldId, tenantId, modelId, versionId, request.fieldCode(),
                    request.fieldName().trim(), fieldType, request.required(), request.unique(),
                    request.searchable(), sensitiveLevel, toJson(request.defaultValue()),
                    toJson(request.validation()), toJson(request.display()), toJson(request.semantic()),
                    request.sortOrder(), operatorId);
        } catch (DuplicateKeyException exception) {
            throw conflict("METADATA_FIELD_CODE_CONFLICT", "字段编码已存在");
        }
        return fieldMapper.findById(tenantId, modelId, versionId, fieldId);
    }

    @Transactional
    public MetadataField updateField(long modelId, long versionId, long fieldId,
                                     SaveMetadataFieldRequest request, long operatorId) {
        long tenantId = TenantContext.requireTenantId();
        requireModel(tenantId, modelId);
        requireEditableVersion(tenantId, modelId, versionId);
        MetadataField existing = fieldMapper.findById(tenantId, modelId, versionId, fieldId);
        if (existing == null) {
            throw new BusinessException("METADATA_FIELD_NOT_FOUND", "字段不存在", HttpStatus.NOT_FOUND);
        }
        if (!existing.fieldCode().equals(request.fieldCode())) {
            throw conflict("METADATA_FIELD_CODE_IMMUTABLE", "字段编码不可通过更新接口修改");
        }
        fieldMapper.update(tenantId, modelId, versionId, fieldId, request.fieldName().trim(),
                normalizeFieldType(request.fieldType()), request.required(), request.unique(), request.searchable(),
                normalizeSensitiveLevel(request.sensitiveLevel()), toJson(request.defaultValue()),
                toJson(request.validation()), toJson(request.display()), toJson(request.semantic()),
                request.sortOrder(), operatorId);
        return fieldMapper.findById(tenantId, modelId, versionId, fieldId);
    }

    @Transactional
    public MetadataRelation addRelation(long modelId, long versionId,
                                        SaveMetadataRelationRequest request, long operatorId) {
        long tenantId = TenantContext.requireTenantId();
        requireModel(tenantId, modelId);
        requireEditableVersion(tenantId, modelId, versionId);
        validateRelationDefinition(tenantId, modelId, versionId, null, request);
        if (relationMapper.countByCode(tenantId, versionId, request.relationCode()) > 0) {
            throw conflict("METADATA_RELATION_CODE_CONFLICT", "关系编码已存在");
        }
        long relationId = idGenerator.nextId();
        try {
            relationMapper.insert(relationId, tenantId, modelId, versionId, request.relationCode(),
                    request.relationName().trim(), normalizeRelationType(request.relationType()),
                    trimToNull(request.sourceFieldCode()), request.targetModelId(), request.targetVersionId(),
                    trimToNull(request.targetFieldCode()), trimToNull(request.displayFieldCode()),
                    request.inverseRelationId(), request.required(), normalizeDeleteRule(request.deleteRule()),
                    toJson(request.config()), operatorId);
        } catch (DuplicateKeyException exception) {
            throw conflict("METADATA_RELATION_CODE_CONFLICT", "关系编码已存在");
        }
        bindInverseRelation(tenantId, relationId, null, request.inverseRelationId(), operatorId);
        return relationMapper.findById(tenantId, modelId, versionId, relationId);
    }

    @Transactional
    public MetadataRelation updateRelation(long modelId, long versionId, long relationId,
                                           SaveMetadataRelationRequest request, long operatorId) {
        long tenantId = TenantContext.requireTenantId();
        requireModel(tenantId, modelId);
        requireEditableVersion(tenantId, modelId, versionId);
        MetadataRelation existing = relationMapper.findById(tenantId, modelId, versionId, relationId);
        if (existing == null) {
            throw new BusinessException("METADATA_RELATION_NOT_FOUND", "模型关系不存在", HttpStatus.NOT_FOUND);
        }
        if (!existing.relationCode().equals(request.relationCode())) {
            throw conflict("METADATA_RELATION_CODE_IMMUTABLE", "关系编码不可通过更新接口修改");
        }
        validateRelationDefinition(tenantId, modelId, versionId, relationId, request);
        bindInverseRelation(tenantId, relationId, existing.inverseRelationId(),
                request.inverseRelationId(), operatorId);
        relationMapper.update(tenantId, modelId, versionId, relationId, request.relationName().trim(),
                normalizeRelationType(request.relationType()), trimToNull(request.sourceFieldCode()),
                request.targetModelId(), request.targetVersionId(), trimToNull(request.targetFieldCode()),
                trimToNull(request.displayFieldCode()), request.inverseRelationId(), request.required(),
                normalizeDeleteRule(request.deleteRule()), toJson(request.config()), operatorId);
        return relationMapper.findById(tenantId, modelId, versionId, relationId);
    }

    @Transactional(readOnly = true)
    public MetadataRelationImpact relationImpact(long modelId, long versionId, long relationId) {
        long tenantId = TenantContext.requireTenantId();
        requireModel(tenantId, modelId);
        requireVersion(tenantId, modelId, versionId);
        MetadataRelation relation = requireRelation(tenantId, modelId, versionId, relationId);
        MetadataRelation inverse = relation.inverseRelationId() == null ? null
                : relationMapper.findByTenantAndId(tenantId, relation.inverseRelationId());
        List<MetadataField> dependentFields = fieldMapper.findAll(tenantId, modelId, versionId).stream()
                .filter(field -> referencesRelation(field, relation.relationCode()))
                .toList();
        return new MetadataRelationImpact(relationId, inverse, dependentFields,
                inverse == null && dependentFields.isEmpty());
    }

    @Transactional
    public void deleteRelation(long modelId, long versionId, long relationId, long operatorId) {
        long tenantId = TenantContext.requireTenantId();
        requireModel(tenantId, modelId);
        requireEditableVersion(tenantId, modelId, versionId);
        requireRelation(tenantId, modelId, versionId, relationId);
        MetadataRelationImpact impact = relationImpact(modelId, versionId, relationId);
        if (!impact.deletable()) {
            throw conflict("METADATA_RELATION_DELETE_BLOCKED", "关系仍被反向关系或字段语义引用，请先解除依赖");
        }
        relationMapper.softDelete(tenantId, modelId, versionId, relationId, operatorId);
    }

    @Transactional(readOnly = true)
    public MetadataValidationResult validate(long modelId, long versionId) {
        long tenantId = TenantContext.requireTenantId();
        requireModel(tenantId, modelId);
        requireVersion(tenantId, modelId, versionId);
        List<MetadataField> fields = fieldMapper.findAll(tenantId, modelId, versionId);
        return validationService.validate(fields, relationMapper.findAll(tenantId, modelId, versionId));
    }

    private MetadataModel requireModel(long tenantId, long modelId) {
        MetadataModel model = modelMapper.findById(tenantId, modelId);
        if (model == null) {
            throw new BusinessException("METADATA_MODEL_NOT_FOUND", "模型不存在", HttpStatus.NOT_FOUND);
        }
        return model;
    }

    private MetadataVersion requireVersion(long tenantId, long modelId, long versionId) {
        MetadataVersion version = versionMapper.findById(tenantId, modelId, versionId);
        if (version == null) {
            throw new BusinessException("METADATA_VERSION_NOT_FOUND", "模型版本不存在", HttpStatus.NOT_FOUND);
        }
        return version;
    }

    private MetadataVersion requireEditableVersion(long tenantId, long modelId, long versionId) {
        MetadataVersion version = requireVersion(tenantId, modelId, versionId);
        if (!"DRAFT".equals(version.status())) {
            throw conflict("METADATA_VERSION_IMMUTABLE", "只有草稿版本可以修改");
        }
        return version;
    }

    private String normalizeFieldType(String fieldType) {
        String normalized = fieldType.trim().toUpperCase(Locale.ROOT);
        if (!MetadataValidationService.SUPPORTED_FIELD_TYPES.contains(normalized)) {
            throw new BusinessException("METADATA_FIELD_TYPE_UNSUPPORTED", "字段类型不受支持");
        }
        return normalized;
    }

    private String normalizeSensitiveLevel(String sensitiveLevel) {
        String normalized = sensitiveLevel.trim().toUpperCase(Locale.ROOT);
        if (!MetadataValidationService.SUPPORTED_SENSITIVE_LEVELS.contains(normalized)) {
            throw new BusinessException("METADATA_SENSITIVE_LEVEL_INVALID", "敏感级别无效");
        }
        return normalized;
    }

    private String normalizeDirectoryStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        if (!MODEL_DIRECTORY_STATUSES.contains(normalized)) {
            throw new BusinessException("METADATA_MODEL_STATUS_INVALID", "模型状态筛选值无效");
        }
        return normalized;
    }

    private void validateRelationDefinition(long tenantId, long modelId, long versionId,
                                            Long relationId, SaveMetadataRelationRequest request) {
        MetadataModelDetail target = request.targetVersionId() == null
                ? getModel(request.targetModelId())
                : getModelVersion(request.targetModelId(), request.targetVersionId());
        String relationType = normalizeRelationType(request.relationType());
        if (request.required() && "ONE_TO_MANY".equals(relationType)) {
            throw new BusinessException("METADATA_REQUIRED_COLLECTION_RELATION_UNSUPPORTED",
                    "一对多集合关系不能直接声明为必填");
        }
        if (request.required() && "SET_NULL".equals(normalizeDeleteRule(request.deleteRule()))) {
            throw new BusinessException("METADATA_REQUIRED_RELATION_SET_NULL_CONFLICT",
                    "必填关系不能使用置空引用删除策略");
        }
        String sourceFieldCode = trimToNull(request.sourceFieldCode());
        MetadataField sourceField = null;
        if (sourceFieldCode != null) {
            sourceField = fieldMapper.findAll(tenantId, modelId, versionId).stream()
                    .filter(field -> field.fieldCode().equals(sourceFieldCode)).findFirst()
                    .orElseThrow(() -> new BusinessException("METADATA_RELATION_SOURCE_FIELD_NOT_FOUND",
                            "关系引用的源字段不存在"));
            if (!"REFERENCE".equals(sourceField.fieldType())) {
                throw new BusinessException("METADATA_RELATION_SOURCE_FIELD_TYPE_INVALID",
                        "源引用字段必须使用关联类型");
            }
            if (relationMapper.countSourceFieldBindings(tenantId, versionId, sourceFieldCode, relationId) > 0) {
                throw conflict("METADATA_RELATION_SOURCE_FIELD_CONFLICT", "同一个源引用字段不能绑定多个关系");
            }
        }
        if (("MANY_TO_ONE".equals(relationType) || "ONE_TO_ONE".equals(relationType))
                && sourceField == null) {
            throw new BusinessException("METADATA_RELATION_SOURCE_FIELD_REQUIRED", "当前关系类型必须配置源引用字段");
        }
        if ("ONE_TO_ONE".equals(relationType) && !Boolean.TRUE.equals(sourceField.uniqueFlag())) {
            throw new BusinessException("METADATA_ONE_TO_ONE_SOURCE_FIELD_NOT_UNIQUE",
                    "一对一关系的源引用字段必须配置唯一约束");
        }
        validateTargetRelationField(target, relationType, request.targetFieldCode());
        validateTargetField(target, request.displayFieldCode(), "目标显示字段不存在");
        validateInverseRelation(tenantId, modelId, versionId, relationId, relationType, target,
                sourceFieldCode, trimToNull(request.targetFieldCode()), request.inverseRelationId());
        normalizeDeleteRule(request.deleteRule());
    }

    private void validateTargetRelationField(MetadataModelDetail target, String relationType, String fieldCode) {
        if (fieldCode == null || fieldCode.isBlank() || "id".equals(fieldCode)) {
            if ("ONE_TO_MANY".equals(relationType)) {
                throw new BusinessException("METADATA_RELATION_TARGET_BACKLINK_REQUIRED",
                        "一对多关系必须配置目标模型的反向引用字段");
            }
            return;
        }
        MetadataField targetField = target.fields().stream()
                .filter(field -> field.fieldCode().equals(fieldCode)).findFirst()
                .orElseThrow(() -> new BusinessException("METADATA_RELATION_TARGET_FIELD_NOT_FOUND",
                        "目标主键字段不存在"));
        if ("ONE_TO_MANY".equals(relationType) && !"REFERENCE".equals(targetField.fieldType())) {
            throw new BusinessException("METADATA_RELATION_TARGET_BACKLINK_TYPE_INVALID",
                    "一对多关系的目标反向引用字段必须使用关联类型");
        }
        if (!"ONE_TO_MANY".equals(relationType) && !Boolean.TRUE.equals(targetField.uniqueFlag())) {
            throw new BusinessException("METADATA_RELATION_TARGET_FIELD_NOT_UNIQUE",
                    "目标关联字段必须是系统主键或租户内唯一字段");
        }
    }

    private void validateInverseRelation(long tenantId, long modelId, long versionId, Long relationId,
                                         String relationType, MetadataModelDetail target,
                                         String sourceFieldCode, String targetFieldCode,
                                         Long inverseRelationId) {
        if (inverseRelationId == null) return;
        if (inverseRelationId.equals(relationId)) {
            throw new BusinessException("METADATA_RELATION_INVERSE_SELF_REFERENCE", "关系不能把自身设为反向关系");
        }
        MetadataRelation inverse = relationMapper.findByTenantAndId(tenantId, inverseRelationId);
        if (inverse == null) {
            throw new BusinessException("METADATA_RELATION_INVERSE_NOT_FOUND", "反向关系不存在", HttpStatus.NOT_FOUND);
        }
        MetadataVersion inverseVersion = requireVersion(tenantId, inverse.modelId(), inverse.versionId());
        if (!"DRAFT".equals(inverseVersion.status())) {
            throw conflict("METADATA_RELATION_INVERSE_IMMUTABLE", "只有草稿版本中的关系可以双向绑定");
        }
        if (!inverse.modelId().equals(target.model().id()) || !inverse.versionId().equals(target.version().id())
                || !inverse.targetModelId().equals(modelId)
                || (inverse.targetVersionId() != null && !inverse.targetVersionId().equals(versionId))) {
            throw new BusinessException("METADATA_RELATION_INVERSE_DIRECTION_INVALID",
                    "反向关系的源模型、目标模型或版本方向不匹配");
        }
        if (!inverseTypesCompatible(relationType, inverse.relationType())) {
            throw new BusinessException("METADATA_RELATION_INVERSE_TYPE_INVALID", "正反向关系的基数类型不匹配");
        }
        if ("ONE_TO_MANY".equals(relationType)
                && !targetFieldCode.equals(inverse.sourceFieldCode())) {
            throw new BusinessException("METADATA_RELATION_INVERSE_FIELD_INVALID",
                    "一对多目标反向引用字段必须与反向关系的源字段一致");
        }
        if ("ONE_TO_MANY".equals(inverse.relationType())
                && !sourceFieldCode.equals(inverse.targetFieldCode())) {
            throw new BusinessException("METADATA_RELATION_INVERSE_FIELD_INVALID",
                    "源引用字段必须与反向一对多关系的目标字段一致");
        }
        if (inverse.inverseRelationId() != null && !inverse.inverseRelationId().equals(relationId)) {
            throw conflict("METADATA_RELATION_INVERSE_ALREADY_BOUND", "所选反向关系已绑定其他关系");
        }
    }

    private boolean inverseTypesCompatible(String relationType, String inverseType) {
        return ("MANY_TO_ONE".equals(relationType) && "ONE_TO_MANY".equals(inverseType))
                || ("ONE_TO_MANY".equals(relationType) && "MANY_TO_ONE".equals(inverseType))
                || ("ONE_TO_ONE".equals(relationType) && "ONE_TO_ONE".equals(inverseType));
    }

    private void bindInverseRelation(long tenantId, long relationId, Long previousInverseId,
                                     Long inverseRelationId, long operatorId) {
        if (previousInverseId != null && !previousInverseId.equals(inverseRelationId)) {
            relationMapper.updateInverseRelation(tenantId, previousInverseId, null, operatorId);
        }
        if (inverseRelationId != null) {
            relationMapper.updateInverseRelation(tenantId, inverseRelationId, relationId, operatorId);
        }
    }

    private MetadataRelation requireRelation(long tenantId, long modelId, long versionId, long relationId) {
        MetadataRelation relation = relationMapper.findById(tenantId, modelId, versionId, relationId);
        if (relation == null) {
            throw new BusinessException("METADATA_RELATION_NOT_FOUND", "模型关系不存在", HttpStatus.NOT_FOUND);
        }
        return relation;
    }

    private boolean referencesRelation(MetadataField field, String relationCode) {
        if (field.semanticJson() == null || field.semanticJson().isBlank()) return false;
        try {
            return relationCode.equals(objectMapper.readTree(field.semanticJson()).path("relationCode").asText());
        } catch (Exception ignored) {
            return false;
        }
    }

    private void validateTargetField(MetadataModelDetail target, String fieldCode, String message) {
        if (fieldCode == null || fieldCode.isBlank()) return;
        if (target.fields().stream().noneMatch(field -> field.fieldCode().equals(fieldCode))) {
            throw new BusinessException("METADATA_RELATION_TARGET_FIELD_NOT_FOUND", message);
        }
    }

    private String normalizeRelationType(String relationType) {
        String normalized = relationType.trim().toUpperCase(Locale.ROOT);
        if (!RELATION_TYPES.contains(normalized)) {
            throw new BusinessException("METADATA_RELATION_TYPE_INVALID", "关系类型无效");
        }
        return normalized;
    }

    private String normalizeDeleteRule(String deleteRule) {
        String normalized = deleteRule.trim().toUpperCase(Locale.ROOT);
        if (!DELETE_RULES.contains(normalized)) {
            throw new BusinessException("METADATA_RELATION_DELETE_RULE_INVALID", "关系删除规则无效");
        }
        return normalized;
    }

    private String toJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            throw new BusinessException("METADATA_JSON_INVALID", "配置内容无法转换为有效 JSON");
        }
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private MetadataModelDetail detail(MetadataModel model, MetadataVersion version,
                                       List<MetadataField> fields) {
        return new MetadataModelDetail(model, version, fields,
                relationMapper.findAll(model.tenantId(), model.id(), version.id()));
    }

    private BusinessException conflict(String code, String message) {
        return new BusinessException(code, message, HttpStatus.CONFLICT);
    }
}
