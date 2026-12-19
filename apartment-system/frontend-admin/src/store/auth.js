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
    displayName: (state) => (state.user && state.user.displayName) || '管理员'
  },
  actions: {
    async login(form) {
      const data = await loginApi({ ...form, role: 'ADMIN' })
      if (data.role !== 'ADMIN') {
        throw new Error('该账号不是管理员账号')
      }
      this.token = data.token
      this.user = {
        accountId: data.accountId,
        username: data.username,
        displayName: data.displayName,
        role: data.role
      }
      setToken(data.token)
      setUser(this.user)
      return data
    },
    logout() {
      this.token = ''
      this.user = null
      clearAuth()
    }
  }
})
