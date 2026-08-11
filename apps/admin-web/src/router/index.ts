import { createRouter, createWebHistory } from 'vue-router'
import { useSessionStore } from '../stores/session'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', name: 'login', component: () => import('../views/LoginView.vue'), meta: { public: true } },
    {
      path: '/',
      component: () => import('../layouts/AdminLayout.vue'),
      children: [
        { path: '', name: 'dashboard', component: () => import('../views/DashboardView.vue') },
        { path: 'foundation', name: 'foundation', component: () => import('../views/FoundationView.vue') },
        { path: 'metadata/models', name: 'metadata-models', component: () => import('../views/MetadataModelsView.vue') },
        { path: 'metadata/models/:modelId/design', name: 'metadata-designer', component: () => import('../views/MetadataDesignerView.vue') },
      ],
    },
  ],
})

router.beforeEach(async (to) => {
  if (to.meta.public) return true
  const store = useSessionStore()
  if (!sessionStorage.getItem('ltc.tenantId')) return { name: 'login' }
  if (!store.authenticated) {
    try {
      await store.refresh()
    } catch {
      return { name: 'login' }
    }
  }
  return true
})

export default router
