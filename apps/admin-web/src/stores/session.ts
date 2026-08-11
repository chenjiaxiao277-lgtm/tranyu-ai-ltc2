import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { getCsrf, getSession, login, logout, type SessionUser } from '../api/foundation'

export const useSessionStore = defineStore('session', () => {
  const user = ref<SessionUser | null>(null)
  const authenticated = computed(() => user.value !== null)
  const permissions = computed(() => new Set(user.value?.authorities.map((item) => item.authority) ?? []))

  async function signIn(tenantId: string, username: string, password: string) {
    await login(tenantId, username, password)
    await refresh()
    await getCsrf()
  }

  async function refresh() {
    const response = await getSession()
    user.value = response.data.data
  }

  async function signOut() {
    const csrfResponse = await getCsrf()
    await logout(csrfResponse.data.data)
    user.value = null
    sessionStorage.removeItem('ltc.tenantId')
  }

  function can(permission: string) {
    return permissions.value.has(permission)
  }

  return { user, authenticated, permissions, signIn, refresh, signOut, can }
})
