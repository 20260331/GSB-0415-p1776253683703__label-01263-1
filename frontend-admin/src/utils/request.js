import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'

const baseURL = import.meta.env.VITE_API_BASE_URL || '/api'

/** 下载 blob 文件，避免 [Object Object] */
export function downloadBlob(data, fileName) {
  if (!data) {
    ElMessage.error('下载数据为空')
    return
  }
  if (data instanceof Blob) {
    // 正常 blob
  } else if (typeof data === 'object' && data !== null) {
    ElMessage.error('下载数据格式异常，请检查登录状态或联系管理员')
    return
  } else {
    data = new Blob([data])
  }
  const url = window.URL.createObjectURL(data)
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  window.URL.revokeObjectURL(url)
}

const service = axios.create({
  baseURL,
  timeout: 30000,
  headers: { 'Content-Type': 'application/json' }
})

service.interceptors.request.use(
  config => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  error => Promise.reject(error)
)

service.interceptors.response.use(
  async response => {
    if (response.config.responseType === 'blob') {
      const data = response.data
      // 若后端返回 JSON 错误（如 401），blob 内实为 JSON 文本，需解析并抛出
      if (data && data.size && data.size < 1024 && data.type?.includes('json')) {
        try {
          const text = await data.text()
          const json = JSON.parse(text)
          if (json.code && json.code !== 200) {
            if (json.code === 401 || json.code === 403) {
              localStorage.removeItem('token')
              router.push('/login')
            }
            ElMessage.error({ message: json.message || '操作失败', duration: 3000, showClose: true })
            return Promise.reject(new Error(json.message || '操作失败'))
          }
        } catch {
          // 解析失败则按原样返回
        }
      }
      return data
    }
    const res = response.data
    if (res.code !== 200) {
      const isLoginReq = (response.config?.url || '').includes('auth/login')
      const skipGlobalError = response.config?.skipGlobalError
      if (!isLoginReq && !skipGlobalError) {
        ElMessage.error({ message: res.message || '操作失败', duration: 3000, showClose: true })
      }
      if ((res.code === 401 || res.code === 403) && !response.config?.url?.includes('/auth/login')) {
        localStorage.removeItem('token')
        router.push('/login')
      }
      return Promise.reject({ message: res.message || '操作失败', data: res.data })
    }
    return res
  },
  error => {
    const isLoginReq = error.config?.url?.includes('auth/login')
    const skipGlobalError = error.config?.skipGlobalError
    if (!isLoginReq) {
      if ((error.response?.status === 401 || error.response?.status === 403) && !error.config?.url?.includes('/auth/login')) {
        localStorage.removeItem('token')
        router.push('/login')
      }
      if (!skipGlobalError) {
        const message = error.response?.data?.message || error.message || '网络异常'
        ElMessage.error({ message, duration: 3000, showClose: true })
      }
    }
    return Promise.reject(error)
  }
)

export default service
