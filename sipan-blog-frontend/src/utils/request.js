import axios from 'axios'
import { message } from 'ant-design-vue'
import { useUserStore } from '@/stores/user'

const request = axios.create({
  baseURL: '/api',
  timeout: 10000,
})

// 请求拦截器
request.interceptors.request.use(
  (config) => {
    const userStore = useUserStore()
    const token = userStore.accessToken
    
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    
    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

// 响应拦截器
request.interceptors.response.use(
  (response) => {
    const res = response.data
    
    // 如果返回的状态码不是 200，说明接口有错误
    if (res.code !== 200) {
      // 401: 未授权或 token 过期
      if (res.code === 401) {
        const userStore = useUserStore()
        userStore.logout()
        window.location.href = '/login'
        return Promise.reject(new Error(res.message || '请求失败'))
      }
      
      // 403: 权限不足，不显示全局错误提示（由调用方自行处理）
      if (res.code === 403) {
        console.warn('权限不足:', res.message)
        return Promise.reject(new Error(res.message || '权限不足'))
      }
      
      message.error(res.message || '请求失败')
      return Promise.reject(new Error(res.message || '请求失败'))
    }
    
    return res
  },
  (error) => {
    console.error('请求错误:', error)
    // HTTP 状态码 403 时不显示全局错误提示（由调用方自行处理）
    if (error.response?.status !== 403) {
      message.error(error.message || '网络错误')
    }
    return Promise.reject(error)
  }
)

export default request
