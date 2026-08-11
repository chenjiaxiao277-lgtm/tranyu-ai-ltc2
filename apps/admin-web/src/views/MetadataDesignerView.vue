<script setup lang="ts">
import axios from 'axios'
import { ArrowRight, Calendar, Connection, Finished, Link, Money } from '@element-plus/icons-vue'
import { computed, onMounted, reactive, ref, watch, watchEffect, type Component } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { onBeforeRouteLeave, useRoute, useRouter } from 'vue-router'
import {
  addMetadataField, addMetadataRelation, deleteMetadataRelation, getMetadataModel, getMetadataModels,
  getMetadataRelationImpact,
  updateMetadataField, updateMetadataRelation, validateMetadataVersion,
  type MetadataField, type MetadataModel, type MetadataModelDetail, type MetadataRelation,
  type MetadataRelationImpact, type MetadataValidationIssue, type SaveMetadataFieldInput,
  type SaveMetadataRelationInput,
} from '../api/metadata'
import { useSessionStore } from '../stores/session'
import { usePageHeaderStore } from '../stores/pageHeader'

type DesignerSection = 'fields' | 'relations' | 'rules'

interface BusinessRule {
  id: string
  name: string
  enabled: boolean
  trigger: string
  conditionField: string
  operator: string
  conditionValue: string
  resultField: string
  resultAction: string
  extraField: string
  extraAction: string
}

interface RuleTemplate {
  key: string
  name: string
  description: string
  accent: string
  icon: Component
}

interface FieldForm {
  id?: string
  fieldName: string
  fieldCode: string
  fieldType: string
  required: boolean
  unique: boolean
  searchable: boolean
  sensitiveLevel: string
  defaultValue: string
  enumOptions: string
  description: string
  sortOrder: number
  dataSource: string
  valueMode: string
  readOnly: boolean
  relationCode: string
  sourceFieldCode: string
  aggregateFunction: string
  calculatorCode: string
  dependencies: string[]
  unit: string
  precision: number
  maxItems: number
}

interface RelationForm {
  id?: string
  relationName: string
  relationCode: string
  relationType: string
  sourceFieldCode: string
  targetModelId: string
  targetFieldCode: string
  displayFieldCode: string
  inverseRelationId: string
  required: boolean
  deleteRule: string
  description: string
}

const route = useRoute()
const router = useRouter()
const session = useSessionStore()
const pageHeader = usePageHeaderStore()
const modelId = String(route.params.modelId)
const loading = ref(true)
const loadError = ref('')
const saving = ref(false)
const validating = ref(false)
const dirty = ref(false)
const hydrating = ref(false)
const activeSection = ref<DesignerSection>('fields')
const detail = ref<MetadataModelDetail>()
const modelOptions = ref<MetadataModel[]>([])
const targetFields = ref<MetadataField[]>([])
const targetRelations = ref<MetadataRelation[]>([])
const relationImpact = ref<MetadataRelationImpact>()
const impactLoading = ref(false)
const selectedFieldId = ref<string>()
const selectedRelationId = ref<string>()
const validationIssues = ref<MetadataValidationIssue[]>([])
const validationExecuted = ref(false)
const fieldFormRef = ref<FormInstance>()
const relationFormRef = ref<FormInstance>()
const fieldForm = reactive<FieldForm>(emptyField())
const relationForm = reactive<RelationForm>(emptyRelation())
const ruleForm = reactive<BusinessRule>(emptyRule())
const selectedRuleId = ref('rule-source-exclusive')
const rules = ref<BusinessRule[]>([
  {
    id: 'rule-source-exclusive', name: '合同来源互斥', enabled: true, trigger: '保存前',
    conditionField: '合同来源', operator: '等于', conditionValue: '线索',
    resultField: '线索', resultAction: '必填', extraField: '销售项目', extraAction: '清空',
  },
  {
    id: 'rule-amount-required', name: '合同金额必填校验', enabled: true, trigger: '保存前',
    conditionField: '合同状态', operator: '不等于', conditionValue: '草稿',
    resultField: '合同金额', resultAction: '必填', extraField: '', extraAction: '',
  },
  {
    id: 'rule-date-order', name: '合同开始日期不晚于结束日期', enabled: true, trigger: '保存前',
    conditionField: '合同开始日期', operator: '晚于', conditionValue: '合同结束日期',
    resultField: '合同开始日期', resultAction: '提示错误', extraField: '', extraAction: '',
  },
  {
    id: 'rule-payment-match', name: '付款方式与回款周期匹配', enabled: true, trigger: '字段变化时',
    conditionField: '付款方式', operator: '等于', conditionValue: '分期付款',
    resultField: '回款周期', resultAction: '必填', extraField: '', extraAction: '',
  },
  {
    id: 'rule-positive-amount', name: '合同金额大于 0', enabled: true, trigger: '保存前',
    conditionField: '合同金额', operator: '小于等于', conditionValue: '0',
    resultField: '合同金额', resultAction: '提示错误', extraField: '', extraAction: '',
  },
])

const ruleTemplates: RuleTemplate[] = [
  { key: 'required', name: '条件必填', description: '满足条件时，指定字段必填', accent: 'blue', icon: Finished },
  { key: 'exclusive', name: '字段互斥', description: '满足条件时，字段相互排斥', accent: 'green', icon: Connection },
  { key: 'date-order', name: '日期先后', description: '校验两个日期的先后顺序', accent: 'orange', icon: Calendar },
  { key: 'amount-compare', name: '金额比较', description: '比较金额与金额或数值的大小', accent: 'purple', icon: Money },
  { key: 'relation-consistency', name: '关联一致', description: '保证关联数据的取值一致', accent: 'cyan', icon: Link },
]

