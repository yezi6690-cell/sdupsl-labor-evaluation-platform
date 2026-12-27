import axios, { type AxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import { showToast } from 'vant'
import type { ApiResponse } from '@/types/api'

export const TOKEN_STORAGE_KEY = 'sdupsl_labor_token'

function notifyError(msg: string) {
  if (typeof window !== 'undefined' && window.innerWidth < 768) {
    showToast({ message: msg, duration: 2600 })
  } else {
    ElMessage.error(msg)
  }
}

export function notifySuccess(msg: string) {
  if (typeof window !== 'undefined' && window.innerWidth < 768) {
    showToast({ message: msg, duration: 1800 })
  } else if (typeof window !== 'undefined') {
    window.dispatchEvent(
      new CustomEvent('sdupsl-lucian-toast', {
        detail: { message: msg, tone: 'success' }
      })
    )
  } else {
    ElMessage.success(msg)
  }
}

const rawClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '',
  timeout: 30000
})

rawClient.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_STORAGE_KEY)
  if (token && config.headers) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

rawClient.interceptors.response.use(
  (response) => {
    if (response.config.responseType === 'blob') {
      return response
    }
    const payload = response.data as ApiResponse<unknown>
    if (payload && typeof payload.code === 'number' && payload.code !== 200) {
      if (payload.code === 401) {
        localStorage.removeItem(TOKEN_STORAGE_KEY)
        if (window.location.pathname !== '/login') {
          window.location.href = '/login'
        }
      }
      notifyError(payload.message || '请求处理失败')
      return Promise.reject(new Error(payload.message || 'Error'))
    }
    return response
  },
  (error) => {
    const status = error?.response?.status
    const serverMsg = error?.response?.data?.message
    if (status === 401) {
      localStorage.removeItem(TOKEN_STORAGE_KEY)
      if (window.location.pathname !== '/login') {
        window.location.href = '/login'
      }
      notifyError(serverMsg || '登录会话已失效，请重新登录')
    } else if (status === 403) {
      notifyError(serverMsg || '无权访问目标资源（403）')
    } else {
      notifyError(serverMsg || error?.message || '网络请求异常，请检查后端服务连接')
    }
    return Promise.reject(error)
  }
)

export async function requestData<T>(config: AxiosRequestConfig): Promise<T> {
  const res = await rawClient.request<ApiResponse<T>>(config)
  return res.data.data
}

export async function downloadBlob(url: string, fallbackFilename: string): Promise<void> {
  const res = await rawClient.get(url, { responseType: 'blob' })
  const disposition = (res.headers['content-disposition'] as string) || ''
  let filename = fallbackFilename
  const match = disposition.match(/filename\*=UTF-8''([^;]+)/i)
  if (match && match[1]) {
    filename = decodeURIComponent(match[1])
  }
  const blobUrl = URL.createObjectURL(res.data)
  const link = document.createElement('a')
  link.href = blobUrl
  link.download = filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(blobUrl)
}
