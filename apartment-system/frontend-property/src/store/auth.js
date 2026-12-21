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
    displayName: (state) => (state.user && state.user.displayName) || '物业人员'
  },
  actions: {
    async login(form) {
      // 物业服务端固定使用运营人员身份登录，后端会校验角色与登录入口是否匹配
      const data = await loginApi({ ...form, role: 'OPERATOR' })
      if (data.role !== 'OPERATOR') {
        throw new Error('该账号不是公寓运营人员账号')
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
