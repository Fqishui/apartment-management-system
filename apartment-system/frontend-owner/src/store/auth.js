import { defineStore } from 'pinia'
import { login as loginApi } from '@/api'
import { getToken, getUser, setToken, setUser, clearAuth } from '@/utils/auth'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: getToken(),
    user: getUser()
  }),
  getters: {
    isLogin: (state) => !!state.token,
    displayName: (state) => (state.user && state.user.displayName) || '业主',
    auditStatus: (state) => (state.user && state.user.auditStatus) || ''
  },
  actions: {
    async login(form) {
      const data = await loginApi({ ...form, role: 'OWNER' })
      if (data.role !== 'OWNER') {
        throw new Error('该账号不是业主账号')
      }
      this.token = data.token
      this.user = {
        accountId: data.accountId,
        username: data.username,
        displayName: data.displayName,
        role: data.role,
        auditStatus: data.auditStatus,
        auditTip: data.auditTip
      }
      setToken(data.token)
      setUser(this.user)
      return data
    },
    updateUser(patch) {
      this.user = { ...(this.user || {}), ...patch }
      setUser(this.user)
    },
    logout() {
      this.token = ''
      this.user = null
      clearAuth()
    }
  }
})
