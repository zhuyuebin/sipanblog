import axios from 'axios'
import { message } from 'ant-design-vue'
import { useUserStore } from '@/stores/user'
import router from '@/router'

const request = axios.create({
  baseURL: '/api',
  timeout: 30000  // 增加到30秒，适应云服务器的网络延迟
})

// 请求拦截器
request.interceptors.request.use(
  (config) => {
    const userStore = useUserStore()
    console.log('发送请求:', config.url, '方法:', config.method)
    console.log('请求头:', config.headers)
    if (userStore.token) {
      config.headers.Authorization = `Bearer ${userStore.token}`
      console.log('已添加 Token:', userStore.token.substring(0, 20) + '...')
    } else {
      console.warn('未找到 Token，可能未登录')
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
      // 对于业务错误，显示消息
      message.error(res.message || '请求失败')
      
      // 401: 未授权或 token 过期
      if (res.code === 401) {
        const userStore = useUserStore()
        userStore.logout()
        router.push('/login')
      }
      
      return Promise.reject(new Error(res.message || '请求失败'))
    }
    
    return res
  },
  (error) => {
    console.error('请求错误:', error)
    console.error('请求 URL:', error.config?.url)
    console.error('请求方法:', error.config?.method)
    console.error('响应状态码:', error.response?.status)
    console.error('响应数据:', error.response?.data)
    
    // 403 错误处理：只在非登录页面显示提示
    if (error.response?.status === 403) {
      // 如果是在登录页面，不显示弹窗（由登录逻辑自行处理）
      if (window.location.pathname !== '/login') {
        message.error('权限不足 (403): 无法访问该资源')
      }
      console.error('403 错误详情 - URL:', error.config?.url, 'Method:', error.config?.method)
    } else {
      // 其他错误显示提示
      message.error(error.message || '网络错误')
    }
    
    return Promise.reject(error)
  }
)

export default request