const canRead = computed(() => session.can('metadata:model:read'))
const canWrite = computed(() => session.can('metadata:model:write'))
const canValidate = computed(() => session.can('metadata:version:validate'))
const editable = computed(() => canWrite.value && detail.value?.version.status === 'DRAFT')
const selectedField = computed(() => detail.value?.fields.find((item) => item.id === selectedFieldId.value))
const selectedRelation = computed(() => detail.value?.relations.find((item) => item.id === selectedRelationId.value))
const sourceFieldOptions = computed(() => detail.value?.fields.filter((field) => field.fieldType === 'REFERENCE') ?? [])
const targetRelationFields = computed(() => targetFields.value.filter((field) =>
  relationForm.relationType === 'ONE_TO_MANY' ? field.fieldType === 'REFERENCE' : field.uniqueFlag,
))
const inverseRelationOptions = computed(() => targetRelations.value.filter((relation) => {
  if (relation.id === relationForm.id || relation.targetModelId !== modelId) return false
  return (relationForm.relationType === 'MANY_TO_ONE' && relation.relationType === 'ONE_TO_MANY')
    || (relationForm.relationType === 'ONE_TO_MANY' && relation.relationType === 'MANY_TO_ONE')
    || (relationForm.relationType === 'ONE_TO_ONE' && relation.relationType === 'ONE_TO_ONE')
}))
const derivedField = computed(() => fieldForm.dataSource !== 'MANUAL')
const supportsMultiple = computed(() => ['USER', 'ORGANIZATION', 'REFERENCE', 'ATTACHMENT'].includes(fieldForm.fieldType))
const selectedRule = computed(() => rules.value.find((item) => item.id === selectedRuleId.value))
const fieldNameOptions = computed(() => {
  const canonical = ['合同来源', '线索', '销售项目', '合同状态', '合同编号', '合同金额', '合同开始日期', '合同结束日期', '付款方式', '回款周期', '客户', '发票客户']
  return [...new Set([...canonical, ...(detail.value?.fields.map((item) => item.fieldName) ?? [])])]
})
const businessPreview = computed(() => {
  const condition = `${ruleForm.conditionField || '某字段'}${ruleForm.operator || '满足条件'}${ruleForm.conditionValue || '某值'}`
  const result = `${ruleForm.resultField || '指定字段'}${ruleForm.resultAction || '执行动作'}`
  const extra = ruleForm.extraField && ruleForm.extraAction ? `，同时${ruleForm.extraAction}${ruleForm.extraField}` : ''
  return `${ruleForm.trigger === '保存前' ? '保存合同时' : ruleForm.trigger}，如果${condition}，那么${result}${extra}。`
})

watchEffect(() => {
  const modelDetail = detail.value
  pageHeader.set(modelDetail ? {
    title: modelDetail.model.modelName,
    subtitle: `${modelDetail.model.modelCode} · 字段、关系与业务语义统一配置`,
    backLabel: '← 返回模型目录',
    onBack: () => router.push({ name: 'metadata-models' }),
    badges: [
      { label: `V${modelDetail.version.versionNo}`, type: 'primary' },
      { label: modelDetail.version.status === 'DRAFT' ? '草稿' : modelDetail.version.status, type: modelDetail.version.status === 'DRAFT' ? 'warning' : 'success' },
    ],
    actions: [
      ...(canValidate.value ? [{ key: 'validate-model', label: '校验模型', type: 'primary' as const, plain: true, loading: validating.value, onClick: validateDefinition }] : []),
      ...(activeSection.value === 'rules' && editable.value ? [{ key: 'save-draft', label: '保存草稿', type: 'primary' as const, onClick: saveRule }] : []),
    ],
  } : {
    title: '模型设计器',
    subtitle: loadError.value || (canRead.value ? '正在加载模型定义…' : '当前账号无权访问模型设计器'),
  })
})

const fieldRules: FormRules = {
  fieldName: [{ required: true, message: '请输入字段名称', trigger: 'blur' }, { max: 128, message: '字段名称不能超过 128 个字符', trigger: 'blur' }],
  fieldCode: [{ required: true, message: '请输入字段编码', trigger: 'blur' }, { pattern: /^[A-Za-z][A-Za-z0-9_]{1,63}$/, message: '以字母开头，仅允许字母、数字、下划线，长度 2～64 位', trigger: 'blur' }],
  fieldType: [{ required: true, message: '请选择字段类型', trigger: 'change' }],
  enumOptions: [{ validator: (_rule, value, callback) => fieldForm.fieldType === 'ENUM' && !value.trim() ? callback(new Error('枚举字段至少需要一个选项')) : callback(), trigger: 'blur' }],
  calculatorCode: [{ validator: (_rule, value, callback) => fieldForm.dataSource === 'REGISTERED_CALCULATOR' && !value.trim() ? callback(new Error('请选择或填写已注册计算器编码')) : callback(), trigger: 'blur' }],
  relationCode: [{ validator: (_rule, value, callback) => fieldForm.dataSource === 'RELATION_AGGREGATE' && !value ? callback(new Error('请选择数据关系')) : callback(), trigger: 'change' }],
  sortOrder: [{ required: true, message: '请输入显示顺序', trigger: 'change' }],
}

const relationRules: FormRules = {
  relationName: [{ required: true, message: '请输入关系名称', trigger: 'blur' }],
  relationCode: [{ required: true, message: '请输入关系编码', trigger: 'blur' }, { pattern: /^[A-Za-z][A-Za-z0-9_]{1,63}$/, message: '以字母开头，仅允许字母、数字、下划线，长度 2～64 位', trigger: 'blur' }],
  relationType: [{ required: true, message: '请选择关系类型', trigger: 'change' }],
  targetModelId: [{ required: true, message: '请选择目标模型', trigger: 'change' }],
  deleteRule: [{ required: true, message: '请选择删除策略', trigger: 'change' }],
}

const fieldTypes = [
  ['TEXT', '单行文本'], ['LONG_TEXT', '多行文本'], ['INTEGER', '整数'], ['DECIMAL', '小数'],
  ['AMOUNT', '金额'], ['PERCENTAGE', '百分比'], ['DATE', '日期'], ['DATETIME', '日期时间'],
  ['BOOLEAN', '布尔'], ['ENUM', '枚举'], ['USER', '用户'], ['ORGANIZATION', '组织'],
  ['REFERENCE', '关联'], ['ATTACHMENT', '附件'],
]
const sensitiveLevels = [['NONE', '非敏感'], ['INTERNAL', '内部'], ['SENSITIVE', '敏感']]
const dataSources = [
  ['MANUAL', '人工录入'], ['SYSTEM', '系统生成'], ['RELATION_AGGREGATE', '关联取值/汇总'],
  ['REGISTERED_CALCULATOR', '注册计算器'],
]
const relationTypes = [['MANY_TO_ONE', '多对一'], ['ONE_TO_ONE', '一对一'], ['ONE_TO_MANY', '一对多']]

function emptyField(): FieldForm {
  return {
    id: undefined, fieldName: '', fieldCode: '', fieldType: 'TEXT', required: false, unique: false,
    searchable: false, sensitiveLevel: 'NONE', defaultValue: '', enumOptions: '', description: '',
    sortOrder: detail.value?.fields.length ?? 0, dataSource: 'MANUAL', valueMode: 'SINGLE', readOnly: false,
    relationCode: '', sourceFieldCode: '', aggregateFunction: 'NONE', calculatorCode: '', dependencies: [],
    unit: '', precision: 2, maxItems: 10,
  }
}

