<script setup lang="ts">
import axios from 'axios'
import { computed, onMounted, reactive, ref, watchEffect } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import {
  createMetadataModel,
  getMetadataModels,
  type MetadataModel,
} from '../api/metadata'
import { useSessionStore } from '../stores/session'
import { usePageHeaderStore } from '../stores/pageHeader'

const route = useRoute()
const router = useRouter()
const session = useSessionStore()
const pageHeader = usePageHeaderStore()
const loading = ref(false)
const loadError = ref('')
const models = ref<MetadataModel[]>([])
const total = ref(0)
const pageSize = 20
const keyword = ref(typeof route.query.keyword === 'string' ? route.query.keyword : '')
const status = ref(typeof route.query.status === 'string' ? route.query.status : '')
const page = ref(Number(route.query.page) > 0 ? Number(route.query.page) : 1)
const createVisible = ref(false)
const createLoading = ref(false)
const createFormRef = ref<FormInstance>()
const createForm = reactive({ modelName: '', modelCode: '', description: '' })
const modelCodeError = ref('')

const canRead = computed(() => session.can('metadata:model:read'))
const canWrite = computed(() => session.can('metadata:model:write'))

watchEffect(() => {
  pageHeader.set({
    title: '模型中心',
    subtitle: '用受控模型定义承载企业扩展业务，当前开放模型与字段配置。',
    actions: canWrite.value ? [{ key: 'create-model', label: '新建模型', type: 'primary', onClick: openCreate }] : [],
  })
})
const createRules: FormRules = {
  modelName: [
    { required: true, message: '请输入模型名称', trigger: 'blur' },
    { max: 128, message: '模型名称不能超过 128 个字符', trigger: 'blur' },
  ],
  modelCode: [
    { required: true, message: '请输入模型编码', trigger: 'blur' },
    { pattern: /^[A-Za-z][A-Za-z0-9_]{1,63}$/, message: '以字母开头，仅允许字母、数字、下划线，长度 2～64 位', trigger: 'blur' },
  ],
  description: [{ max: 512, message: '说明不能超过 512 个字符', trigger: 'blur' }],
}

function errorMessage(error: unknown, fallback: string) {
  return axios.isAxiosError(error) ? error.response?.data?.message ?? fallback : fallback
}

function formatDate(value?: string) {
  return value ? new Date(value).toLocaleString('zh-CN', { hour12: false }) : '—'
}

function modelStatus(model: MetadataModel) {
  if (model.status === 'INACTIVE') return { label: '已停用', type: 'info' as const }
  if (model.currentPublishedVersionId) return { label: '已发布', type: 'success' as const }
  return { label: '草稿', type: 'warning' as const }
}

