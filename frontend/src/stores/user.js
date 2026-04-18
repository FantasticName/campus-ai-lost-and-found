import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getCurrentUser } from '../api/user'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref(null)

  const setUserInfo = (info) => {
    userInfo.value = info
    if (info) {
      localStorage.setItem('nickname', info.nickname)
      localStorage.setItem('role', info.role)
    }
  }

  const setToken = (newToken) => {
    token.value = newToken
    if (newToken) {
      localStorage.setItem('token', newToken)
    } else {
      localStorage.removeItem('token')
    }
  }

  const fetchUserInfo = async () => {
    if (!token.value) return
    try {
      const res = await getCurrentUser()
      setUserInfo(res)
      return res
    } catch (e) {
      logout()
    }
  }

  const logout = () => {
    token.value = ''
    userInfo.value = null
    localStorage.clear()
  }

  return {
    token,
    userInfo,
    setUserInfo,
    setToken,
    fetchUserInfo,
    logout
  }
})
