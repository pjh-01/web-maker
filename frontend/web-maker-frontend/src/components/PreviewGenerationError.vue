<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    /** 是否因 Vue 等模式缺少构建产物，曾尝试根 index 仍不可访问 */
    hintBuild?: boolean
  }>(),
  { hintBuild: false },
)

const copy = computed(() => ({
  title: '预览未能加载',
  desc: '该地址下没有可用的页面，或服务器返回了错误信息（如 404）。',
  action: '请在左侧调整提示或补充说明，重新发起生成。',
}))

const extra = computed(() =>
  props.hintBuild
    ? '若使用 Vue 工程模式，需包含可构建的完整工程与 package.json，构建后才会生成 /dist 目录。'
    : null,
)
</script>

<template>
  <div
    class="pge"
    role="alert"
    :aria-label="`${copy.title} ${copy.desc} ${copy.action}`"
  >
    <div class="pge-ambient" aria-hidden="true" />
    <div class="pge-grid" aria-hidden="true" />
    <div class="pge-rip" aria-hidden="true" />

    <div class="pge-body">
      <div class="pge-hero" aria-hidden="true">
        <div class="pge-frame pge-f1" />
        <div class="pge-frame pge-f2" />
        <div class="pge-x" />
      </div>

      <h2 class="pge-title">{{ copy.title }}</h2>
      <p class="pge-desc">{{ copy.desc }} {{ copy.action }}</p>
      <p v-if="extra" class="pge-hint">{{ extra }}</p>
    </div>
  </div>
</template>

<style scoped>
.pge {
  --pge-ink: #0f1724;
  --pge-mute: #4c5d6a;
  --pge-warn: #c2410c;
  --pge-warn-soft: #ea580c;
  --pge-rose: #be123c;

  position: relative;
  flex: 1;
  min-height: 220px;
  width: 100%;
  overflow: hidden;
  border-radius: 0 0 16px 16px;
  background:
    radial-gradient(100% 70% at 8% 8%, rgba(194, 65, 12, 0.1), transparent 50%),
    radial-gradient(90% 60% at 100% 100%, rgba(190, 18, 60, 0.06), transparent 50%),
    linear-gradient(168deg, #f4f1ef 0%, #f0f3f4 50%, #ece8e8 100%);
  font-family: 'Plus Jakarta Sans', 'Noto Sans SC', 'PingFang SC', system-ui, sans-serif;
}

.pge-ambient {
  position: absolute;
  inset: -30%;
  background: conic-gradient(
    from 120deg at 50% 45%,
    rgba(194, 65, 12, 0) 0deg,
    rgba(194, 65, 12, 0.07) 90deg,
    rgba(190, 18, 60, 0) 200deg,
    rgba(120, 120, 130, 0.04) 300deg,
    rgba(194, 65, 12, 0) 360deg
  );
  animation: pge-rot 32s linear infinite;
  pointer-events: none;
  opacity: 0.9;
}

.pge-grid {
  position: absolute;
  inset: 0;
  opacity: 0.28;
  background-image: radial-gradient(circle at 1px 1px, rgba(15, 23, 36, 0.12) 1px, transparent 0);
  background-size: 20px 20px;
  mask-image: radial-gradient(ellipse 85% 75% at 50% 50%, #000 8%, transparent 75%);
  pointer-events: none;
}

.pge-rip {
  position: absolute;
  top: 38%;
  left: 8%;
  right: 8%;
  height: 1px;
  background: linear-gradient(90deg, transparent, rgba(194, 65, 12, 0.35) 20%, rgba(194, 65, 12, 0.5) 50%, rgba(194, 65, 12, 0.35) 80%, transparent);
  box-shadow: 0 0 20px rgba(194, 65, 12, 0.12);
  pointer-events: none;
  opacity: 0.6;
}

.pge-body {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px 28px 36px;
  min-height: 100%;
  text-align: center;
}

.pge-hero {
  position: relative;
  width: 152px;
  height: 100px;
  margin-bottom: 24px;
}

.pge-frame {
  position: absolute;
  left: 50%;
  width: 128px;
  height: 84px;
  margin-left: -64px;
  border-radius: 10px;
  border: 1px solid rgba(15, 23, 36, 0.12);
  background: rgba(255, 255, 255, 0.45);
  box-shadow: 0 6px 20px -8px rgba(15, 23, 36, 0.25);
  transform-origin: 50% 100%;
}
.pge-f1 {
  top: 0;
  z-index: 2;
  border-color: rgba(194, 65, 12, 0.45);
  transform: rotate(-3deg) translateY(0);
}
.pge-f2 {
  top: 12px;
  z-index: 1;
  width: 118px;
  height: 78px;
  margin-left: -54px;
  opacity: 0.65;
  transform: translateX(10px) rotate(4deg);
  filter: grayscale(0.2);
}

.pge-x {
  position: absolute;
  top: 50%;
  left: 50%;
  z-index: 3;
  width: 40px;
  height: 40px;
  margin: -20px 0 0 -20px;
  border-radius: 50%;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.95), rgba(255, 240, 235, 0.98));
  box-shadow: 0 2px 12px -2px rgba(194, 65, 12, 0.25);
  border: 1px solid rgba(194, 65, 12, 0.2);
}
.pge-x::before,
.pge-x::after {
  content: '';
  position: absolute;
  top: 50%;
  left: 50%;
  width: 18px;
  height: 2.5px;
  border-radius: 1px;
  background: linear-gradient(90deg, var(--pge-rose), var(--pge-warn-soft));
  transform: translate(-50%, -50%) rotate(45deg);
}
.pge-x::after {
  transform: translate(-50%, -50%) rotate(-45deg);
}

.pge-title {
  margin: 0 0 10px;
  font-size: 1.12rem;
  font-weight: 800;
  letter-spacing: 0.03em;
  color: var(--pge-ink);
}

.pge-desc {
  margin: 0 0 12px;
  max-width: 20rem;
  font-size: 13px;
  line-height: 1.7;
  color: var(--pge-mute);
  font-weight: 500;
}

.pge-hint {
  margin: 0;
  max-width: 20rem;
  font-size: 12px;
  line-height: 1.6;
  color: #78716c;
  padding: 10px 14px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.55);
  border: 1px solid rgba(194, 65, 12, 0.12);
}

@media (prefers-reduced-motion: reduce) {
  .pge-ambient {
    animation: none;
    opacity: 0.5;
  }
}

@keyframes pge-rot {
  to {
    transform: rotate(360deg);
  }
}
</style>