async function loadModels() {
  if (!canRead.value) return
  loading.value = true
  loadError.value = ''
  try {
    const response = await getMetadataModels(keyword.value.trim(), status.value, page.value, pageSize)
    models.value = response.data.data.items
    total.value = response.data.data.total
  } catch (error) {
    loadError.value = errorMessage(error, '模型目录加载失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

async function search() {
  page.value = 1
  await syncQueryAndLoad()
}

async function clearSearch() {
  keyword.value = ''
  status.value = ''
  page.value = 1
  await syncQueryAndLoad()
}

async function changePage(nextPage: number) {
  page.value = nextPage
  await syncQueryAndLoad()
}

async function syncQueryAndLoad() {
  await router.replace({
    query: {
      keyword: keyword.value.trim() || undefined,
      status: status.value || undefined,
      page: page.value > 1 ? String(page.value) : undefined,
    },
  })
  await loadModels()
}

function openCreate() {
  Object.assign(createForm, { modelName: '', modelCode: '', description: '' })
  modelCodeError.value = ''
  createFormRef.value?.clearValidate()
  createVisible.value = true
}

async function submitCreate() {
  if (!createFormRef.value || !(await createFormRef.value.validate().catch(() => false))) return
  createLoading.value = true
  modelCodeError.value = ''
  try {
    const response = await createMetadataModel({
      modelName: createForm.modelName.trim(),
      modelCode: createForm.modelCode.trim(),
      description: createForm.description.trim() || undefined,
    })
    ElMessage.success('模型与 V1 草稿创建成功')
    createVisible.value = false
    await router.push({ name: 'metadata-designer', params: { modelId: response.data.data.model.id } })
  } catch (error) {
    const message = errorMessage(error, '模型创建失败，请稍后重试')
    if (axios.isAxiosError(error) && error.response?.data?.code === 'METADATA_MODEL_CODE_CONFLICT') {
      modelCodeError.value = message
    } else {
      ElMessage.error(message)
    }
  } finally {
    createLoading.value = false
  }
}

function openDesigner(model: MetadataModel) {
  router.push({ name: 'metadata-designer', params: { modelId: model.id } })
}

onMounted(loadModels)
</script>

<template>
  <section>
    <el-result v-if="!canRead" icon="warning" title="无权访问模型中心" sub-title="请联系管理员授予模型读取权限" />

    <template v-else>
      <el-card shadow="never" class="filter-card">
        <el-form inline @submit.prevent="search">
          <el-form-item label="模型查询">
            <el-input v-model="keyword" clearable placeholder="输入模型名称或编码" style="width: 320px" @keyup.enter="search" @clear="clearSearch" />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="status" clearable placeholder="全部状态" style="width: 150px" @change="search">
              <el-option label="草稿" value="DRAFT" />
              <el-option label="已发布" value="PUBLISHED" />
              <el-option label="已停用" value="INACTIVE" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="loading" @click="search">查询</el-button>
            <el-button @click="clearSearch">重置</el-button>
          </el-form-item>
        </el-form>
      </el-card>

      <el-alert v-if="loadError" class="page-alert" :title="loadError" type="error" :closable="false" show-icon>
        <template #default><el-button text type="primary" @click="loadModels">重新加载</el-button></template>
      </el-alert>

      <el-card v-else shadow="never" class="table-card" v-loading="loading">
        <el-table v-if="models.length" :data="models" row-key="id">
          <el-table-column label="模型" min-width="220">
            <template #default="{ row }">
              <button class="model-link" type="button" @click="openDesigner(row)">{{ row.modelName }}</button>
              <div class="secondary-text">{{ row.modelCode }}</div>
            </template>
          </el-table-column>
          <el-table-column prop="modelType" label="类型" width="120">
            <template #default="{ row }">{{ row.modelType === 'EXTENSION' ? '扩展模型' : '系统模型' }}</template>
          </el-table-column>
          <el-table-column label="状态" width="110">
            <template #default="{ row }"><el-tag :type="modelStatus(row).type" effect="light">{{ modelStatus(row).label }}</el-tag></template>
          </el-table-column>
          <el-table-column label="当前版本" width="110">
            <template #default="{ row }">{{ row.currentPublishedVersionId ? '已发布版本' : 'V1 草稿' }}</template>
          </el-table-column>
          <el-table-column label="更新时间" width="190">
            <template #default="{ row }">{{ formatDate(row.updatedAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="100" fixed="right">
            <template #default="{ row }"><el-button link type="primary" @click="openDesigner(row)">{{ canWrite ? '设计' : '查看' }}</el-button></template>
          </el-table-column>
        </el-table>
        <el-empty v-else :description="keyword ? '没有找到匹配的模型' : '暂无业务模型'">
          <el-button v-if="canWrite" type="primary" @click="openCreate">新建第一个模型</el-button>
        </el-empty>
        <div v-if="total > pageSize" class="pagination-row">
          <el-pagination background layout="prev, pager, next, total" :current-page="page" :page-size="pageSize" :total="total" @current-change="changePage" />
        </div>
      </el-card>
    </template>

    <el-drawer v-model="createVisible" title="新建业务模型" size="480px" destroy-on-close>
      <el-alert title="模型编码用于流程、规则和 Agent 稳定引用，创建后不会被系统静默修改。" type="info" :closable="false" show-icon />
      <el-form ref="createFormRef" class="drawer-form" :model="createForm" :rules="createRules" label-position="top" @submit.prevent="submitCreate">
        <el-form-item label="模型名称" prop="modelName"><el-input v-model="createForm.modelName" maxlength="128" show-word-limit placeholder="例如：设备发运单" /></el-form-item>
        <el-form-item label="模型编码" prop="modelCode" :error="modelCodeError"><el-input v-model="createForm.modelCode" maxlength="64" placeholder="例如：EquipmentShipment" @input="modelCodeError = ''" /></el-form-item>
        <el-form-item label="模型说明" prop="description"><el-input v-model="createForm.description" type="textarea" :rows="4" maxlength="512" show-word-limit placeholder="说明该模型解决的业务问题" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button :disabled="createLoading" @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="createLoading" @click="submitCreate">创建并进入设计</el-button>
      </template>
    </el-drawer>
  </section>
</template>