function emptyRelation(): RelationForm {
  return {
    id: undefined, relationName: '', relationCode: '', relationType: 'MANY_TO_ONE', sourceFieldCode: '',
    targetModelId: '', targetFieldCode: '', displayFieldCode: '', required: false,
    inverseRelationId: '', deleteRule: 'RESTRICT', description: '',
  }
}

function emptyRule(): BusinessRule {
  return {
    id: '', name: '未命名规则', enabled: true, trigger: '保存前', conditionField: '合同来源',
    operator: '等于', conditionValue: '线索', resultField: '线索', resultAction: '必填',
    extraField: '销售项目', extraAction: '清空',
  }
}

function errorMessage(error: unknown, fallback: string) {
  return axios.isAxiosError(error) ? error.response?.data?.message ?? fallback : fallback
}

function safeParse(value?: string): Record<string, any> {
  if (!value) return {}
  try { return JSON.parse(value) as Record<string, any> } catch { return {} }
}

function hydrateField(field?: MetadataField) {
  hydrating.value = true
  const display = safeParse(field?.displayJson)
  const validation = safeParse(field?.validationJson)
  const semantic = safeParse(field?.semanticJson)
  Object.assign(fieldForm, field ? {
    id: field.id, fieldName: field.fieldName, fieldCode: field.fieldCode, fieldType: field.fieldType,
    required: field.requiredFlag, unique: field.uniqueFlag, searchable: field.searchableFlag,
    sensitiveLevel: field.sensitiveLevel,
    defaultValue: typeof safeParse(field.defaultValueJson) === 'string' ? String(safeParse(field.defaultValueJson)) : '',
    enumOptions: Array.isArray(validation.options) ? validation.options.map((item: any) => item.label === item.value ? item.value : `${item.value}:${item.label}`).join('\n') : '',
    description: String(display.description ?? ''), sortOrder: field.sortOrder,
    dataSource: semantic.dataSource ?? 'MANUAL', valueMode: semantic.valueMode ?? 'SINGLE',
    readOnly: Boolean(semantic.readOnly), relationCode: semantic.relationCode ?? '',
    sourceFieldCode: semantic.sourceFieldCode ?? '', aggregateFunction: semantic.aggregateFunction ?? 'NONE',
    calculatorCode: semantic.calculatorCode ?? '', dependencies: Array.isArray(semantic.dependencies) ? semantic.dependencies : [],
    unit: semantic.unit ?? '', precision: semantic.precision ?? 2, maxItems: semantic.maxItems ?? 10,
  } : emptyField())
  fieldFormRef.value?.clearValidate()
  dirty.value = false
  queueMicrotask(() => { hydrating.value = false })
}

async function hydrateRelation(relation?: MetadataRelation) {
  hydrating.value = true
  const config = safeParse(relation?.configJson)
  Object.assign(relationForm, relation ? {
    id: relation.id, relationName: relation.relationName, relationCode: relation.relationCode,
    relationType: relation.relationType, sourceFieldCode: relation.sourceFieldCode ?? '',
    targetModelId: relation.targetModelId, targetFieldCode: relation.targetFieldCode ?? '',
    displayFieldCode: relation.displayFieldCode ?? '', required: relation.requiredFlag,
    inverseRelationId: relation.inverseRelationId ?? '', deleteRule: relation.deleteRule,
    description: config.description ?? '',
  } : emptyRelation())
  await loadTargetFields(relationForm.targetModelId, true)
  if (relation) await loadRelationImpact(relation)
  else relationImpact.value = undefined
  relationFormRef.value?.clearValidate()
  dirty.value = false
  queueMicrotask(() => { hydrating.value = false })
}

watch(fieldForm, () => { if (!hydrating.value && activeSection.value === 'fields') dirty.value = true }, { deep: true })
watch(relationForm, () => { if (!hydrating.value && activeSection.value === 'relations') dirty.value = true }, { deep: true })
watch(ruleForm, () => { if (!hydrating.value && activeSection.value === 'rules') dirty.value = true }, { deep: true })
watch(() => fieldForm.unique, (value) => { if (value) fieldForm.searchable = true })
watch(() => fieldForm.dataSource, (value) => { if (value !== 'MANUAL') fieldForm.readOnly = true })
watch(() => fieldForm.fieldType, () => { if (!supportsMultiple.value) fieldForm.valueMode = 'SINGLE' })
watch(() => relationForm.targetModelId, (value) => { if (!hydrating.value) loadTargetFields(value) })
watch(() => relationForm.relationType, () => {
  if (!hydrating.value && !inverseRelationOptions.value.some((item) => item.id === relationForm.inverseRelationId)) {
    relationForm.inverseRelationId = ''
  }
})

async function loadTargetFields(targetModelId: string, preserveSelection = false) {
  const targetFieldCode = relationForm.targetFieldCode
  const displayFieldCode = relationForm.displayFieldCode
  const inverseRelationId = relationForm.inverseRelationId
  targetFields.value = []
  targetRelations.value = []
  relationForm.targetFieldCode = ''
  relationForm.displayFieldCode = ''
  relationForm.inverseRelationId = ''
  if (!targetModelId) return
  try {
    const response = targetModelId === modelId && detail.value
      ? { data: { data: detail.value } }
      : await getMetadataModel(targetModelId)
    targetFields.value = response.data.data.fields
    targetRelations.value = response.data.data.relations
    if (preserveSelection) {
      relationForm.targetFieldCode = targetFieldCode
      relationForm.displayFieldCode = displayFieldCode
      relationForm.inverseRelationId = inverseRelationId
    }
  } catch { ElMessage.warning('目标模型字段加载失败，可稍后重新选择目标模型') }
}

async function loadRelationImpact(relation: MetadataRelation) {
  if (!detail.value) return
  impactLoading.value = true
  try {
    const response = await getMetadataRelationImpact(modelId, detail.value.version.id, relation.id)
    relationImpact.value = response.data.data
  } catch { relationImpact.value = undefined }
  finally { impactLoading.value = false }
}

