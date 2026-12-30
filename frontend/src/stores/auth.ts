import { defineStore } from 'pinia'
import { http } from '@/api/request'
import type { LoginResult, UserInfo } from '@/types'

function readUser(): UserInfo | null {
  try {
    const raw = localStorage.getItem('fixflow_user')
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('fixflow_token') || '',
    user: readUser() as UserInfo | null
  }),
  getters: {
    isLogin: (state) => !!state.token,
    roles: (state) => state.user?.roles || [],
    perms: (state) => state.user?.perms || [],
    menus: (state) => state.user?.menus || [],
    isPlatform: (state) => !!state.user?.platform || state.user?.tenantCode === 'platform',
    isCustomer: (state) => !!state.user?.customer || (state.user?.roles || []).includes('CUSTOMER'),
    isTechnician: (state) => {
      const roles = state.user?.roles || []
      return roles.includes('TECHNICIAN') && !roles.some((r) => ['ADMIN', 'BOSS', 'SUPERVISOR', 'DISPATCHER'].includes(r))
    }
  },
  actions: {
    async login(payload: { tenantCode: string; username: string; password: string }) {
      const data = await http.post<LoginResult>('/api/auth/login', payload)
      this.token = data.token
      this.user = data.user
      localStorage.setItem('fixflow_token', data.token)
      localStorage.setItem('fixflow_user', JSON.stringify(data.user))
      return data
    },
    async fetchMe() {
      const data = await http.get<UserInfo>('/api/auth/me')
      this.user = data
      localStorage.setItem('fixflow_user', JSON.stringify(data))
      return data
    },
    async logout() {
      try {
        await http.post('/api/auth/logout')
      } catch {
        // ignore
      }
      this.clear()
    },
    clear() {
      this.token = ''
      this.user = null
      localStorage.removeItem('fixflow_token')
      localStorage.removeItem('fixflow_user')
    },
    hasPerm(perm?: string | string[]) {
      if (!perm) return true
      const list = Array.isArray(perm) ? perm : [perm]
      const owned = this.user?.perms || []
      if (owned.includes('*') || this.roles.includes('SUPER_ADMIN')) return true
      return list.some((p) => owned.includes(p))
    }
  }
})
