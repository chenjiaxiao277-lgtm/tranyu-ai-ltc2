import http, { type ApiResponse } from './http'

export interface SessionUser {
  userId: number
  tenantId: number
  organizationId: number
  username: string
  authorities: Array<{ authority: string }>
}

export interface Tenant {
  id: number
  tenantCode: string
  tenantName: string
  status: string
}

export interface Organization {
  id: number
  parentId?: number
  organizationCode: string
  organizationName: string
  organizationType: string
  status: string
}

export interface UserAccount {
  id: number
  username: string
  displayName: string
  mobileMasked?: string
  emailMasked?: string
  status: string
}

export interface Role {
  id: number
  roleCode: string
  roleName: string
  status: string
}

export interface AuditLog {
  id: number
  requestId: string
  action: string
  result: string
  clientIp?: string
  durationMs: number
  createdAt: string
}

export interface CsrfToken {
  headerName: string
  token: string
}

export interface PageResponse<T> {
  items: T[]
  total: number
  page: number
  pageSize: number
}

export async function login(tenantId: string, username: string, password: string) {
  sessionStorage.setItem('ltc.tenantId', tenantId)
  const body = new URLSearchParams({ username, password })
  return http.post<ApiResponse<{ username: string }>>('/auth/login', body, {
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
  })
}

export const getSession = () => http.get<ApiResponse<SessionUser>>('/foundation/me')
export const getCsrf = () => http.get<ApiResponse<CsrfToken>>('/auth/csrf')
export const logout = (csrf: CsrfToken) =>
  http.post<ApiResponse<{ loggedOut: boolean }>>('/auth/logout', undefined, {
    headers: { [csrf.headerName]: csrf.token },
  })
export const getTenant = () => http.get<ApiResponse<Tenant>>('/foundation/tenant')
export const getOrganizations = () => http.get<ApiResponse<Organization[]>>('/foundation/organizations')
export const getUsers = () => http.get<ApiResponse<PageResponse<UserAccount>>>('/foundation/users')
export const getRoles = () => http.get<ApiResponse<Role[]>>('/foundation/roles')
export const getAudits = () => http.get<ApiResponse<AuditLog[]>>('/foundation/audits')
