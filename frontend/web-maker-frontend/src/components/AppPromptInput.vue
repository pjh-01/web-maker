<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { message as antdMessage } from 'ant-design-vue'
import { addApp } from '@/api/appController'

const prompt = ref('')
const loading = ref(false)
const router = useRouter()
const inputFocused = ref(false)

/** 首页输入框空态循环展示的打字机文案（短句，与快速开始区分） */
const TYPEWRITER_PHRASES: string[] = [
  '描述你想做的网站，从原型到可预览页面一步到位',
  '试试说：一个深色极简的个人技术博客，带文章列表和代码高亮',
  '落地页、作品集、小工具…用一句话说明场景与风格即可',
  '支持多轮对话——生成后还能继续说「把标题再大一点」',
  '不知道写什么？点下方「快速开始」会填入整套示例',
  '有想法，就落在这里，回车或点生成进入对话',
  '可说明配色、版式、需要的区块，越具体越贴近预期',
]

const typewriterText = ref('')
const TYPE_MS = 48
const HOLD_MS = 1000
const DELETE_MS = 36
const BETWEEN_MS = 450

type TwMode = 'type' | 'delete'

let twTimer: ReturnType<typeof setTimeout> | null = null
let twPhrase = 0
let twIndex = 0
let twMode: TwMode = 'type'

const showTypewriter = computed(
  () => !loading.value && !inputFocused.value && (prompt.value?.trim() ?? '') === '',
)

function clearTypewriterTimer() {
  if (twTimer != null) {
    clearTimeout(twTimer)
    twTimer = null
  }
}

function typewriterStep() {
  clearTypewriterTimer()
  if (!showTypewriter.value) {
    typewriterText.value = ''
    return
  }

  const full = TYPEWRITER_PHRASES[twPhrase] ?? ''

  if (twMode === 'type') {
    if (twIndex < full.length) {
      twIndex += 1
      typewriterText.value = full.slice(0, twIndex)
      twTimer = setTimeout(typewriterStep, TYPE_MS)
    } else {
      twMode = 'hold'
      twTimer = setTimeout(() => {
        twMode = 'delete'
        typewriterStep()
      }, HOLD_MS)
    }
    return
  }

  if (twMode === 'delete') {
    if (twIndex > 0) {
      twIndex -= 1
      typewriterText.value = full.slice(0, twIndex)
      twTimer = setTimeout(typewriterStep, DELETE_MS)
    } else {
      twPhrase = (twPhrase + 1) % TYPEWRITER_PHRASES.length
      twTimer = setTimeout(() => {
        twMode = 'type'
        typewriterStep()
      }, BETWEEN_MS)
    }
    return
  }
}

function startTypewriter() {
  clearTypewriterTimer()
  if (!showTypewriter.value) return
  twPhrase = 0
  twIndex = 0
  twMode = 'type'
  typewriterText.value = ''
  typewriterStep()
}

function stopTypewriter() {
  clearTypewriterTimer()
  typewriterText.value = ''
  twIndex = 0
  twMode = 'type'
}

watch(showTypewriter, (on) => {
  if (on) startTypewriter()
  else stopTypewriter()
})

onMounted(() => {
  if (showTypewriter.value) startTypewriter()
})

onUnmounted(() => {
  stopTypewriter()
})

const QUICK_SAMPLES: { label: string; text: string }[] = [
  {
    label: '个人博客',
    text:
      '个人技术博客：导航含首页、文章、关于；首页文章卡片列表；文章页 Markdown 与代码高亮；深浅色主题；页脚版权与社交链接；极简风、响应式。',
  },
  {
    label: '企业官网',
    text:
      '企业官网首页：顶栏 Logo 与导航；首屏主标题与行动按钮；产品优势三列、客户 Logo、数据指标；联系表单与页脚；深蓝白配色、专业可信。',
  },
  {
    label: '作品集',
    text:
      '设计师作品集单页：首屏姓名与职位；作品网格画廊与详情弹层；关于与技能标签；联系方式；浅色留白、轻过渡动画。',
  },
  {
    label: '产品落地页',
    text:
      'SaaS 落地页：首屏价值主张与试用按钮；功能三列、客户证言、价格三档、FAQ；主色点缀、强调转化与信任。',
  },
]

async function handleCreate() {
  const text = prompt.value?.trim()
  if (!text) return
  loading.value = true
  try {
    const res = await addApp({ initPrompt: text })
    if (res.data.code === 0 && res.data.data != null) {
      const newAppId = String(res.data.data)
      router.push({ path: `/app/${newAppId}` })
    } else {
      antdMessage.error(res.data.message || '创建失败')
    }
  } finally {
    loading.value = false
  }
}

function applySample(text: string) {
  prompt.value = text
}

function onKeydown(e: KeyboardEvent) {
  if (loading.value) return
  if (e.key !== 'Enter') return
  if (e.shiftKey) return
  e.preventDefault()
  void handleCreate()
}
</script>

