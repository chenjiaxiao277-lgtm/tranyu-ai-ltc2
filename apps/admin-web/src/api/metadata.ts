import { getCsrf, type PageResponse } from './foundation'
import http, { type ApiResponse } from './http'

export interface MetadataModel {
  id: string
  tenantId: string
  modelCode: string
  modelName: string
  modelType: string
  description?: string
  status: string
  currentPublishedVersionId?: string
  createdAt: string
  updatedAt: string
}

export interface MetadataVersion {
  id: string
  tenantId: string
  modelId: string
  versionNo: number
  status: string
  basedOnVersionId?: string
  changeSummary?: string
  definitionHash?: string
  createdAt: string
  updatedAt: string
}

export interface MetadataField {
  id: string
  tenantId: string
  modelId: string
  versionId: string
  fieldCode: string
  fieldName: string
  fieldType: string
  requiredFlag: boolean
  uniqueFlag: boolean
  searchableFlag: boolean
  sensitiveLevel: string
  defaultValueJson?: string
  validationJson?: string
  displayJson?: string
  semanticJson?: string
  sortOrder: number
  createdAt: string
  updatedAt: string
}

export interface MetadataModelDetail {
  model: MetadataModel
  version: MetadataVersion
  fields: MetadataField[]
  relations: MetadataRelation[]
}

export interface MetadataRelation {
  id: string
  tenantId: string
  modelId: string
  versionId: string
  relationCode: string
  relationName: string
  relationType: string
  sourceFieldCode?: string
  targetModelId: string
  targetVersionId?: string
  targetFieldCode?: string
  displayFieldCode?: string
  inverseRelationId?: string
  requiredFlag: boolean
  deleteRule: string
  configJson?: string
  createdAt: string
  updatedAt: string
}

export interface MetadataValidationIssue {
  level: string
  code: string
  path: string
  message: string
}

export interface MetadataValidationResult {
  valid: boolean
  issues: MetadataValidationIssue[]
}

export interface MetadataRelationImpact {
  relationId: string
  inverseRelation?: MetadataRelation
  dependentFields: MetadataField[]
  deletable: boolean
}

export interface CreateMetadataModelInput {
  modelCode: string
  modelName: string
  description?: string
}

export interface SaveMetadataFieldInput {
  fieldCode: string
  fieldName: string
  fieldType: string
  required: boolean
  unique: boolean
  searchable: boolean
  sensitiveLevel: string
  defaultValue: unknown
  validation: unknown
  display: unknown
  semantic: unknown
  sortOrder: number
}

export interface SaveMetadataRelationInput {
  relationCode: string
  relationName: string
  relationType: string
  sourceFieldCode?: string | null
  targetModelId: string
  targetVersionId?: string | null
  targetFieldCode?: string | null
  displayFieldCode?: string | null
  inverseRelationId?: string | null
  required: boolean
  deleteRule: string
  config: unknown
}

async function writeHeaders() {
  const response = await getCsrf()
  const csrf = response.data.data
  return { [csrf.headerName]: csrf.token }
}

export const getMetadataModels = (keyword: string, status: string, page: number, pageSize: number) =>
  http.get<ApiResponse<PageResponse<MetadataModel>>>('/metadata/models', {
    params: { keyword: keyword || undefined, status: status || undefined, page, pageSize },
  })

export const createMetadataModel = async (body: CreateMetadataModelInput) =>
  http.post<ApiResponse<MetadataModelDetail>>('/metadata/models', body, { headers: await writeHeaders() })

export const getMetadataModel = (modelId: string) =>
  http.get<ApiResponse<MetadataModelDetail>>(`/metadata/models/${modelId}`)

export const addMetadataField = async (modelId: string, versionId: string, body: SaveMetadataFieldInput) =>
  http.post<ApiResponse<MetadataField>>(`/metadata/models/${modelId}/versions/${versionId}/fields`, body, {
    headers: await writeHeaders(),
  })

export const updateMetadataField = async (
  modelId: string,
  versionId: string,
  fieldId: string,
  body: SaveMetadataFieldInput,
) =>
  http.put<ApiResponse<MetadataField>>(
    `/metadata/models/${modelId}/versions/${versionId}/fields/${fieldId}`,
    body,
    { headers: await writeHeaders() },
  )

export const addMetadataRelation = async (
  modelId: string,
  versionId: string,
  body: SaveMetadataRelationInput,
) => http.post<ApiResponse<MetadataRelation>>(
  `/metadata/models/${modelId}/versions/${versionId}/relations`,
  body,
  { headers: await writeHeaders() },
)

export const updateMetadataRelation = async (
  modelId: string,
  versionId: string,
  relationId: string,
  body: SaveMetadataRelationInput,
) => http.put<ApiResponse<MetadataRelation>>(
  `/metadata/models/${modelId}/versions/${versionId}/relations/${relationId}`,
  body,
  { headers: await writeHeaders() },
)

export const getMetadataRelationImpact = (modelId: string, versionId: string, relationId: string) =>
  http.get<ApiResponse<MetadataRelationImpact>>(
    `/metadata/models/${modelId}/versions/${versionId}/relations/${relationId}/impact`,
  )

export const deleteMetadataRelation = async (modelId: string, versionId: string, relationId: string) =>
  http.delete<ApiResponse<null>>(
    `/metadata/models/${modelId}/versions/${versionId}/relations/${relationId}`,
    { headers: await writeHeaders() },
  )

export const validateMetadataVersion = async (modelId: string, versionId: string) =>
  http.post<ApiResponse<MetadataValidationResult>>(
    `/metadata/models/${modelId}/versions/${versionId}/validation`,
    undefined,
    { headers: await writeHeaders() },
  )
