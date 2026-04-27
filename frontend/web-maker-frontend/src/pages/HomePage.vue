<script setup lang="ts">
import AppPromptInput from '@/components/AppPromptInput.vue'
import AppList from '@/components/AppList.vue'
import FeaturedAppList from '@/components/FeaturedAppList.vue'
</script>

<template>
  <div class="home">
    <!-- 纯装饰：揉皱后抚平在纸面留下折痕/凹凸（不影响交互与无障碍） -->
    <div class="home-crumple" aria-hidden="true" />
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
/* 仅首页：强磨砂 + 明显柔光斑 + 可感细颗粒（内容区 z-index:1 不受噪点影响） */
.home {
  position: relative;
  isolation: isolate;
  width: 100%;
  min-height: calc(100vh - 70px - 48px);
  padding-top: 100px;
  box-sizing: border-box;
  overflow: hidden;
  /* 更透的毛玻璃底，让 backdrop 的模糊清晰可见 */
  background: linear-gradient(
    168deg,
    rgba(255, 255, 255, 0.34) 0%,
    rgba(230, 240, 255, 0.22) 42%,
    rgba(244, 235, 255, 0.28) 100%
  );
  backdrop-filter: blur(56px) saturate(1.35);
  -webkit-backdrop-filter: blur(56px) saturate(1.35);
}

.home::before {
  content: '';
  position: absolute;
  z-index: 0;
  pointer-events: none;
  top: -32%;
  left: -20%;
  right: -20%;
  bottom: -18%;
  /* 提高光斑不透明度 + 多一层暖青光，经强 blur 后仍显「柔和色光」 */
  background:
    radial-gradient(ellipse 50% 46% at 8% 12%, rgba(90, 140, 255, 0.78) 0%, rgba(120, 170, 255, 0.25) 42%, transparent 68%),
    radial-gradient(ellipse 46% 44% at 92% 8%, rgba(190, 130, 255, 0.65) 0%, rgba(200, 160, 255, 0.2) 40%, transparent 65%),
    radial-gradient(ellipse 55% 48% at 50% 92%, rgba(120, 210, 255, 0.55) 0%, rgba(180, 230, 255, 0.18) 45%, transparent 70%),
    radial-gradient(ellipse 38% 36% at 72% 38%, rgba(255, 200, 160, 0.28) 0%, transparent 58%),
    linear-gradient(128deg, rgba(200, 220, 255, 0.75) 0%, rgba(230, 210, 255, 0.55) 50%, rgba(210, 235, 255, 0.6) 100%);
  /* 强模糊塑「光晕」，色心仍因上面高 alpha 而可见 */
  filter: blur(72px) saturate(1.28);
  opacity: 1;
  transform: translateZ(0);
}

.home::after {
  content: '';
  position: absolute;
  inset: 0;
  z-index: 0;
  pointer-events: none;
  /* 灰度分形噪 + 细网格：叠加后颗粒更明显 */
  opacity: 0.78;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 256 256'%3E%3Cfilter id='g'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.72' numOctaves='5' stitchTiles='stitch' result='n'/%3E%3CfeColorMatrix in='n' type='saturate' values='0'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23g)'/%3E%3C/svg%3E"),
    repeating-linear-gradient(105deg, rgba(80, 90, 120, 0.045) 0px, rgba(80, 90, 120, 0.045) 1px, transparent 1px, transparent 3px);
  background-size: 128px 128px, auto;
  mix-blend-mode: overlay;
  transform: translateZ(0);
}

/* 仅主内容压在最上；揉皱层保持 z-index:0 介于光斑与细颗粒之间 */
.home-hero,
.home-lists {
  position: relative;
  z-index: 1;
}