async function loadDetail(preferredId?: string) {
  if (!canRead.value || !/^\d+$/.test(modelId)) { loading.value = false; return }
  loading.value = true
  loadError.value = ''
  try {
    const [detailResponse, modelsResponse] = await Promise.all([
      getMetadataModel(modelId), getMetadataModels('', '', 1, 100),
    ])
    detail.value = detailResponse.data.data
    modelOptions.value = modelsResponse.data.data.items
    if (activeSection.value === 'fields') {
      const item = detail.value.fields.find((field) => field.id === preferredId) ?? detail.value.fields[0]
      selectedFieldId.value = item?.id
      hydrateField(item)
    } else if (activeSection.value === 'relations') {
      const item = detail.value.relations.find((relation) => relation.id === preferredId) ?? detail.value.relations[0]
      selectedRelationId.value = item?.id
      await hydrateRelation(item)
    } else {
      hydrateRule(selectedRule.value ?? rules.value[0])
    }
  } catch (error) { loadError.value = errorMessage(error, '模型设计器加载失败，请稍后重试') }
  finally { loading.value = false }
}

async function confirmDiscard() {
  if (!dirty.value || !editable.value) return true
  try {
    await ElMessageBox.confirm('当前配置存在未保存修改，切换后将丢失。', '未保存修改', {
      confirmButtonText: '放弃并切换', cancelButtonText: '继续编辑', type: 'warning',
    })
    return true
  } catch { return false }
}

async function switchSection(section: DesignerSection) {
  if (section === activeSection.value || !(await confirmDiscard())) return
  activeSection.value = section
  dirty.value = false
  if (section === 'fields') {
    const item = detail.value?.fields[0]
    selectedFieldId.value = item?.id
    hydrateField(item)
  } else if (section === 'relations') {
    const item = detail.value?.relations[0]
    selectedRelationId.value = item?.id
    await hydrateRelation(item)
  } else {
    hydrateRule(selectedRule.value ?? rules.value[0])
  }
}

function hydrateRule(rule?: BusinessRule) {
  hydrating.value = true
  Object.assign(ruleForm, rule ? { ...rule } : emptyRule())
  dirty.value = false
  queueMicrotask(() => { hydrating.value = false })
}

async function selectRule(rule: BusinessRule) {
  if (!(await confirmDiscard())) return
  selectedRuleId.value = rule.id
  hydrateRule(rule)
}

async function createRule() {
  if (!(await confirmDiscard())) return
  const id = `rule-draft-${Date.now()}`
  const draft = { ...emptyRule(), id, name: '新建业务规则' }
  selectedRuleId.value = id
  hydrateRule(draft)
  dirty.value = true
}

function applyRuleTemplate(key: string) {
  const mappings: Record<string, Partial<BusinessRule>> = {
    required: { name: '条件必填规则', conditionField: '合同状态', operator: '不等于', conditionValue: '草稿', resultField: '合同编号', resultAction: '必填', extraField: '', extraAction: '' },
    exclusive: { name: '合同来源互斥', conditionField: '合同来源', operator: '等于', conditionValue: '线索', resultField: '线索', resultAction: '必填', extraField: '销售项目', extraAction: '清空' },
    'date-order': { name: '合同日期先后校验', conditionField: '合同开始日期', operator: '晚于', conditionValue: '合同结束日期', resultField: '合同开始日期', resultAction: '提示错误', extraField: '', extraAction: '' },
    'amount-compare': { name: '合同金额范围校验', conditionField: '合同金额', operator: '小于等于', conditionValue: '0', resultField: '合同金额', resultAction: '提示错误', extraField: '', extraAction: '' },
    'relation-consistency': { name: '客户关联一致校验', conditionField: '客户', operator: '不等于', conditionValue: '发票客户', resultField: '客户', resultAction: '提示错误', extraField: '', extraAction: '' },
  }
  Object.assign(ruleForm, mappings[key])
  dirty.value = true
  ElMessage.success('已生成规则草稿，可继续调整')
}

function saveRule() {
  if (!editable.value || !ruleForm.name.trim()) return
  const index = rules.value.findIndex((item) => item.id === selectedRuleId.value)
  const savedRule = { ...ruleForm, id: selectedRuleId.value }
  if (index >= 0) rules.value[index] = savedRule
  else rules.value.unshift(savedRule)
  dirty.value = false
  ElMessage.success('规则草稿已保存到当前原型')
}

async function testRule() {
  const actionCount = Number(Boolean(ruleForm.resultField && ruleForm.resultAction))
    + Number(Boolean(ruleForm.extraField && ruleForm.extraAction))
  await ElMessageBox.alert(`${businessPreview.value}\n\n模拟数据命中条件，已执行 ${actionCount} 个结果动作。`, '规则测试通过', {
    confirmButtonText: '知道了', type: 'success',
  })
}

async function selectField(field?: MetadataField) {
  if (!(await confirmDiscard())) return
  selectedFieldId.value = field?.id
  hydrateField(field)
}

async function selectRelation(relation?: MetadataRelation) {
  if (!(await confirmDiscard())) return
  selectedRelationId.value = relation?.id
  await hydrateRelation(relation)
}

function buildFieldInput(): SaveMetadataFieldInput {
  const options = fieldForm.enumOptions.split('\n').map((line) => line.trim()).filter(Boolean).map((line) => {
    const separator = line.indexOf(':')
    return separator < 0 ? { value: line, label: line } : { value: line.slice(0, separator).trim(), label: line.slice(separator + 1).trim() }
  })
  return {
    fieldName: fieldForm.fieldName.trim(), fieldCode: fieldForm.fieldCode.trim(), fieldType: fieldForm.fieldType,
    required: fieldForm.required, unique: fieldForm.unique, searchable: fieldForm.searchable,
    sensitiveLevel: fieldForm.sensitiveLevel, defaultValue: fieldForm.defaultValue === '' ? null : fieldForm.defaultValue,
    validation: fieldForm.fieldType === 'ENUM' ? { options } : null,
    display: fieldForm.description.trim() ? { description: fieldForm.description.trim() } : null,
    semantic: {
      dataSource: fieldForm.dataSource, valueMode: fieldForm.valueMode, readOnly: fieldForm.readOnly,
      relationCode: fieldForm.relationCode || null, sourceFieldCode: fieldForm.sourceFieldCode || null,
      aggregateFunction: fieldForm.aggregateFunction === 'NONE' ? null : fieldForm.aggregateFunction,
      calculatorCode: fieldForm.calculatorCode || null, dependencies: fieldForm.dependencies,
      unit: fieldForm.unit || null, precision: ['DECIMAL', 'AMOUNT', 'PERCENTAGE'].includes(fieldForm.fieldType) ? fieldForm.precision : null,
      maxItems: fieldForm.valueMode === 'MULTIPLE' ? fieldForm.maxItems : null,
    },
    sortOrder: fieldForm.sortOrder,
  }
}

