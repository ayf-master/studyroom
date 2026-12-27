import { defineStore } from 'pinia'
import { login as loginApi } from '../api/auth'

// 登录状态：存 token 和用户信息，页面顶部要显示用户名
export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    user: JSON.parse(localStorage.getItem('user') || 'null'),
  }),
  getters: {
    // 显示用的昵称：优先真实姓名，其次用户名
    displayName: (state) => state.user?.realName || state.user?.username || '用户',
  },
  actions: {
    async login(username, password) {
      const data = await loginApi(username, password)
      this.token = data.token
      this.user = data
      localStorage.setItem('token', data.token)
      localStorage.setItem('user', JSON.stringify(data))
      return data
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('token')
      localStorage.removeItem('user')
    },
  },
})
