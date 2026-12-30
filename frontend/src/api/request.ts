import axios, { AxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'

const service = axios.create({
  timeout: 30000
})

service.interceptors.request.use((config) => {
  const token = localStorage.getItem('fixflow_token')
  if (token) {
    if (config.headers) {
      ;(config.headers as any).Authorization = `Bearer ${token}`
    } else {
      config.headers = { Authorization: `Bearer ${token}` } as any
    }
  }
  return config
})

let redirecting = false

service.interceptors.response.use(
  (response) => {
    if (response.config.responseType === 'blob') {
      return response.data
    }
    const res = response.data
    if (res && typeof res === 'object' && 'code' in res) {
      if (res.code === 200) {
        return res.data
      }
      ElMessage.error(res.message || '操作失败')
      return Promise.reject(new Error(res.message || '操作失败'))
    }
    return res
  },
  async (error) => {
    const status = error?.response?.status
    let data = error?.response?.data
    if (data instanceof Blob) {
      try {
        data = JSON.parse(await data.text())
      } catch {
        data = null
      }
    }
    const message = data?.message || error?.message || '网络异常，请稍后重试'
    if (status === 401) {
      localStorage.removeItem('fixflow_token')
      localStorage.removeItem('fixflow_user')
      if (!redirecting && !location.pathname.startsWith('/login') && !location.pathname.startsWith('/repair')) {
        redirecting = true
        // 先关闭所有消息再跳转，避免卸载瞬间 popper 测量已销毁 DOM 引发 getBoundingClientRect 异常
        ElMessage.closeAll()
        const redirect = encodeURIComponent(location.pathname + location.search)
        location.href = `/login?redirect=${redirect}`
      }
    } else {
      ElMessage.error(message)
    }
    return Promise.reject(new Error(message))
  }
)

export const http = {
  get<T = any>(url: string, params?: any, config?: AxiosRequestConfig): Promise<T> {
    return service.get(url, { params, ...(config || {}) }) as unknown as Promise<T>
  },
  post<T = any>(url: string, data?: any, config?: AxiosRequestConfig): Promise<T> {
    return service.post(url, data, config) as unknown as Promise<T>
  },
  put<T = any>(url: string, data?: any, config?: AxiosRequestConfig): Promise<T> {
    return service.put(url, data, config) as unknown as Promise<T>
  },
  delete<T = any>(url: string, params?: any, config?: AxiosRequestConfig): Promise<T> {
    return service.delete(url, { params, ...(config || {}) }) as unknown as Promise<T>
  },
  upload<T = any>(url: string, file: File | Blob, extra?: Record<string, any>): Promise<T> {
    const form = new FormData()
    form.append('file', file)
    if (extra) {
      Object.entries(extra).forEach(([k, v]) => form.append(k, String(v)))
    }
    return service.post(url, form, {
      headers: { 'Content-Type': 'multipart/form-data' }
    }) as unknown as Promise<T>
  },
  download(url: string, params?: any): Promise<Blob> {
    return service.get(url, { params, responseType: 'blob' }) as unknown as Promise<Blob>
  }
}

export function saveBlob(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  document.body.appendChild(a)
  a.click()
  document.body.removeChild(a)
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

export default service