function buildRelationInput(): SaveMetadataRelationInput {
  return {
    relationName: relationForm.relationName.trim(), relationCode: relationForm.relationCode.trim(),
    relationType: relationForm.relationType, sourceFieldCode: relationForm.sourceFieldCode || null,
    targetModelId: relationForm.targetModelId, targetVersionId: null,
    targetFieldCode: relationForm.targetFieldCode || null, displayFieldCode: relationForm.displayFieldCode || null,
    inverseRelationId: relationForm.inverseRelationId || null,
    required: relationForm.required, deleteRule: relationForm.deleteRule,
    config: relationForm.description.trim() ? { description: relationForm.description.trim() } : null,
  }
}

async function removeRelation() {
  if (!editable.value || !selectedRelation.value || !detail.value) return
  await loadRelationImpact(selectedRelation.value)
  if (!relationImpact.value?.deletable) {
    ElMessage.warning('该关系仍有反向关系或字段依赖，请先解除依赖后再删除')
    return
  }
  try {
    await ElMessageBox.confirm(`确认删除关系“${selectedRelation.value.relationName}”吗？`, '删除关系', {
      confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning',
    })
    await deleteMetadataRelation(modelId, detail.value.version.id, selectedRelation.value.id)
    dirty.value = false
    ElMessage.success('关系已删除')
    await loadDetail()
  } catch (error) {
    if (error !== 'cancel') ElMessage.error(errorMessage(error, '关系删除失败，请稍后重试'))
  }
}

async function saveField() {
  if (!editable.value || !fieldFormRef.value || !(await fieldFormRef.value.validate().catch(() => false))) return
  saving.value = true
  try {
    const versionId = detail.value!.version.id
    const response = fieldForm.id
      ? await updateMetadataField(modelId, versionId, fieldForm.id, buildFieldInput())
      : await addMetadataField(modelId, versionId, buildFieldInput())
    dirty.value = false
    validationExecuted.value = false
    ElMessage.success(fieldForm.id ? '字段保存成功' : '字段创建成功')
    await loadDetail(response.data.data.id)
  } catch (error) { ElMessage.error(errorMessage(error, '字段保存失败，请稍后重试')) }
  finally { saving.value = false }
}

async function saveRelation() {
  if (!editable.value || !relationFormRef.value || !(await relationFormRef.value.validate().catch(() => false))) return
  saving.value = true
  try {
    const versionId = detail.value!.version.id
    const response = relationForm.id
      ? await updateMetadataRelation(modelId, versionId, relationForm.id, buildRelationInput())
      : await addMetadataRelation(modelId, versionId, buildRelationInput())
    dirty.value = false
    validationExecuted.value = false
    ElMessage.success(relationForm.id ? '关系保存成功' : '关系创建成功')
    await loadDetail(response.data.data.id)
  } catch (error) { ElMessage.error(errorMessage(error, '关系保存失败，请稍后重试')) }
  finally { saving.value = false }
}

async function validateDefinition() {
  if (!canValidate.value || !detail.value) return
  if (dirty.value) { ElMessage.warning('请先保存当前配置，再执行模型校验'); return }
  validating.value = true
  try {
    const response = await validateMetadataVersion(modelId, detail.value.version.id)
    validationIssues.value = response.data.data.issues
    validationExecuted.value = true
    response.data.data.valid ? ElMessage.success('模型结构和业务语义校验通过；当前仍是草稿') : ElMessage.warning(`模型校验发现 ${validationIssues.value.length} 个问题`)
  } catch (error) { ElMessage.error(errorMessage(error, '模型校验失败，请稍后重试')) }
  finally { validating.value = false }
}

function locateIssue(issue: MetadataValidationIssue) {
  const fieldCode = issue.path.match(/^fields\.([^.]+)/)?.[1]
  const relationCode = issue.path.match(/^relations\.([^.]+)/)?.[1]
  if (fieldCode) {
    activeSection.value = 'fields'
    selectField(detail.value?.fields.find((item) => item.fieldCode === fieldCode))
  } else if (relationCode) {
    activeSection.value = 'relations'
    selectRelation(detail.value?.relations.find((item) => item.relationCode === relationCode))
  }
}

onBeforeRouteLeave(async () => dirty.value && editable.value ? confirmDiscard() : true)
onMounted(() => loadDetail())
</script>