<template>
  <div class="prompt">
    <!-- 单层外壳：与 Ant TextArea 组合为唯一可见边框，避免双框嵌套 -->
    <div class="prompt-shell">
      <!-- 空态时叠层展示循环打字机，避免占满 v-model；聚焦或有内容时由占位符承担提示 -->
      <div
        v-show="showTypewriter"
        class="prompt-typewriter"
        aria-hidden="true"
      >
        <span class="prompt-typewriter-inner">{{ typewriterText }}<span class="prompt-typewriter-caret" aria-hidden="true" /></span>
      </div>
      <a-textarea
        v-model:value="prompt"
        :rows="5"
        :maxlength="4000"
        :bordered="false"
        :placeholder="inputFocused || (prompt && prompt.length > 0) ? '有想法，就落地' : ' '"
        class="prompt-field"
        :disabled="loading"
        @focus="inputFocused = true"
        @blur="inputFocused = false"
        @keydown="onKeydown"
      />
    </div>

    <div class="prompt-quick">
      <span class="prompt-quick-label">快速开始</span>
      <div class="prompt-quick-chips">
        <button
          v-for="(item, idx) in QUICK_SAMPLES"
          :key="idx"
          type="button"
          class="prompt-chip"
          @click="applySample(item.text)"
        >
          {{ item.label }}
        </button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.prompt {
  width: 100%;
  max-width: 960px;
  margin: 0 auto;
  text-align: left;
}

.prompt-shell {
  position: relative;
  border-radius: 16px;
  border: 1px solid #e8eaed;
  background: #fff;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.05), 0 4px 14px rgba(15, 23, 42, 0.04);
  transition:
    border-color 0.15s ease,
    box-shadow 0.15s ease;
}

/* 打字机叠在输入区之上展示，不拦截点击（供空态轮播） */
.prompt-typewriter {
  position: absolute;
  z-index: 2;
  inset: 0;
  padding: 14px 16px;
  box-sizing: border-box;
  min-height: 110px;
  text-align: left;
  color: #9ca3af;
  font-size: 0.9375rem;
  line-height: 1.65;
  white-space: pre-wrap;
  word-break: break-word;
  pointer-events: none;
}

.prompt-typewriter-inner {
  display: inline;
}

/* 与输入光标区分的细光标 */
.prompt-typewriter-caret {
  display: inline-block;
  width: 2px;
  height: 1em;
  margin-left: 1px;
  vertical-align: -0.12em;
  background: #c4c9d0;
  animation: prompt-tw-caret 0.9s step-end infinite;
}

@keyframes prompt-tw-caret {
  0%,
  49% {
    opacity: 1;
  }
  50%,
  100% {
    opacity: 0;
  }
}

@media (prefers-reduced-motion: reduce) {
  .prompt-typewriter-caret {
    animation: none;
    opacity: 0.65;
  }
}

.prompt-shell:focus-within {
  border-color: #dce0e6;
  box-shadow:
    0 1px 2px rgba(15, 23, 42, 0.05),
    0 6px 18px rgba(15, 23, 42, 0.05),
    0 0 0 3px rgba(17, 24, 39, 0.05);
}

/* 去掉 Ant TextArea 默认描边/阴影，仅保留外层 .prompt-shell 一层视觉框 */
.prompt-shell :deep(textarea.ant-input),
.prompt-shell :deep(.ant-input) {
  border: none !important;
  box-shadow: none !important;
}

.prompt-field {
  position: relative;
  z-index: 1;
  border-radius: 16px !important;
  padding: 14px 16px !important;
  font-size: 0.9375rem;
  line-height: 1.65;
  /* 关闭纵向 resize，避免右下角出现浏览器默认拖动手柄（竖线/斜纹） */
  resize: none !important;
  min-height: 110px;
  color: #111827 !important;
  background: transparent !important;
}

.prompt-field::placeholder {
  color: #9ca3af;
}

.prompt-quick {
  margin-top: 20px;
  text-align: center;
}

.prompt-quick-label {
  display: block;
  font-size: 0.75rem;
  font-weight: 500;
  letter-spacing: 0.04em;
  text-transform: uppercase;
  color: #9ca3af;
  margin-bottom: 10px;
}

.prompt-quick-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: center;
}

.prompt-chip {
  padding: 7px 14px;
  font-size: 0.8125rem;
  font-weight: 500;
  color: #374151;
  background: #fff;
  border: 1px solid #e8eaed;
  border-radius: 999px;
  cursor: pointer;
  transition:
    background 0.15s ease,
    border-color 0.15s ease,
    color 0.15s ease;
}

.prompt-chip:hover {
  background: #f9fafb;
  border-color: #d1d5db;
  color: #111827;
}

.prompt-chip:active {
  background: #f3f4f6;
}
</style>
