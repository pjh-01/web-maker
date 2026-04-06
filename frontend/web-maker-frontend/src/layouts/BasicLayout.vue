<template>
  <a-layout class="basic-layout">
    <!-- 给header增加固定定位样式 -->
    <a-layout-header class="fixed-header">
      <GlobalHeader />
    </a-layout-header>

    <!-- 默认 content 顶边有额外 padding；flushUnderHeader 时顶边与固定 header 紧贴（见 route meta） -->
    <a-layout-content
      :class="['content', { 'content--flush-top': isFlushChat, 'content--home': isHomeFullBleed }]"
    >
      <router-view />
    </a-layout-content>
  </a-layout>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import GlobalHeader from '@/components/GlobalHeader.vue'

const route = useRoute()
/** 对话详情页：content--flush-top 时 padding-top 为 0，仅靠 margin-top 避开固定顶栏 */
const isFlushChat = computed(() => Boolean(route.meta.flushUnderHeader))
const isHomeFullBleed = computed(() => Boolean(route.meta.homeFullBleed))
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

/* 顶栏已用 margin-top:70px 占位，此处勿再 padding-top，否则与顶栏之间出现双倍空隙 */
.content.content--flush-top {
  padding-top: 0;
}

/* 主页：与 flush 对话页同理，仅用 margin-top 避开固定顶栏，padding-top 为 0，避免顶栏与内容之间多出一段空白 */
.content.content--home {
  padding-left: 0;
  padding-right: 0;
  padding-top: 0;
  padding-bottom: 24px;
  background: #fafafa;
}

/* 若GlobalHeader有自定义高度，需同步调整此处的70px */
:deep(.navbar) {
  height: 70px; /* 确保header高度统一 */
}
</style>