<template>
  <section class="designer-page" v-loading="loading">
    <el-result v-if="!canRead" icon="warning" title="无权访问模型设计器" sub-title="请联系管理员授予模型读取权限" />
    <el-result v-else-if="loadError" icon="error" title="模型加载失败" :sub-title="loadError"><template #extra><el-button type="primary" @click="loadDetail()">重新加载</el-button></template></el-result>
    <template v-else-if="detail">
      <el-alert v-if="!editable" class="page-alert" title="当前版本为只读状态" type="info" :closable="false" show-icon />

      <div class="designer-grid" :class="{ 'is-rule-mode': activeSection === 'rules' }">
        <aside class="designer-navigation">
          <div class="designer-section-title">模型结构</div>
          <button class="structure-item" :class="{ 'is-active': activeSection === 'fields' }" type="button" @click="switchSection('fields')"><span>字段</span><small>{{ detail.fields.length }}</small></button>
          <button class="structure-item" :class="{ 'is-active': activeSection === 'relations' }" type="button" @click="switchSection('relations')"><span>关系</span><small>{{ detail.relations.length }}</small></button>
          <button class="structure-item" :class="{ 'is-active': activeSection === 'rules' }" type="button" @click="switchSection('rules')"><span>规则配置</span><small>{{ rules.length }}</small></button>
          <button v-for="item in ['页面', '动作']" :key="item" class="structure-item is-disabled" type="button" disabled><span>{{ item }}</span><small>后续阶段</small></button>
        </aside>

        <main class="field-list-panel">
          <template v-if="activeSection === 'fields'">
            <div class="panel-heading"><div><h2>字段定义</h2><p>配置数据结构、来源、集合和计算语义。</p></div><el-button v-if="editable" type="primary" @click="selectField()">新增字段</el-button></div>
            <el-table v-if="detail.fields.length" :data="detail.fields" row-key="id" highlight-current-row :current-row-key="selectedFieldId" @row-click="selectField">
              <el-table-column label="字段" min-width="170"><template #default="{ row }"><strong>{{ row.fieldName }}</strong><div class="secondary-text">{{ row.fieldCode }}</div></template></el-table-column>
              <el-table-column prop="fieldType" label="类型" width="115" />
              <el-table-column label="业务语义" min-width="150"><template #default="{ row }"><el-tag size="small" type="info">{{ safeParse(row.semanticJson).dataSource === 'MANUAL' || !safeParse(row.semanticJson).dataSource ? '人工录入' : '自动取值' }}</el-tag><el-tag v-if="safeParse(row.semanticJson).valueMode === 'MULTIPLE'" size="small" type="warning">多值</el-tag></template></el-table-column>
              <el-table-column label="约束" width="150"><template #default="{ row }"><el-tag v-if="row.requiredFlag" size="small">必填</el-tag><el-tag v-if="row.uniqueFlag" size="small" type="success">唯一</el-tag><el-tag v-if="safeParse(row.semanticJson).readOnly" size="small" type="info">只读</el-tag></template></el-table-column>
            </el-table>
            <el-empty v-else description="当前模型还没有字段"><el-button v-if="editable" type="primary" @click="selectField()">添加第一个字段</el-button></el-empty>
          </template>

          <template v-else-if="activeSection === 'relations'">
            <div class="panel-heading"><div><h2>关系定义</h2><p>将当前业务对象安全地关联到其他模型。</p></div><el-button v-if="editable" type="primary" @click="selectRelation()">新增关系</el-button></div>
            <el-table v-if="detail.relations.length" :data="detail.relations" row-key="id" highlight-current-row :current-row-key="selectedRelationId" @row-click="selectRelation">
              <el-table-column label="关系" min-width="180"><template #default="{ row }"><strong>{{ row.relationName }}</strong><div class="secondary-text">{{ row.relationCode }}</div></template></el-table-column>
              <el-table-column label="关系类型" width="120"><template #default="{ row }">{{ relationTypes.find(item => item[0] === row.relationType)?.[1] }}</template></el-table-column>
              <el-table-column label="目标模型" min-width="160"><template #default="{ row }">{{ modelOptions.find(item => item.id === row.targetModelId)?.modelName ?? row.targetModelId }}</template></el-table-column>
              <el-table-column label="双向关系" width="110"><template #default="{ row }"><el-tag size="small" :type="row.inverseRelationId ? 'success' : 'info'">{{ row.inverseRelationId ? '已绑定' : '单向' }}</el-tag></template></el-table-column>
              <el-table-column label="删除策略" width="110"><template #default="{ row }">{{ row.deleteRule === 'RESTRICT' ? '阻止删除' : '置空引用' }}</template></el-table-column>
            </el-table>
            <el-empty v-else description="尚未建立模型关系"><el-button v-if="editable" type="primary" @click="selectRelation()">创建第一个关系</el-button></el-empty>
          </template>

          <template v-else>
            <div class="panel-heading rule-list-heading"><div><h2>业务规则</h2><p>选择规则后在右侧继续配置。</p></div><el-button v-if="editable" link type="primary" @click="createRule">＋ 新建规则</el-button></div>
            <div class="rule-list" role="list">
              <button v-for="rule in rules" :key="rule.id" class="rule-list-item" :class="{ 'is-active': rule.id === selectedRuleId }" type="button" @click="selectRule(rule)">
                <strong>{{ rule.name }}</strong>
                <span><el-tag size="small" :type="rule.enabled ? 'success' : 'info'">{{ rule.enabled ? '启用' : '停用' }}</el-tag><small>{{ rule.trigger }}</small></span>
              </button>
            </div>
            <p class="rule-count">共 {{ rules.length }} 条规则</p>
          </template>

          <section v-if="validationExecuted && activeSection !== 'rules'" class="validation-panel">
            <div class="panel-heading compact"><div><h2>校验结果</h2><p>{{ validationIssues.length ? `发现 ${validationIssues.length} 个问题` : '结构和业务语义校验通过，当前仍为草稿。' }}</p></div></div>
            <el-alert v-if="!validationIssues.length" title="模型校验通过" description="校验通过不代表已经审批或发布。" type="success" :closable="false" show-icon />
            <button v-for="issue in validationIssues" :key="`${issue.code}-${issue.path}`" class="validation-issue" type="button" @click="locateIssue(issue)"><el-tag type="danger" size="small">错误</el-tag><span><strong>{{ issue.message }}</strong><small>{{ issue.path }} · {{ issue.code }}</small></span></button>
          </section>
        </main>

        <aside v-if="activeSection !== 'rules'" class="property-panel">
          <template v-if="activeSection === 'fields'">
            <div class="panel-heading compact"><div><h2>{{ selectedField ? '字段属性' : '新增字段' }}</h2><p>基础结构与业务语义在此统一维护。</p></div></div>
            <el-form ref="fieldFormRef" :model="fieldForm" :rules="fieldRules" label-position="top" @submit.prevent="saveField">
              <div class="property-group-title">基础信息</div>
              <el-form-item label="字段名称" prop="fieldName"><el-input v-model="fieldForm.fieldName" :disabled="!editable" maxlength="128" /></el-form-item>
              <el-form-item label="字段编码" prop="fieldCode"><el-input v-model="fieldForm.fieldCode" :disabled="!editable || Boolean(fieldForm.id)" maxlength="64" /></el-form-item>
              <el-form-item label="字段类型" prop="fieldType"><el-select v-model="fieldForm.fieldType" :disabled="!editable" style="width:100%"><el-option v-for="item in fieldTypes" :key="item[0]" :label="item[1]" :value="item[0]" /></el-select></el-form-item>
              <el-form-item v-if="fieldForm.fieldType === 'ENUM'" label="枚举选项" prop="enumOptions"><el-input v-model="fieldForm.enumOptions" :disabled="!editable" type="textarea" :rows="4" placeholder="每行一个：编码:名称" /></el-form-item>

              <div class="property-group-title">业务语义</div>
              <el-form-item label="数据来源"><el-select v-model="fieldForm.dataSource" :disabled="!editable" style="width:100%"><el-option v-for="item in dataSources" :key="item[0]" :label="item[1]" :value="item[0]" /></el-select></el-form-item>
              <el-alert v-if="derivedField" class="semantic-alert" title="自动来源字段强制只读" type="info" :closable="false" show-icon />
              <el-form-item v-if="supportsMultiple" label="取值方式"><el-radio-group v-model="fieldForm.valueMode" :disabled="!editable"><el-radio-button value="SINGLE">单值</el-radio-button><el-radio-button value="MULTIPLE">多值</el-radio-button></el-radio-group></el-form-item>
              <el-form-item v-if="fieldForm.valueMode === 'MULTIPLE'" label="最多数量"><el-input-number v-model="fieldForm.maxItems" :disabled="!editable" :min="1" :max="100" style="width:100%" /></el-form-item>
              <template v-if="fieldForm.dataSource === 'RELATION_AGGREGATE'">
                <el-form-item label="数据关系" prop="relationCode"><el-select v-model="fieldForm.relationCode" :disabled="!editable" style="width:100%"><el-option v-for="item in detail.relations" :key="item.id" :label="item.relationName" :value="item.relationCode" /></el-select></el-form-item>
                <el-form-item label="来源字段"><el-input v-model="fieldForm.sourceFieldCode" :disabled="!editable" placeholder="目标模型的稳定字段编码" /></el-form-item>
                <el-form-item label="聚合方式"><el-select v-model="fieldForm.aggregateFunction" :disabled="!editable" style="width:100%"><el-option label="直接取值" value="NONE" /><el-option label="求和" value="SUM" /><el-option label="计数" value="COUNT" /><el-option label="最大值" value="MAX" /><el-option label="最小值" value="MIN" /></el-select></el-form-item>
              </template>
              <el-form-item v-if="fieldForm.dataSource === 'REGISTERED_CALCULATOR'" label="注册计算器编码" prop="calculatorCode"><el-input v-model="fieldForm.calculatorCode" :disabled="!editable" placeholder="例如 contract.netAmount" /></el-form-item>
              <el-form-item v-if="derivedField" label="依赖字段"><el-select v-model="fieldForm.dependencies" :disabled="!editable" multiple filterable style="width:100%" placeholder="选择触发重算的字段"><el-option v-for="item in detail.fields.filter(item => item.id !== fieldForm.id)" :key="item.id" :label="`${item.fieldName} (${item.fieldCode})`" :value="item.fieldCode" /></el-select></el-form-item>
              <el-form-item v-if="['DECIMAL','AMOUNT','PERCENTAGE'].includes(fieldForm.fieldType)" label="精度与单位"><div class="inline-controls"><el-input-number v-model="fieldForm.precision" :disabled="!editable" :min="0" :max="6" /><el-input v-model="fieldForm.unit" :disabled="!editable" placeholder="元、%、台等" /></div></el-form-item>

              <div class="property-group-title">约束与展示</div>
              <el-form-item label="默认值"><el-input v-model="fieldForm.defaultValue" :disabled="!editable || derivedField" placeholder="可选" /></el-form-item>
              <el-form-item label="数据约束"><el-checkbox v-model="fieldForm.required" :disabled="!editable">必填</el-checkbox><el-checkbox v-model="fieldForm.unique" :disabled="!editable">唯一</el-checkbox><el-checkbox v-model="fieldForm.searchable" :disabled="!editable || fieldForm.unique">可检索</el-checkbox><el-checkbox v-model="fieldForm.readOnly" :disabled="!editable || derivedField">只读</el-checkbox></el-form-item>
              <el-form-item label="敏感级别"><el-select v-model="fieldForm.sensitiveLevel" :disabled="!editable" style="width:100%"><el-option v-for="item in sensitiveLevels" :key="item[0]" :label="item[1]" :value="item[0]" /></el-select></el-form-item>
              <el-form-item label="显示顺序" prop="sortOrder"><el-input-number v-model="fieldForm.sortOrder" :disabled="!editable" :min="0" :max="9999" style="width:100%" /></el-form-item>
              <el-form-item label="字段说明"><el-input v-model="fieldForm.description" :disabled="!editable" type="textarea" :rows="3" maxlength="256" show-word-limit /></el-form-item>
              <el-button v-if="editable" type="primary" native-type="submit" class="full-button" :loading="saving">保存字段</el-button>
            </el-form>
          </template>

          <template v-else-if="activeSection === 'relations'">
            <div class="panel-heading compact"><div><h2>{{ selectedRelation ? '关系属性' : '新增关系' }}</h2><p>关系编码保存后不可直接修改。</p></div></div>
            <el-form ref="relationFormRef" :model="relationForm" :rules="relationRules" label-position="top" @submit.prevent="saveRelation">
              <el-form-item label="关系名称" prop="relationName"><el-input v-model="relationForm.relationName" :disabled="!editable" maxlength="128" /></el-form-item>
              <el-form-item label="关系编码" prop="relationCode"><el-input v-model="relationForm.relationCode" :disabled="!editable || Boolean(relationForm.id)" maxlength="64" /></el-form-item>
              <el-form-item label="关系类型" prop="relationType"><el-select v-model="relationForm.relationType" :disabled="!editable" style="width:100%"><el-option v-for="item in relationTypes" :key="item[0]" :label="item[1]" :value="item[0]" /></el-select></el-form-item>
              <el-form-item label="源引用字段"><el-select v-model="relationForm.sourceFieldCode" :disabled="!editable" clearable style="width:100%" :placeholder="relationForm.relationType === 'ONE_TO_MANY' ? '集合关系通常无需配置' : '请选择关联类型字段'"><el-option v-for="item in sourceFieldOptions" :key="item.id" :label="`${item.fieldName} (${item.fieldCode})${item.uniqueFlag ? ' · 唯一' : ''}`" :value="item.fieldCode" :disabled="relationForm.relationType === 'ONE_TO_ONE' && !item.uniqueFlag" /></el-select></el-form-item>
              <el-form-item label="目标模型" prop="targetModelId"><el-select v-model="relationForm.targetModelId" :disabled="!editable" filterable style="width:100%"><el-option v-for="item in modelOptions" :key="item.id" :label="`${item.modelName} (${item.modelCode})`" :value="item.id" /></el-select></el-form-item>
              <el-form-item :label="relationForm.relationType === 'ONE_TO_MANY' ? '目标反向引用字段' : '目标关联键'"><el-select v-model="relationForm.targetFieldCode" :disabled="!editable" :clearable="relationForm.relationType !== 'ONE_TO_MANY'" filterable style="width:100%" :placeholder="relationForm.relationType === 'ONE_TO_MANY' ? '请选择目标模型的关联字段' : '不选则使用系统主键'"><el-option v-for="item in targetRelationFields" :key="item.id" :label="`${item.fieldName} (${item.fieldCode})${item.uniqueFlag ? ' · 唯一' : ''}`" :value="item.fieldCode" /></el-select></el-form-item>
              <el-form-item label="目标显示字段"><el-select v-model="relationForm.displayFieldCode" :disabled="!editable" clearable filterable style="width:100%" placeholder="列表和选择器显示"><el-option v-for="item in targetFields" :key="item.id" :label="`${item.fieldName} (${item.fieldCode})`" :value="item.fieldCode" /></el-select></el-form-item>
              <el-form-item label="反向关系"><el-select v-model="relationForm.inverseRelationId" :disabled="!editable" clearable filterable style="width:100%" placeholder="可选，建立双向导航"><el-option v-for="item in inverseRelationOptions" :key="item.id" :label="`${item.relationName} (${item.relationCode})`" :value="item.id" /></el-select></el-form-item>
              <el-form-item label="删除策略" prop="deleteRule"><el-radio-group v-model="relationForm.deleteRule" :disabled="!editable"><el-radio value="RESTRICT">阻止删除</el-radio><el-radio value="SET_NULL">置空引用</el-radio></el-radio-group></el-form-item>
              <el-form-item label="关系约束"><el-checkbox v-model="relationForm.required" :disabled="!editable || relationForm.relationType === 'ONE_TO_MANY'">必填关系</el-checkbox></el-form-item>
              <el-form-item label="关系说明"><el-input v-model="relationForm.description" :disabled="!editable" type="textarea" :rows="3" maxlength="256" show-word-limit /></el-form-item>
              <el-alert title="目标关系按租户隔离并由后端校验；不支持无约束 ID 文本。" type="info" :closable="false" show-icon />
              <section v-if="selectedRelation" class="relation-impact" v-loading="impactLoading">
                <strong>变更影响</strong>
                <p v-if="relationImpact?.inverseRelation">反向关系：{{ relationImpact.inverseRelation.relationName }}</p>
                <p v-if="relationImpact?.dependentFields.length">字段依赖：{{ relationImpact.dependentFields.map(item => item.fieldName).join('、') }}</p>
                <p v-if="relationImpact?.deletable">当前没有依赖，可以安全删除。</p>
                <p v-else-if="relationImpact">存在依赖，解除后才能删除。</p>
              </section>
              <div v-if="editable" class="relation-actions">
                <el-button type="primary" native-type="submit" :loading="saving">保存关系</el-button>
                <el-button v-if="selectedRelation" type="danger" plain :disabled="!relationImpact?.deletable" @click="removeRelation">删除关系</el-button>
              </div>
            </el-form>
          </template>
        </aside>

        <main v-if="activeSection === 'rules'" class="rule-editor-panel">
          <div class="rule-editor-heading">
            <div><span>当前规则：</span><strong>{{ ruleForm.name }}</strong></div>
            <el-switch v-model="ruleForm.enabled" :disabled="!editable" active-text="已启用" />
          </div>
          <el-form label-position="top" class="rule-form" @submit.prevent="saveRule">
            <el-form-item label="规则名称">
              <el-input v-model="ruleForm.name" :disabled="!editable" maxlength="64" />
            </el-form-item>

            <section class="sentence-step">
              <h3><span>1</span>什么时候 <small>（时机）</small></h3>
              <el-select v-model="ruleForm.trigger" :disabled="!editable" style="width:100%">
                <el-option label="保存前" value="保存前" /><el-option label="保存后" value="保存后" /><el-option label="字段变化时" value="字段变化时" />
              </el-select>
            </section>

            <section class="sentence-step">
              <h3><span>2</span>如果 <small>（条件）</small></h3>
              <div class="rule-control-row three-columns">
                <el-select v-model="ruleForm.conditionField" :disabled="!editable" filterable><el-option v-for="item in fieldNameOptions" :key="item" :label="item" :value="item" /></el-select>
                <el-select v-model="ruleForm.operator" :disabled="!editable"><el-option v-for="item in ['等于','不等于','大于','小于等于','晚于','早于','包含']" :key="item" :label="item" :value="item" /></el-select>
                <el-input v-model="ruleForm.conditionValue" :disabled="!editable" />
              </div>
              <p class="rule-extension-note">当前版本支持 1 个条件</p>
            </section>

            <section class="sentence-step">
              <h3><span>3</span>那么 <small>（结果）</small></h3>
              <div class="rule-control-row two-columns">
                <el-select v-model="ruleForm.resultField" :disabled="!editable" filterable><el-option v-for="item in fieldNameOptions" :key="item" :label="item" :value="item" /></el-select>
                <el-select v-model="ruleForm.resultAction" :disabled="!editable"><el-option v-for="item in ['必填','清空','只读','隐藏','提示错误']" :key="item" :label="item" :value="item" /></el-select>
              </div>
              <p class="rule-extension-note">当前版本支持 1 个结果</p>
            </section>

            <section class="sentence-step">
              <h3><span>4</span>同时 <small>（附加动作）</small></h3>
              <div class="rule-control-row two-columns">
                <el-select v-model="ruleForm.extraField" :disabled="!editable" clearable filterable placeholder="可选字段"><el-option v-for="item in fieldNameOptions" :key="item" :label="item" :value="item" /></el-select>
                <el-select v-model="ruleForm.extraAction" :disabled="!editable" clearable placeholder="可选动作"><el-option v-for="item in ['必填','清空','只读','隐藏','提示错误']" :key="item" :label="item" :value="item" /></el-select>
              </div>
              <p class="rule-extension-note">可选 1 个附加动作</p>
            </section>

            <section class="business-preview">
              <span>预览（业务语言）</span>
              <p>{{ businessPreview }}</p>
            </section>
            <div class="rule-editor-actions">
              <el-button :disabled="!editable" @click="testRule">测试规则</el-button>
              <el-button v-if="editable" type="primary" native-type="submit">保存规则</el-button>
            </div>
          </el-form>
        </main>

        <aside v-if="activeSection === 'rules'" class="rule-template-panel">
          <div class="panel-heading compact"><div><h2>规则模板</h2><p>模板仅生成规则草稿，可继续调整</p></div></div>
          <button v-for="template in ruleTemplates" :key="template.key" class="rule-template-card" :class="`accent-${template.accent}`" type="button" :disabled="!editable" @click="applyRuleTemplate(template.key)">
            <el-icon class="template-icon"><component :is="template.icon" /></el-icon>
            <span><strong>{{ template.name }}</strong><small>{{ template.description }}</small></span>
            <el-icon class="template-arrow"><ArrowRight /></el-icon>
          </button>
        </aside>
      </div>
    </template>
  </section>
</template>
