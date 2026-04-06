<template>
  <div class="page-center">
    <RegisterOrLogin @success="handleSuccess" />
  </div>
</template>

<script setup lang="ts">
import RegisterOrLogin from '@/components/RegisterOrLogin.vue'

function handleSuccess() {
  // 整页跳转到首页并重新加载，与弹窗登录后刷新行为一致
  window.location.href = '/'
}
</script>

<style scoped>
.page-center {
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 40px 16px;
  background: #f5f7fa;
}
</style>
