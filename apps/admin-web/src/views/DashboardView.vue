<script setup lang="ts">
import { usePageHeaderStore } from '../stores/pageHeader'

usePageHeaderStore().set({
  title: '经营工作台',
  subtitle: '正式平台底座已建立，LTC 业务模块将在后续阶段逐步接入。',
})
</script>

<template>
  <section>
    <el-row :gutter="16">
      <el-col v-for="item in ['商机与投标', '合同与项目', '成本与利润', '应收与回款']" :key="item" :xs="24" :sm="12" :lg="6">
        <el-card shadow="never" class="metric-card"><span>{{ item }}</span><strong>待接入</strong><small>阶段 4 建设</small></el-card>
      </el-col>
    </el-row>
    <el-empty description="当前阶段聚焦租户、权限、审计和工程规范底座" />
  </section>
</template>
