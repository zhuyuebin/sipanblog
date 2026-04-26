import { defineStore } from 'pinia'
import { ref } from 'vue'
import { login, register, logout, getCurrentUser } from '@/api/auth'

export const useUserStore = defineStore('user', () => {
  const accessToken = ref(localStorage.getItem('access_token') || '')
  const refreshToken = ref(localStorage.getItem('refresh_token') || '')
  const userInfo = ref(null)

  // 设置 Token
  function setTokens(access, refresh) {
    accessToken.value = access
    refreshToken.value = refresh
    localStorage.setItem('access_token', access)
    localStorage.setItem('refresh_token', refresh)
  }

  // 设置用户信息
  function setUserInfo(info) {
    userInfo.value = info
  }

  // 获取用户信息
  async function fetchUserInfo() {
    try {
      const res = await getCurrentUser()
      if (res.code === 200) {
        userInfo.value = res.data
        return res.data
      } else {
        // 如果返回非 200，可能是 token 失效
        console.warn('获取用户信息失败，响应码:', res.code)
        clearUserState()
        throw new Error(res.message || '获取用户信息失败')
      }
    } catch (error) {
      console.error('获取用户信息失败:', error)
      // 如果是 401 或网络错误，清除状态
      if (error.response?.status === 401 || error.message?.includes('网络')) {
        clearUserState()
      }
      throw error
    }
  }

  // 登录
  async function userLogin(loginForm) {
    try {
      const res = await login(loginForm)
      if (res.code === 200) {
        setTokens(res.data.accessToken, res.data.refreshToken)
        await fetchUserInfo()
        return res.data
      }
    } catch (error) {
      console.error('登录失败:', error)
      throw error
    }
  }

  // 注册
  async function userRegister(registerForm) {
    try {
      const res = await register(registerForm)
      if (res.code === 200) {
        return res.data
      }
    } catch (error) {
      console.error('注册失败:', error)
      throw error
    }
  }

  // 退出登录
  async function userLogout() {
    try {
      await logout()
    } catch (error) {
      console.error('退出登录失败:', error)
    } finally {
      clearUserState()
    }
  }

  // 清除用户状态
  function clearUserState() {
    accessToken.value = ''
    refreshToken.value = ''
    userInfo.value = null
    localStorage.removeItem('access_token')
    localStorage.removeItem('refresh_token')
  }

  // 检查是否已登录
  function isLoggedIn() {
    return !!accessToken.value
  }

  // 获取当前用户信息
  function getUserInfo() {
    return userInfo.value
  }

  // 检查是否实名认证
  function isRealnameVerified() {
    // 后端返回的是数字 (0-待审核，1-已通过，2-已拒绝)
    return userInfo.value?.realnameStatus === 1
  }

  return {
    accessToken,
    refreshToken,
    userInfo,
    setTokens,
    setUserInfo,
    fetchUserInfo,
    userLogin,
    userRegister,
    userLogout,
    clearUserState,
    isLoggedIn,
    isRealnameVerified,
    getUserInfo,
  }
})
