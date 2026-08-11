<script setup lang="ts">
import axios from 'axios'
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useSessionStore } from '../stores/session'

const router = useRouter()
const session = useSessionStore()
const loading = ref(false)
const form = reactive({ tenantId: '', username: '', password: '' })

async function submit() {
  if (!form.tenantId || !form.username || !form.password) {
    ElMessage.warning('请完整填写租户编号、用户名和密码')
    return
  }
  loading.value = true
  try {
    await session.signIn(form.tenantId, form.username, form.password)
    await router.replace({ name: 'dashboard' })
  } catch (error) {
    if (axios.isAxiosError(error)) {
      ElMessage.error(error.response?.data?.message ?? '无法连接认证服务，请检查服务状态后重试')
    } else {
      ElMessage.error('登录请求未能发出，请刷新页面后重试')
    }
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <main class="login-page">
    <section class="login-intro">
      <p class="eyebrow">TRANYU PLATFORM</p>
      <h1>让项目经营从线索到回款，全程清晰可控</h1>
      <p>面向重工装备与 EPC 企业的 AI 原生 LTC 业务平台。</p>
    </section>
    <el-card class="login-card" shadow="never">
      <template #header><div><h2>登录管理平台</h2><p>请输入所属租户和账号信息</p></div></template>
      <el-form label-position="top" @submit.prevent="submit">
        <el-form-item label="租户编号"><el-input v-model="form.tenantId" autocomplete="organization" /></el-form-item>
        <el-form-item label="用户名"><el-input v-model="form.username" autocomplete="username" /></el-form-item>
        <el-form-item label="密码"><el-input v-model="form.password" type="password" show-password autocomplete="current-password" /></el-form-item>
        <el-button type="primary" native-type="submit" :loading="loading" class="full-button">登录</el-button>
      </el-form>
    </el-card>
  </main>
</template>
