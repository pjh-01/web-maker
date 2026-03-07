<template>
  <div class="page-center">
    <RegisterOrLogin @success="handleSuccess" />
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import RegisterOrLogin from '@/components/RegisterOrLogin.vue'

const router = useRouter()

function handleSuccess() {
  router.push('/')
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
