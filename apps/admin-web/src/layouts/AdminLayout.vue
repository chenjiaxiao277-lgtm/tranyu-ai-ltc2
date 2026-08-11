<script setup lang="ts">
import axios from 'axios'
import { ElMessage } from 'element-plus'
import { InfoFilled } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'
import { useSessionStore } from '../stores/session'
import { usePageHeaderStore } from '../stores/pageHeader'

const router = useRouter()
const session = useSessionStore()
const pageHeader = usePageHeaderStore()

async function handleLogout() {
  try {
    await session.signOut()
    await router.replace({ name: 'login' })
  } catch (error) {
    const message = axios.isAxiosError(error) ? error.response?.data?.message : undefined
    ElMessage.error(message ?? '退出失败，请稍后重试')
  }
}
</script>

<template>
  <el-container class="app-shell">
    <el-aside class="sidebar" width="224px">
      <div class="brand">
        <span class="brand-mark">创</span>
        <div><strong>创与 LTC</strong><small>AI 原生业务平台</small></div>
      </div>
      <el-menu router :default-active="$route.path" class="nav-menu">
        <el-menu-item index="/">经营工作台</el-menu-item>
        <el-menu-item index="/foundation">平台基础管理</el-menu-item>
        <el-menu-item v-if="session.can('metadata:model:read')" index="/metadata/models">模型中心</el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="topbar">
        <div class="global-page-header">
          <div class="page-heading">
            <div>
              <el-button v-if="pageHeader.current.backLabel" class="header-back-button" link type="primary" @click="pageHeader.current.onBack?.()">{{ pageHeader.current.backLabel }}</el-button>
              <div class="global-title-row">
                <h1>{{ pageHeader.current.title }}</h1>
                <el-tag v-for="badge in pageHeader.current.badges" :key="badge.label" :type="badge.type">{{ badge.label }}</el-tag>
                <el-tooltip v-if="pageHeader.current.subtitle" :content="pageHeader.current.subtitle" placement="bottom-start" effect="light" popper-class="header-description-tooltip">
                  <button class="header-description-button" type="button" aria-label="查看页面说明">
                    <el-icon><InfoFilled /></el-icon>
                  </button>
                </el-tooltip>
              </div>
            </div>
            <div v-if="pageHeader.current.actions?.length" class="designer-header-actions">
              <el-button v-for="action in pageHeader.current.actions" :key="action.key" :type="action.type" :plain="action.plain" :loading="action.loading" @click="action.onClick">{{ action.label }}</el-button>
            </div>
          </div>
        </div>
        <div class="account">
          <span>{{ session.user?.username }}</span>
          <el-button text @click="handleLogout">退出</el-button>
        </div>
      </el-header>
      <el-main class="main-content"><router-view /></el-main>
    </el-container>
  </el-container>
</template>
