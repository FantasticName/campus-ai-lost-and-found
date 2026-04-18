import axios from 'axios'
import { ElMessage } from 'element-plus'

const instance = axios.create({
  baseURL: '/api',
  timeout: 10000
})

// 请求拦截器
instance.interceptors.request.use(
  config => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers['Authorization'] = token
    }
    return config
  },
  error => {
    return Promise.reject(error)
  }
)

// 响应拦截器
instance.interceptors.response.use(
  response => {
    const res = response.data
    // 0 是成功状态码
    if (res.code === 0) {
      return res.data
    } else {
      ElMessage.error(res.message || '系统繁忙，请稍后重试')
      return Promise.reject(new Error(res.message || 'Error'))
    }
  },
  error => {
    console.error('API Error:', error)
    const message = error.response?.data?.message || '网络错误，请稍后重试'
    ElMessage.error(message)
    if (error.response?.status === 401) {
      localStorage.removeItem('token')
      window.location.href = '/login'
    }
    return Promise.reject(error)
  }
)

export default instance
