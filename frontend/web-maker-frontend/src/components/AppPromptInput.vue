<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { message as antdMessage } from 'ant-design-vue'
import { addApp } from '@/api/appController'

const prompt = ref('')
const loading = ref(false)
const router = useRouter()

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
      <a-textarea
        v-model:value="prompt"
        :rows="5"
        :maxlength="4000"
        :bordered="false"
        placeholder="有想法，就落地"
        class="prompt-field"
        :disabled="loading"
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
  border-radius: 16px;
  border: 1px solid #e8eaed;
  background: #fff;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.05), 0 4px 14px rgba(15, 23, 42, 0.04);
  transition:
    border-color 0.15s ease,
    box-shadow 0.15s ease;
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
