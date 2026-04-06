import axios from 'axios'
import { message } from 'ant-design-vue'
import { useAuthModalStore } from '@/stores/authModal'
import { API_BASE_URL } from '@/config/apiBase'

// 创建 Axios 实例
const myAxios = axios.create({
  baseURL: API_BASE_URL,
  timeout: 60000,
  withCredentials: true,// 允许携带 cookie,很重要，否则后端无法识别用户登录状态
})

// 全局请求拦截器
myAxios.interceptors.request.use(
  function (config) {
    // Do something before request is sent
    return config
  },
  function (error) {
    // Do something with request error
    return Promise.reject(error)
  },
)

// 全局响应拦截器
myAxios.interceptors.response.use(
  function (response) {
    const { data } = response
    // 未登录：弹出全局登录窗口，不跳转到独立登录页（避免空白路由）
    if (data.code === 40100) {
      if (!response.request.responseURL.includes('user/get/login')) {
        message.warning('请先登录')
        useAuthModalStore().open()
      }
    }
    return response
  },
  function (error) {
    // HTTP 401 同样弹出登录窗口
    const status = error.response?.status
    if (status === 401) {
      const url = String(error.config?.url || '')
      if (!url.includes('user/get/login')) {
        message.warning('请先登录')
        useAuthModalStore().open()
      }
    }
    return Promise.reject(error)
  },
)

export default myAxios
