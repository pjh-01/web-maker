<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{
  /** streaming: 流式中；preparing: 落盘；verifying: 已解析 URL 正在校验可访问性；idle: 无 URL */
  phase: 'streaming' | 'preparing' | 'verifying' | 'idle'
}>()

const copy = computed(() => {
  switch (props.phase) {
    case 'streaming':
      return {
        title: '正在织构页面',
        desc: '模型正在流式输出，生成物就绪后将呈现实时预览',
      }
    case 'preparing':
      return {
        title: '合成预览中',
        desc: '内容已写入磁盘，正在对齐预览与缓存时间线',
      }
    case 'verifying':
      return {
        title: '正在校验资源',
        desc: '确认预览地址可访问且为有效页面，请稍候',
      }
    default:
      return {
        title: '静候成稿',
        desc: '当右侧具备可展示文件时，页面将自动嵌入下方视窗',
      }
  }
})

const aria = computed(
  () => `${copy.value.title}。${copy.value.desc}`,
)
</script>

<template>
  <div
    class="pgw"
    :data-phase="phase"
    role="status"
    :aria-label="aria"
    aria-live="polite"
  >
    <div class="pgw-ambient" aria-hidden="true" />
    <div class="pgw-grid" aria-hidden="true" />
    <div class="pgw-glow" aria-hidden="true" />

    <div class="pgw-body">
      <div class="pgw-stack" aria-hidden="true">
        <div class="pgw-layer pgw-l1" />
        <div class="pgw-layer pgw-l2" />
        <div class="pgw-layer pgw-l3" />
        <div class="pgw-burst">
          <span class="pgw-orb" />
          <span class="pgw-orb pgw-orb--b" />
        </div>
      </div>

      <div class="pgw-rail" aria-hidden="true">
        <div class="pgw-fuse" />
      </div>

      <h2 class="pgw-title">{{ copy.title }}</h2>
      <p class="pgw-desc">{{ copy.desc }}</p>
    </div>
  </div>
</template>

