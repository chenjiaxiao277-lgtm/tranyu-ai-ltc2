<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { usePageHeaderStore } from '../stores/pageHeader'
import {
  getAudits,
  getOrganizations,
  getRoles,
  getTenant,
  getUsers,
  type AuditLog,
  type Organization,
  type Role,
  type Tenant,
  type UserAccount,
} from '../api/foundation'

const loading = ref(true)
const tenant = ref<Tenant>()
const organizations = ref<Organization[]>([])
const users = ref<UserAccount[]>([])
const roles = ref<Role[]>([])
const audits = ref<AuditLog[]>([])

usePageHeaderStore().set({
  title: '平台基础管理',
  subtitle: '租户、组织、用户、角色、数据权限与审计统一管理。',
})

onMounted(async () => {
  try {
    const results = await Promise.allSettled([getTenant(), getOrganizations(), getUsers(), getRoles(), getAudits()])
    if (results[0].status === 'fulfilled') tenant.value = results[0].value.data.data
    if (results[1].status === 'fulfilled') organizations.value = results[1].value.data.data
    if (results[2].status === 'fulfilled') users.value = results[2].value.data.data.items
    if (results[3].status === 'fulfilled') roles.value = results[3].value.data.data
    if (results[4].status === 'fulfilled') audits.value = results[4].value.data.data
  } catch {
    ElMessage.error('基础数据加载失败')
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <section v-loading="loading">
    <el-alert v-if="tenant" :title="`当前租户：${tenant.tenantName}（${tenant.tenantCode}）`" type="success" :closable="false" show-icon />
    <el-tabs class="content-tabs">
      <el-tab-pane label="组织">
        <el-table v-if="organizations.length" :data="organizations">
          <el-table-column prop="organizationCode" label="组织编码" /><el-table-column prop="organizationName" label="组织名称" /><el-table-column prop="organizationType" label="类型" /><el-table-column prop="status" label="状态" />
        </el-table><el-empty v-else description="暂无可查看的组织数据" />
      </el-tab-pane>
      <el-tab-pane label="用户">
        <el-table v-if="users.length" :data="users">
          <el-table-column prop="username" label="用户名" /><el-table-column prop="displayName" label="姓名" /><el-table-column prop="mobileMasked" label="手机" /><el-table-column prop="emailMasked" label="邮箱" /><el-table-column prop="status" label="状态" />
        </el-table><el-empty v-else description="暂无可查看的用户数据" />
      </el-tab-pane>
      <el-tab-pane label="角色">
        <el-table v-if="roles.length" :data="roles"><el-table-column prop="roleCode" label="角色编码" /><el-table-column prop="roleName" label="角色名称" /><el-table-column prop="status" label="状态" /></el-table>
        <el-empty v-else description="暂无可查看的角色数据" />
      </el-tab-pane>
      <el-tab-pane label="审计日志">
        <el-table v-if="audits.length" :data="audits"><el-table-column prop="createdAt" label="时间" width="180" /><el-table-column prop="action" label="操作" /><el-table-column prop="result" label="结果" width="100" /><el-table-column prop="durationMs" label="耗时(ms)" width="110" /><el-table-column prop="requestId" label="请求编号" /></el-table>
        <el-empty v-else description="暂无审计记录" />
      </el-tab-pane>
    </el-tabs>
  </section>
</template>
