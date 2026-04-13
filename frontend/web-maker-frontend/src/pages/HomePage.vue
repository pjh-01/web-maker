<script setup lang="ts">
import AppPromptInput from '@/components/AppPromptInput.vue'
import AppList from '@/components/AppList.vue'
import FeaturedAppList from '@/components/FeaturedAppList.vue'
</script>

<template>
  <div class="home">
    <header class="home-hero">
      <h1 class="home-title">AI 应用生成平台</h1>
      <p class="home-lead">用自然语言描述需求，生成可预览、可迭代的网页应用</p>
      <AppPromptInput />
    </header>

    <div class="home-lists">
      <AppList />
      <FeaturedAppList />
    </div>
  </div>
</template>

<style scoped>
.home {
  width: 100%;
  min-height: calc(100vh - 70px - 48px);
  /* 整体与 layout content 顶边留出呼吸间距 */
  padding-top: 100px;
  box-sizing: border-box;
  /* 蓝 → 靛 → 紫，横向（左→右） */
  background: linear-gradient(
    to right,
    #e0f0ff 0%,
    #dbeafe 22%,
    #d8e0fe 48%,
    #e4dcfd 74%,
    #efe8ff 100%
  );
}

/* 顶部：标题 + 主输入，居中、宽度略小于列表区 */
.home-hero {
  max-width: 880px;
  margin: 0 auto;
  padding: 16px 24px 40px;
  text-align: center;
}

.home-title {
  margin: 0 0 12px;
  font-size: clamp(1.85rem, 3.2vw, 2.45rem);
  font-weight: 800;
  letter-spacing: -0.03em;
  line-height: 1.2;
  font-family: 'Noto Sans SC', system-ui, sans-serif;
  /* 标题渐变：深灰 → 靛蓝 → 紫，克制不刺眼 */
  background: linear-gradient(115deg, #0f172a 0%, #1d4ed8 48%, #5b21b6 100%);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
  color: transparent;
}

.home-lead {
  margin: 0 0 28px;
  font-size: 0.9375rem;
  line-height: 1.55;
  color: #6b7280;
  max-width: 36rem;
  margin-left: auto;
  margin-right: auto;
}

/* 列表区：水平居中，宽度为视口约 3/4 */
.home-lists {
  width: 75vw;
  max-width: 1280px;
  margin: 0 auto;
  padding: 0 24px 56px;
  box-sizing: border-box;
}

@media (max-width: 640px) {
  .home-lists {
    width: 100%;
    padding-left: 16px;
    padding-right: 16px;
  }
}
</style>