<style scoped>
.pgw {
  --pgw-ink: #0c1a1f;
  --pgw-mute: #4b6570;
  --pgw-ember: #0d9488;
  --pgw-ember-2: #0ea5a4;
  --pgw-paper: #f7fafb;
  --pgw-glass: rgba(255, 255, 255, 0.55);

  position: relative;
  flex: 1;
  min-height: 220px;
  width: 100%;
  overflow: hidden;
  border-radius: 0 0 16px 16px;
  background:
    radial-gradient(100% 80% at 20% 0%, rgba(13, 148, 136, 0.11), transparent 55%),
    radial-gradient(90% 70% at 100% 100%, rgba(14, 165, 164, 0.08), transparent 50%),
    linear-gradient(165deg, #f5f8fa 0%, #eef4f5 40%, #e8f0f1 100%);
  font-family: 'Plus Jakarta Sans', 'Noto Sans SC', 'PingFang SC', system-ui, sans-serif;
}

.pgw-ambient {
  position: absolute;
  inset: -40%;
  background: conic-gradient(
    from 200deg at 50% 50%,
    rgba(13, 148, 136, 0) 0deg,
    rgba(13, 148, 136, 0.06) 60deg,
    rgba(20, 184, 166, 0) 120deg,
    rgba(6, 182, 212, 0.05) 200deg,
    rgba(13, 148, 136, 0) 360deg
  );
  animation: pgw-ambient-spin 22s linear infinite;
  pointer-events: none;
}

.pgw-grid {
  position: absolute;
  inset: 0;
  opacity: 0.35;
  background-image:
    radial-gradient(circle at 1px 1px, rgba(15, 50, 60, 0.11) 1px, transparent 0);
  background-size: 20px 20px;
  mask-image: radial-gradient(ellipse 80% 70% at 50% 45%, #000 15%, transparent 70%);
  pointer-events: none;
}

.pgw-glow {
  position: absolute;
  width: 160px;
  height: 160px;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -58%);
  background: radial-gradient(
    circle,
    rgba(13, 148, 136, 0.22) 0%,
    rgba(20, 184, 166, 0.08) 40%,
    transparent 70%
  );
  filter: blur(12px);
  pointer-events: none;
}

.pgw-body {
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

/* 叠层视窗：暗示「页面 / 多文件层叠」在生成中 */
.pgw-stack {
  position: relative;
  width: 152px;
  height: 108px;
  margin-bottom: 28px;
}

.pgw-layer {
  position: absolute;
  left: 50%;
  width: 132px;
  height: 88px;
  border-radius: 10px;
  border: 1px solid rgba(12, 26, 31, 0.1);
  background: var(--pgw-glass);
  box-shadow:
    0 1px 0 rgba(255, 255, 255, 0.9) inset,
    0 10px 28px -12px rgba(8, 40, 45, 0.28);
  backdrop-filter: blur(6px);
  transform-origin: 50% 100%;
  animation: pgw-drift 3.2s ease-in-out infinite;
}

.pgw-l1 {
  top: 0;
  z-index: 3;
  margin-left: -66px;
  border-top: 2px solid rgba(13, 148, 136, 0.45);
}
.pgw-l2 {
  top: 10px;
  z-index: 2;
  width: 124px;
  height: 82px;
  margin-left: -62px;
  opacity: 0.88;
  transform: translateX(6px) rotate(-2deg);
  animation:
    pgw-drift 3.2s ease-in-out 0.2s infinite,
    pgw-sway 3.2s ease-in-out 0.2s infinite;
}
.pgw-l3 {
  top: 20px;
  z-index: 1;
  width: 116px;
  height: 76px;
  margin-left: -58px;
  opacity: 0.72;
  transform: translateX(10px) rotate(-3.5deg);
  animation:
    pgw-drift 3.2s ease-in-out 0.4s infinite,
    pgw-sway2 3.2s ease-in-out 0.4s infinite;
}

.pgw-burst {
  position: absolute;
  right: 4px;
  top: 8px;
  z-index: 4;
  width: 36px;
  height: 36px;
  pointer-events: none;
}

.pgw-orb {
  position: absolute;
  inset: 0;
  border-radius: 50%;
  background: radial-gradient(
    circle at 30% 30%,
    rgba(20, 184, 166, 0.9),
    rgba(13, 148, 136, 0.35) 50%,
    transparent 70%
  );
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.4) inset;
  animation: pgw-breathe 2.1s ease-in-out infinite;
}
.pgw-orb--b {
  inset: 6px;
  opacity: 0.45;
  animation-delay: 0.35s;
  animation-name: pgw-breathe, pgw-ripple;
}

.pgw-rail {
  width: min(100%, 220px);
  height: 3px;
  margin: 0 auto 20px;
  border-radius: 99px;
  background: linear-gradient(90deg, rgba(12, 26, 31, 0.06) 0%, rgba(12, 26, 31, 0.12) 50%, rgba(12, 26, 31, 0.06) 100%);
  overflow: hidden;
}

.pgw-fuse {
  width: 42%;
  height: 100%;
  border-radius: 99px;
  background: linear-gradient(
    90deg,
    var(--pgw-ember) 0%,
    var(--pgw-ember-2) 45%,
    rgba(6, 182, 212, 0.85) 100%
  );
  box-shadow: 0 0 12px rgba(13, 148, 136, 0.45);
  animation: pgw-sweep 1.85s ease-in-out infinite;
}

.pgw-title {
  margin: 0 0 10px;
  font-size: 1.15rem;
  font-weight: 800;
  letter-spacing: 0.02em;
  color: var(--pgw-ink);
  line-height: 1.3;
}

.pgw-desc {
  margin: 0;
  max-width: 18rem;
  font-size: 13px;
  line-height: 1.7;
  color: var(--pgw-mute);
  font-weight: 500;
}

.pgw[data-phase='preparing'] .pgw-fuse,
.pgw[data-phase='verifying'] .pgw-fuse {
  animation-duration: 1.1s;
}
.pgw[data-phase='verifying'] .pgw-ambient {
  animation-duration: 14s;
}
.pgw[data-phase='idle'] .pgw-ambient,
.pgw[data-phase='idle'] .pgw-l1,
.pgw[data-phase='idle'] .pgw-l2,
.pgw[data-phase='idle'] .pgw-l3 {
  animation-duration: 5s;
}
.pgw[data-phase='idle'] .pgw-fuse {
  animation-duration: 2.4s;
  opacity: 0.85;
}

@media (prefers-reduced-motion: reduce) {
  .pgw-ambient,
  .pgw-l1,
  .pgw-l2,
  .pgw-l3,
  .pgw-orb,
  .pgw-orb--b,
  .pgw-fuse {
    animation: none !important;
  }
  .pgw-ambient {
    opacity: 0.4;
  }
  .pgw-fuse {
    width: 100%;
    opacity: 0.5;
  }
}

@keyframes pgw-drift {
  0%,
  100% {
    transform: translateX(0) translateY(0) rotate(0);
  }
  50% {
    transform: translateX(0) translateY(-4px) rotate(0.5deg);
  }
}
@keyframes pgw-sway {
  0%,
  100% {
    transform: translateX(6px) rotate(-2deg) translateY(0);
  }
  50% {
    transform: translateX(5px) rotate(-1.2deg) translateY(-3px);
  }
}
@keyframes pgw-sway2 {
  0%,
  100% {
    transform: translateX(10px) rotate(-3.5deg) translateY(0);
  }
  50% {
    transform: translateX(8px) rotate(-2.8deg) translateY(-2px);
  }
}
@keyframes pgw-ambient-spin {
  to {
    transform: rotate(360deg);
  }
}
@keyframes pgw-breathe {
  0%,
  100% {
    transform: scale(0.95);
    opacity: 0.9;
  }
  50% {
    transform: scale(1.05);
    opacity: 1;
  }
}
@keyframes pgw-ripple {
  0%,
  100% {
    box-shadow: 0 0 0 0 rgba(13, 148, 136, 0.35);
  }
  50% {
    box-shadow: 0 0 0 10px rgba(13, 148, 136, 0);
  }
}
@keyframes pgw-sweep {
  0% {
    transform: translateX(-100%);
    opacity: 0.2;
  }
  20% {
    opacity: 1;
  }
  80% {
    opacity: 1;
  }
  100% {
    transform: translateX(240%);
    opacity: 0.2;
  }
}
</style>
