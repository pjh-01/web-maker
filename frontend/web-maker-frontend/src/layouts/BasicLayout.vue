<template>
  <a-layout class="basic-layout">
    <!-- 给header增加固定定位样式 -->
    <a-layout-header class="fixed-header">
      <GlobalHeader />
    </a-layout-header>

    <!-- 给content增加顶部内边距，避免被固定header遮挡 -->
    <a-layout-content class="content">
      <router-view />
    </a-layout-content>

    <a-layout-footer>
      <GlobalFooter />
    </a-layout-footer>
  </a-layout>
</template>

<script setup lang="ts">
import GlobalHeader from '@/components/GlobalHeader.vue'
import GlobalFooter from '@/components/GlobalFooter.vue'
</script>

<style scoped>
.basic-layout {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}

/* 固定header核心样式 */
.fixed-header {
  position: fixed; /* 固定定位 */
  top: 0;          /* 贴顶 */
  left: 0;
  right: 0;
  z-index: 999;    /* 提高层级，避免被其他内容覆盖 */
  background: #fff;/* 确保背景不透明，遮挡下方内容 */
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08); /* 可选：增加阴影，提升视觉层次 */
}

/* 给content增加顶部内边距，值等于header的高度（默认70px，可根据实际调整） */
.content {
  flex: 1 0 auto;
  padding: 24px;
  padding-top: calc(70px + 24px); /* header高度70px + 原有24px内边距 */
  background: #fff;
  margin-top: 70px; /* 兼容部分布局场景，确保content不被header覆盖 */
}

a-layout-footer {
  text-align: center;
  background: #f0f2f5;
}

/* 若GlobalHeader有自定义高度，需同步调整此处的70px */
:deep(.navbar) {
  height: 70px; /* 确保header高度统一 */
}
</style>