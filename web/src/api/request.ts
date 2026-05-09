import axios from 'axios'
import { ElMessage } from 'element-plus'

const request = axios.create({
  baseURL: '/api',
  timeout: 30000,
})

request.interceptors.response.use(
  (res) => {
    const { code, message, data } = res.data
    if (code === 200) {
      return data
    }
    ElMessage.error(message || '请求失败')
    return Promise.reject(new Error(message))
  },
  (err) => {
    const msg = err.response?.data?.message || err.message || '网络错误'
    ElMessage.error(msg)
    return Promise.reject(new Error(msg))
  },
)

export function get<T>(url: string, params?: Record<string, any>): Promise<T> {
  return request.get(url, { params })
}

export function post<T>(url: string, data?: any): Promise<T> {
  return request.post(url, data)
}

export function put<T>(url: string, data?: any): Promise<T> {
  return request.put(url, data)
}

export function del<T>(url: string): Promise<T> {
  return request.delete(url)
}

export default request