/* 揉皱后展开：多向折痕、暗线、局部凹光 + 细二次褶纹 */
.home-crumple {
  position: absolute;
  inset: 0;
  z-index: 0;
  pointer-events: none;
  overflow: hidden;
  /* 主折线：多角度窄条模拟揉纸产生的阴影 + 数条高光线 */
  background: linear-gradient(
      19deg,
      transparent 40%,
      rgba(45, 38, 32, 0.1) 49.1%,
      rgba(32, 28, 24, 0.14) 50%,
      rgba(45, 38, 32, 0.08) 50.7%,
      transparent 60%
    ),
    linear-gradient(
      168deg,
      transparent 30%,
      rgba(38, 32, 28, 0.09) 47.5%,
      rgba(25, 22, 18, 0.13) 50%,
      rgba(38, 32, 28, 0.08) 52%,
      transparent 66%
    ),
    linear-gradient(
      -11deg,
      transparent 50%,
      rgba(32, 28, 25, 0.08) 48.5%,
      rgba(20, 18, 16, 0.12) 50%,
      transparent 56%
    ),
    linear-gradient(107deg, transparent 12%, rgba(55, 48, 40, 0.07) 47%, rgba(40, 35, 30, 0.11) 50%, transparent 58%),
    linear-gradient(
      -38deg,
      transparent 35%,
      rgba(40, 35, 30, 0.07) 48%,
      rgba(28, 24, 20, 0.11) 50%,
      transparent 57%
    ),
    linear-gradient(74deg, transparent 0%, rgba(30, 26, 22, 0.06) 45%, rgba(30, 26, 22, 0.09) 50%, transparent 60%),
    /* 额外折痕：多角度细线，增强揉纸层次 */
    linear-gradient(142deg, transparent 38%, rgba(36, 30, 26, 0.055) 49%, rgba(22, 19, 16, 0.1) 50.2%, rgba(36, 30, 26, 0.05) 51%, transparent 62%),
    linear-gradient(-55deg, transparent 28%, rgba(34, 29, 24, 0.05) 47.5%, rgba(24, 21, 18, 0.095) 50%, transparent 54%),
    linear-gradient(88deg, transparent 18%, rgba(42, 36, 30, 0.05) 48%, rgba(30, 26, 22, 0.08) 50%, transparent 56%),
    linear-gradient(33deg, transparent 62%, rgba(32, 27, 23, 0.06) 49.2%, rgba(20, 17, 14, 0.09) 50%, transparent 58%),
    linear-gradient(-102deg, transparent 40%, rgba(38, 32, 27, 0.05) 49%, rgba(26, 22, 18, 0.085) 50.3%, transparent 59%),
    linear-gradient(201deg, transparent 22%, rgba(35, 30, 26, 0.045) 48.5%, rgba(28, 24, 20, 0.075) 50%, transparent 62%),
    linear-gradient(212deg, rgba(255, 250, 245, 0.55) 0%, transparent 20%),
    linear-gradient(316deg, rgba(255, 255, 255, 0.32) 0%, transparent 18%),
    radial-gradient(ellipse 32% 22% at 18% 28%, rgba(0, 0, 0, 0.07) 0%, transparent 58%),
    radial-gradient(ellipse 28% 20% at 78% 22%, rgba(0, 0, 0, 0.06) 0%, transparent 55%),
    radial-gradient(ellipse 35% 25% at 55% 75%, rgba(0, 0, 0, 0.055) 0%, transparent 52%);
  background-size: 100% 100%;
  background-blend-mode: multiply, multiply, multiply, multiply, multiply, multiply, multiply, multiply, multiply, multiply, multiply, multiply, soft-light, soft-light, multiply, multiply, multiply;
  mix-blend-mode: multiply;
  opacity: 0.9;
  box-shadow:
    inset 0 0 70px 18px rgba(0, 0, 0, 0.05),
    inset 10% 6% 48px 28px rgba(0, 0, 0, 0.07),
    inset -7% 18% 40px 24px rgba(0, 0, 0, 0.05),
    inset 18% 58% 55px 32px rgba(0, 0, 0, 0.04),
    inset -10% 72% 42px 28px rgba(0, 0, 0, 0.05),
    inset 0 3px 1px rgba(255, 255, 255, 0.45);
  filter: contrast(1.04);
  transform: translateZ(0);
  animation: home-paper-settle 1.25s ease-out both;
}
.home-crumple::before {
  content: '';
  position: absolute;
  inset: -5%;
  background: linear-gradient(43deg, transparent 50%, rgba(40, 34, 28, 0.05) 50.3%, transparent 50.8%),
    linear-gradient(-67deg, transparent 52%, rgba(35, 30, 26, 0.045) 51.2%, transparent 51.6%),
    linear-gradient(128deg, transparent 30%, rgba(30, 26, 22, 0.04) 50%, transparent 60%),
    linear-gradient(156deg, transparent 44%, rgba(34, 29, 24, 0.035) 49.8%, transparent 50.4%),
    linear-gradient(-12deg, transparent 68%, rgba(32, 27, 23, 0.032) 49.6%, transparent 50.2%),
    linear-gradient(91deg, transparent 22%, rgba(36, 31, 26, 0.03) 50.1%, transparent 50.7%);
  mix-blend-mode: multiply;
  opacity: 0.75;
  pointer-events: none;
}

@media (prefers-reduced-motion: reduce) {
  .home-crumple {
    animation: none;
  }
}

@keyframes home-paper-settle {
  from {
    opacity: 0.62;
    filter: contrast(0.88) blur(0.3px);
  }
  to {
    opacity: 0.9;
    filter: contrast(1.04) blur(0);
  }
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
