<template>
  <header class="navbar">
    <div class="container">
      <div class="navbar-logo">
        <span class="logo-text">AI零代码</span>
      </div>
      <nav class="navbar-nav">
        <!-- 首页菜单：匹配根路径 -->
        <router-link 
          to="/" 
          class="nav-link" 
          :class="{ active: $route.path === '/' }"
          exact
        >
          首页
        </router-link>
        <!-- 核心功能：锚点链接，无路由高亮 -->
        <a href="#features" class="nav-link">核心功能</a>
        <!-- 平台优势：锚点链接，无路由高亮 -->
        <a href="#advantages" class="nav-link">平台优势</a>
        <!-- 关于我们：匹配/about路径 -->
        <router-link 
          to="/about" 
          class="nav-link" 
          :class="{ active: $route.path === '/about' }"
        >
          关于我们
        </router-link>
        <router-link
          v-if="isAdmin"
          to="/manage"
          class="nav-link"
          :class="{ active: $route.path === '/manage' }"
        >
          应用管理
        </router-link>
        <router-link
          v-if="isAdmin"
          to="/manage/chat"
          class="nav-link"
          :class="{ active: $route.path === '/manage/chat' }"
        >
          对话管理
        </router-link>
        <button class="btn-primary">立即体验</button>
      </nav>
      <div class="user-actions">
        <a-popover
          v-if="isLoggedIn"
          trigger="click"
          placement="bottomRight"
          :open="userPopoverVisible"
          @openChange="userPopoverVisible = $event"
        >
          <template #content>
            <div class="user-panel">
              <div class="user-panel-header">
                <a-avatar :src="avatarDisplayUrl || undefined" size="large">{{ avatarText }}</a-avatar>
                <div class="user-meta">
                  <div class="user-name">{{ loginUser.userName }}</div>
                  <div class="user-role">{{ loginUser.userRole || 'AI零代码用户' }}</div>
                </div>
              </div>
              <div class="user-panel-actions">
                <a-button type="text" block @click="goProfile">个人主页</a-button>
                <a-button type="primary" block @click="handleLogout">退出登录</a-button>
              </div>
            </div>
          </template>

          <span class="user-trigger">
            <a-avatar :src="avatarDisplayUrl || undefined" size="small">{{ avatarText }}</a-avatar>
            <span class="user-name">{{ loginUser.userName || '未登录' }}</span>
          </span>
        </a-popover>

        <a-popover
          v-else
          trigger="hover"
          placement="bottomRight"
          :open="showLoginHintPopover"
          @openChange="showLoginHintPopover = $event"
        >
          <template #content>
            <div class="login-hint">
              <div class="hint-title">欢迎使用 AI 零代码</div>
              <div class="hint-desc">请先登录以体验完整功能</div>
              <a-button type="primary" block @click="openAuthModal">登录 / 注册</a-button>
            </div>
          </template>

          <span class="user-trigger">
            <a-avatar :src="avatarDisplayUrl || undefined" size="small">{{ avatarText }}</a-avatar>
            <span class="user-name">未登录</span>
          </span>
        </a-popover>

        <a-modal
          v-model:visible="authModalVisible"
          title="登录 / 注册"
          :footer="null"
          centered
          width="420"
          destroyOnClose
        >
          <RegisterOrLogin @success="handleLoginSuccess" />
        </a-modal>
      </div>
      <!-- 移动端菜单按钮 -->
      <button class="menu-toggle" @click="showMobileMenu = !showMobileMenu">
        ☰
      </button>
    </div>
    <!-- 移动端导航 -->
    <div class="mobile-nav" v-show="showMobileMenu">
      <router-link 
        to="/" 
        class="mobile-link" 
        :class="{ active: $route.path === '/' }"
        @click="showMobileMenu = false"
        exact
      >
        首页
      </router-link>
      <a href="#features" class="mobile-link" @click="showMobileMenu = false">核心功能</a>
      <a href="#advantages" class="mobile-link" @click="showMobileMenu = false">平台优势</a>
      <router-link 
        to="/about" 
        class="mobile-link" 
        :class="{ active: $route.path === '/about' }"
        @click="showMobileMenu = false"
      >
        关于我们
      </router-link>
      <router-link
        v-if="isAdmin"
        to="/manage"
        class="mobile-link"
        :class="{ active: $route.path === '/manage' }"
        @click="showMobileMenu = false"
      >
        应用管理
      </router-link>
      <router-link
        v-if="isAdmin"
        to="/manage/chat"
        class="mobile-link"
        :class="{ active: $route.path === '/manage/chat' }"
        @click="showMobileMenu = false"
      >
        对话管理
      </router-link>
      <button class="btn-primary w-full">立即体验</button>
    </div>
  </header>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { storeToRefs } from 'pinia'
import { useRoute, useRouter } from 'vue-router' // 导入路由钩子
import { useLoginUserStore } from '@/stores/loginUser'
import { useAuthModalStore } from '@/stores/authModal'
import { userLogout } from '@/api/userController'
import RegisterOrLogin from '@/components/RegisterOrLogin.vue'
import { resolveUserAvatarUrl } from '@/utils/userAvatarUrl'

// 响应式状态：移动端菜单显示/隐藏
const showMobileMenu = ref(false)
// 获取当前路由信息（兼容组合式API）
const route = useRoute()
const router = useRouter()

