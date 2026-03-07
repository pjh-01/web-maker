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
        <button class="btn-primary">立即体验</button>
      </nav>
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
      <button class="btn-primary w-full">立即体验</button>
    </div>
  </header>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRoute } from 'vue-router' // 导入路由钩子

// 响应式状态：移动端菜单显示/隐藏
const showMobileMenu = ref(false)
// 获取当前路由信息（兼容组合式API）
const route = useRoute()
</script>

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
  
  .menu-toggle {
    display: block;
  }
  
  .mobile-nav {
    display: block;
  }
}
</style>