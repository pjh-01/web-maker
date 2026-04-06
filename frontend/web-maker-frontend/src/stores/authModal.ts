import { defineStore } from 'pinia'
import { ref } from 'vue'

/**
 * 全局登录/注册弹窗状态（供请求拦截器、路由守卫等在非组件处触发）
 */
export const useAuthModalStore = defineStore('authModal', () => {
  const visible = ref(false)

  function open() {
    visible.value = true
  }

  function close() {
    visible.value = false
  }

  return { visible, open, close }
})
