import { createRouter, createWebHistory } from 'vue-router'
import HomePage from '../pages/HomePage.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
  {
    path: '/',
    name: '主页',
    component: HomePage,
  },
  {
    path: '/auth',
    name: '登录/注册',
    component: () => import('../pages/RegisterOrLoginPage.vue'),
  },
  {
    path: '/profile',
    name: '个人主页',
    component: () => import('../pages/ProfilePage.vue'),
  },
  {
    path: '/about',
    name: '关于我们',
    component: () => import('../pages/AboutPage.vue'),
  },
],

})

export default router
