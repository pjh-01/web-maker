import { createRouter, createWebHistory } from 'vue-router'
import { message } from 'ant-design-vue'
import HomePage from '../pages/HomePage.vue'
import { useLoginUserStore } from '@/stores/loginUser'
import { useAuthModalStore } from '@/stores/authModal'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
  {
    path: '/',
    name: '主页',
    meta: { homeFullBleed: true },
    component: HomePage,
  },
  // 兼容旧链接：历史上曾重定向到 /user/login，避免空白页
  {
    path: '/user/login',
    redirect: '/',
  },
  {
    path: '/auth',
    name: '登录/注册',
    component: () => import('../pages/RegisterOrLoginPage.vue'),
  },
  {
    path: '/profile',
    name: '个人主页',
    meta: { requiresAuth: true, flushUnderHeader: true },
    component: () => import('../pages/ProfilePage.vue'),
  },
  {
    path: '/about',
    name: '关于我们',
    component: () => import('../pages/AboutPage.vue'),
  },
  {
    path: '/app/:id',
    name: '应用对话',
    meta: { requiresAuth: true, flushUnderHeader: true },
    component: () => import('../pages/AppChatPage.vue'),
  },
  {
    path: '/manage',
    name: '应用管理',
    meta: { requiresAuth: true },
    component: () => import('../pages/AppManagePage.vue'),
  },
  {
    path: '/manage/chat',
    name: '对话管理',
    meta: { requiresAuth: true },
    component: () => import('../pages/ChatManagePage.vue'),
  },
  {
    path: '/app/edit/:id',
    name: '应用编辑',
    meta: { requiresAuth: true, flushUnderHeader: true },
    component: () => import('../pages/AppEditPage.vue'),
  },
],

})

router.beforeEach(async (to) => {
  const requiresAuth = to.matched.some((record) => record.meta.requiresAuth)
  if (!requiresAuth) return true

  const loginUserStore = useLoginUserStore()
  await loginUserStore.fetchLoginUser().catch(() => {})

  const u = loginUserStore.loginUser
  const loggedIn = !!(u.userName && u.userName !== '未登录')
  if (loggedIn) return true

  message.warning('请先登录')
  useAuthModalStore().open()
  if (to.path === '/') return false
  return { path: '/' }
})

export default router
