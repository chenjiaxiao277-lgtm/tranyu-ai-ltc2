import { ref } from 'vue'
import { defineStore } from 'pinia'

export interface PageHeaderBadge {
  label: string
  type?: 'primary' | 'success' | 'warning' | 'info' | 'danger'
}

export interface PageHeaderAction {
  key: string
  label: string
  type?: 'primary' | 'success' | 'warning' | 'info' | 'danger'
  plain?: boolean
  loading?: boolean
  onClick: () => void
}

export interface PageHeaderState {
  title: string
  subtitle?: string
  backLabel?: string
  onBack?: () => void
  badges?: PageHeaderBadge[]
  actions?: PageHeaderAction[]
}

export const usePageHeaderStore = defineStore('page-header', () => {
  const current = ref<PageHeaderState>({ title: '平台重构环境' })

  function set(header: PageHeaderState) {
    current.value = header
  }

  return { current, set }
})