const loginUserStore = useLoginUserStore()
const authModalStore = useAuthModalStore()
const { visible: authModalVisible } = storeToRefs(authModalStore)

const loginUser = computed(() => loginUserStore.loginUser)

/** 头像相对路径（user_avatar/...）拼到 /api 下静态资源 */
const avatarDisplayUrl = computed(() => resolveUserAvatarUrl(loginUser.value.userAvatar))

const isLoggedIn = computed(() => !!loginUser.value.userName && loginUser.value.userName !== '未登录')
const isAdmin = computed(() => loginUser.value.userRole === 'admin')

const userPopoverVisible = ref(false)
const showLoginHintPopover = ref(false)

onMounted(() => {
  loginUserStore.fetchLoginUser().catch(() => {
    // ignore
  })
})

const avatarText = computed(() => {
  if (loginUser.value.userAvatar) return ''
  if (loginUser.value.userName) {
    return loginUser.value.userName.slice(0, 1).toUpperCase()
  }
  return 'U'
})

async function handleLogout() {
  try {
    const res = await userLogout()
    if (res.data?.code === 0) {
      loginUserStore.setLoginUser({ userName: '未登录' })
      userPopoverVisible.value = false
      router.push('/')
    }
  } catch (error) {
    console.error('退出登录失败', error)
  }
}

function goProfile() {
  userPopoverVisible.value = false
  router.push('/profile')
}

function openAuthModal() {
  showLoginHintPopover.value = false
  authModalStore.open()
}

function handleLoginSuccess() {
  authModalStore.close()
  // 登录成功后整页刷新，使各页面/接口重新按已登录态初始化
  window.location.reload()
}</script>

<style scoped>
/* 基础变量 */
:root {
  --primary: #165DFF;
  --primary-light: #E8F3FF;
  --gray-100: #F5F7FA;
  --gray-200: #E5E6EB;
  --gray-600: #86909C;
  --gray-800: #4E5969;
  --gray-900: #1D2129;
  --white: #FFFFFF;
  --shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  --radius: 8px;
}

* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
  font-family: 'Inter', 'PingFang SC', 'Microsoft YaHei', sans-serif;
}

.container {
  width: 100%;
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
}

/* 按钮样式 */
.btn-primary {
  background: var(--primary);
  color: var(--white);
  border: none;
  border-radius: var(--radius);
  padding: 8px 16px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s;
}

.btn-primary:hover {
  background: #0E4BD8;
}

.w-full {
  width: 100%;
}

/* 导航栏核心样式 */
.navbar {
  background: var(--white);
  box-shadow: var(--shadow);
  position: relative;
  top: 0;
  z-index: 100;
  height: 70px;
}

.navbar .container {
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 100%;
}

.navbar-logo {
  font-size: 20px;
  font-weight: 700;
  color: var(--primary);
}

.navbar-nav {
  display: flex;
  align-items: center;
  gap: 24px;
}

.user-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-trigger {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 10px;
  border-radius: 999px;
  cursor: pointer;
  transition: background 0.2s;
}

.user-trigger:hover {
  background: rgba(22, 93, 255, 0.12);
}

.login-hint {
  width: 260px;
  padding: 16px;
  border-radius: 16px;
}

.hint-title {
  font-weight: 600;
  font-size: 14px;
  margin-bottom: 8px;
}

.hint-desc {
  font-size: 12px;
  color: var(--gray-600);
  margin-bottom: 12px;
}

.user-name {
  font-size: 14px;
  color: var(--gray-800);
}

.user-name:hover {
  color: var(--primary);
}

.user-panel {
  width: 260px;
  padding: 16px;
}

.user-panel-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.user-meta {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.user-role {
  font-size: 12px;
  color: var(--gray-600);
}

.user-panel-actions a-button {
  width: 100%;
  margin-bottom: 8px;
}

/* 基础链接样式 + 高亮样式 */
.nav-link {
  color: var(--gray-800);
  text-decoration: none;
  font-size: 14px;
  transition: color 0.2s;
  position: relative;
}

/* 高亮样式：文字变色 + 底部下划线 */
.nav-link.active {
  color: var(--primary);
  font-weight: 600;
}

.nav-link.active::after {
  content: '';
  position: absolute;
  bottom: -4px;
  left: 0;
  width: 100%;
  height: 2px;
  background: var(--primary);
  border-radius: 1px;
}

.nav-link:hover {
  color: var(--primary);
}

.menu-toggle {
  display: none;
  background: transparent;
  border: none;
  font-size: 24px;
  cursor: pointer;
}

.mobile-nav {
  display: none;
  background: var(--white);
  padding: 20px;
  box-shadow: 0 4px 8px rgba(0, 0, 0, 0.04);
}

/* 移动端链接样式 + 高亮 */
.mobile-link {
  display: block;
  padding: 12px 0;
  color: var(--gray-800);
  text-decoration: none;
  border-bottom: 1px solid var(--gray-200);
  font-size: 14px;
  transition: color 0.2s;
}

.mobile-link.active {
  color: var(--primary);
  font-weight: 600;
}

.mobile-link:hover {
  color: var(--primary);
}

/* 响应式适配 */
@media (max-width: 768px) {
  .navbar-nav {
    display: none;
  }
  
  .user-actions {
    display: none;
  }
  
  .menu-toggle {
    display: block;
  }
  
  .mobile-nav {
    display: block;
  }
}
</style>