import axios from 'axios'

export interface ApiResponse<T> {
  success: boolean
  code: string
  message: string
  data: T
  requestId: string
  timestamp: string
}

const http = axios.create({
  baseURL: '/ltc/v1.0',
  timeout: 15_000,
  withCredentials: true,
  withXSRFToken: false,
})

function createRequestId() {
  if (typeof globalThis.crypto?.randomUUID === 'function') {
    return globalThis.crypto.randomUUID()
  }
  return `web-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 12)}`
}

http.interceptors.request.use((config) => {
  const tenantId = sessionStorage.getItem('ltc.tenantId')
  if (tenantId) {
    config.headers['X-Tenant-Id'] = tenantId
  }
  config.headers['X-Request-Id'] = createRequestId()
  return config
})

http.interceptors.response.use(
  (response) => response,
  (error) => {
    const isLoginRequest = typeof error.config?.url === 'string' && error.config.url.endsWith('/auth/login')
    if (error.response?.status === 401 && !isLoginRequest) {
      sessionStorage.removeItem('ltc.tenantId')
      if (window.location.pathname !== '/login') window.location.assign('/login')
    }
    return Promise.reject(error)
  },
)

export default http
