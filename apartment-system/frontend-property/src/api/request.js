import axios from 'axios'
import { ElMessage } from 'element-plus'
import { getToken, clearAuth } from '@/utils/auth'

const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE || 'http://127.0.0.1:8080',
  timeout: 20000
})

service.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

service.interceptors.response.use(
  (response) => {
    // 文件下载直接返回完整响应，便于读取文件名
    if (response.config.responseType === 'blob') {
      return response
    }
    const body = response.data
    if (body && typeof body.code !== 'undefined') {
      if (body.code === 200) {
        return body.data
      }
      if (body.code === 401) {
        clearAuth()
        if (window.location.hash.indexOf('/login') === -1) {
          window.location.hash = '#/login'
        }
      }
      ElMessage.error(body.message || '操作失败')
      return Promise.reject(new Error(body.message || '操作失败'))
    }
    return body
  },
  (error) => {
    const message = error.response
      ? `请求失败（${error.response.status}）`
      : '无法连接服务器，请确认后端已启动'
    ElMessage.error(message)
    return Promise.reject(error)
  }
)

export default service
