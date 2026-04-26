import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const refreshToken = ref(localStorage.getItem('refreshToken') || '')
  const userInfo = ref(null)

  const isLoggedIn = computed(() => !!token.value)
  const username = computed(() => userInfo.value?.username || '')
  const roles = computed(() => userInfo.value?.roles || [])
  const userType = computed(() => userInfo.value?.userType || null)

  // 【联合校验】检查用户是否有权限访问后台管理系统
  const canAccessAdminPanel = computed(() => {
    // 需要同时满足：userType=3(管理员类型) 且 角色包含 ADMIN
    const isAdminType = userType.value === 3
    const hasAdminRole = roles.value && roles.value.includes('ADMIN')
    return isAdminType && hasAdminRole
  })

  function setTokens(newToken, newRefreshToken) {
    token.value = newToken
    refreshToken.value = newRefreshToken
    localStorage.setItem('token', newToken)
    localStorage.setItem('refreshToken', newRefreshToken)
  }

  function setUserInfo(info) {
    userInfo.value = info
  }

  function logout() {
    token.value = ''
    refreshToken.value = ''
    userInfo.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('refreshToken')
  }

  return {
    token,
    refreshToken,
    userInfo,
    isLoggedIn,
    username,
    roles,
    userType,
    canAccessAdminPanel,
    setTokens,
    setUserInfo,
    logout
  }
})
