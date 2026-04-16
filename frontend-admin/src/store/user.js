import { defineStore } from 'pinia'
import { login, logout, getUserInfo } from '@/api/auth'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    userInfo: null
  }),
  actions: {
    async login(loginForm) {
      const res = await login(loginForm)
      this.token = res.data
      localStorage.setItem('token', res.data)
      return res
    },
    async logout() {
      try {
        await logout()
      } finally {
        this.token = ''
        this.userInfo = null
        localStorage.removeItem('token')
      }
    },
    async getUserInfo() {
      const res = await getUserInfo()
      this.userInfo = res.data
      return res.data
    }
  }
})
