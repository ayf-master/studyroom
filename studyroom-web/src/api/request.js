import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '../router'

// 后端统一返回格式是 { code, message, data }，code 为 0 表示成功
const request = axios.create({
  baseURL: '/api',
  timeout: 10000,
})

// 请求拦截器：每次请求自动带上 token（放在 Authorization 头里）
request.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// 响应拦截器：统一处理成功/失败
request.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res.code === 0) {
      // 成功时直接返回 data，方便页面拿数据
      return res.data
    }
    // 业务错误（比如参数不对）：提示并抛错
    ElMessage.error(res.message || '请求失败')
    return Promise.reject(new Error(res.message || '请求失败'))
  },
  (error) => {
    const status = error.response?.status
    if (status === 401) {
      // token 失效或没登录：清掉本地登录信息，跳登录页
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      ElMessage.error('登录已过期，请重新登录')
      if (router.currentRoute.value.name !== 'login') {
        router.push('/login')
      }
    } else {
      ElMessage.error(error.response?.data?.message || '网络错误')
    }
    return Promise.reject(error)
  },
)

export default request
