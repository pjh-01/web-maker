<template>
  <footer class="footer">
    <div class="container">
      <div class="footer-top">
        <div class="footer-logo">AI零代码</div>
        <div class="footer-links">
          <div class="link-group">
            <h4>产品</h4>
            <a href="#">功能列表</a>
            <a href="#">定价方案</a>
            <a href="#">更新日志</a>
          </div>
          <div class="link-group">
            <h4>支持</h4>
            <a href="#">帮助中心</a>
            <a href="#">联系我们</a>
            <a href="#">常见问题</a>
          </div>
          <div class="link-group">
            <h4>关于</h4>
            <router-link to="/about">公司介绍</router-link>
            <a href="#">隐私政策</a>
            <a href="#">服务条款</a>
          </div>
        </div>
      </div>
      <div class="footer-bottom">
        <p>© 2026 AI零代码生成平台 版权所有</p>
      </div>
    </div>
  </footer>
</template>

<script setup lang="ts">
// 无额外逻辑，仅展示结构
</script>

<style scoped>
/* 基础变量 */
:root {
  --primary: #165DFF;
  --gray-300: #C9CDD4;
  --gray-800: #4E5969;
  --gray-900: #1D2129;
  --white: #FFFFFF;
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

/* 底部核心样式 */
.footer {
  background: var(--gray-900);
  color: var(--gray-300);
  padding: 60px 0 20px;
}

.footer-top {
  display: flex;
  justify-content: space-between;
  margin-bottom: 40px;
}

.footer-logo {
  font-size: 24px;
  font-weight: 700;
  color: var(--white);
}

.footer-links {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 40px;
}

.link-group h4 {
  color: var(--white);
  margin-bottom: 16px;
  font-size: 16px;
}

.link-group a {
  display: block;
  color: var(--gray-300);
  text-decoration: none;
  margin-bottom: 8px;
  transition: color 0.2s;
}

.link-group a:hover {
  color: var(--primary);
}

.footer-bottom {
  text-align: center;
  padding-top: 20px;
  border-top: 1px solid var(--gray-800);
  font-size: 14px;
}

/* 响应式适配 */
@media (max-width: 768px) {
  .footer-top {
    flex-direction: column;
    gap: 40px;
  }
  
  .footer-links {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 576px) {
  .footer-links {
    grid-template-columns: 1fr;
  }
}
</style>