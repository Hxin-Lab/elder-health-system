import { defineStore } from 'pinia'
import { getUser, setUser, removeUser, getToken, setToken, removeToken } from '@/utils/auth'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    user: getUser(),
    token: getToken()
  }),
  getters: {
    isLoggedIn: (state) => !!state.token,
    userRole: (state) => state.user?.roles?.[0] || null,
    userName: (state) => state.user?.realName || ''
  },
  actions: {
    login(response) {
      const { token, ...userData } = response
      setToken(token)
      setUser(userData)
      this.token = token
      this.user = userData
    },
    logout() {
      removeToken()
      removeUser()
      this.token = null
      this.user = null
    }
  }
})
