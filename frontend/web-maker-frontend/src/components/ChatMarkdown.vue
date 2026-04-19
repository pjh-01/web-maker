<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { EditOutlined } from '@ant-design/icons-vue'
import { renderMarkdownToSafeHtml } from '@/utils/markdownRender'
import 'highlight.js/styles/github.css'

/** 超过此行数的 fenced 代码块默认折叠 */
const CODE_COLLAPSE_MIN_LINES = 5

/** 动态插入 DOM 使用的内联 SVG：双 chevron，表示展开 / 收起整块代码 */
const SVG_CODE_EXPAND = `<svg class="chat-code-collapse-svg" xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" width="18" height="18" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="2.25" stroke-linecap="round" stroke-linejoin="round"><path d="M6 9l6 6 6-6"/><path d="M6 4l6 6 6-6"/></svg>`
const SVG_CODE_COLLAPSE = `<svg class="chat-code-collapse-svg" xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" width="18" height="18" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="2.25" stroke-linecap="round" stroke-linejoin="round"><path d="M6 15l6-6 6 6"/><path d="M6 10l6-6 6 6"/></svg>`

const props = defineProps<{
  content: string
}>()

/** 以「[工具调用]」开头的行视为工具调用说明，与正文 Markdown 分段渲染 */
type Segment = { kind: 'markdown'; text: string } | { kind: 'tool'; lines: string[] }

function parseSegments(raw: string): Segment[] {
  const lines = raw.split('\n')
  const out: Segment[] = []
  let mdBuf: string[] = []
  let toolBuf: string[] = []
  const isToolLine = (line: string) => /^\s*\[工具调用\]/.test(line)

  const flushMd = () => {
    if (mdBuf.length) {
      out.push({ kind: 'markdown', text: mdBuf.join('\n') })
      mdBuf = []
    }
  }
  const flushTool = () => {
    if (toolBuf.length) {
      out.push({ kind: 'tool', lines: [...toolBuf] })
      toolBuf = []
    }
  }

  for (const line of lines) {
    if (isToolLine(line)) {
      flushMd()
      toolBuf.push(line)
    } else {
      flushTool()
      mdBuf.push(line)
    }
  }
  flushMd()
  flushTool()
  return out
}

const segments = computed(() => parseSegments(props.content ?? ''))

const mdHtml = (text: string) => renderMarkdownToSafeHtml(text)

const wrapRef = ref<HTMLElement | null>(null)

function countBlockCodeLines(pre: HTMLPreElement): number {
  const code = pre.querySelector('code')
  const text = (code ?? pre).textContent ?? ''
  if (!text) return 0
  return text.split('\n').length
}

/** 将过长的 fenced 代码块包一层折叠容器（流式更新会重建 DOM，每次渲染后重新执行） */
function enhanceCollapsibleCodeBlocks(root: HTMLElement | null) {
  if (!root) return
  const pres = root.querySelectorAll<HTMLPreElement>('.chat-md pre')
  pres.forEach((pre) => {
    if (pre.closest('.chat-code-collapse')) return
    const n = countBlockCodeLines(pre)
    if (n <= CODE_COLLAPSE_MIN_LINES) return

    const parent = pre.parentElement
    if (!parent) return
    const nextSibling = pre.nextSibling

    const wrapper = document.createElement('div')
    wrapper.className = 'chat-code-collapse'
    wrapper.dataset.expanded = 'false'
    wrapper.dataset.lines = String(n)

    const body = document.createElement('div')
    body.className = 'chat-code-collapse-body'

    const fog = document.createElement('div')
    fog.className = 'chat-code-collapse-fog'
    fog.setAttribute('aria-hidden', 'true')

    const actions = document.createElement('div')
    actions.className = 'chat-code-collapse-actions'

    const btn = document.createElement('button')
    btn.type = 'button'
    btn.className = 'chat-code-collapse-btn'
    btn.innerHTML = `<span class="chat-code-collapse-icon-inner">${SVG_CODE_EXPAND}</span>`
    btn.setAttribute('aria-expanded', 'false')
    btn.setAttribute('aria-label', `展开代码，共 ${n} 行`)

    actions.appendChild(btn)
    body.appendChild(pre)
    body.appendChild(fog)
    body.appendChild(actions)
    wrapper.appendChild(body)

    if (nextSibling) parent.insertBefore(wrapper, nextSibling)
    else parent.appendChild(wrapper)
  })
}

function onCollapseAreaClick(e: MouseEvent) {
  const t = e.target as HTMLElement | null
  const btn = t?.closest?.('.chat-code-collapse-btn') as HTMLButtonElement | null
  if (!btn || !wrapRef.value?.contains(btn)) return
  const wrap = btn.closest('.chat-code-collapse') as HTMLElement | null
  if (!wrap) return
  const wasExpanded = wrap.dataset.expanded === 'true'
  const nowExpanded = !wasExpanded
  const lines = Number(wrap.dataset.lines || 0)
  wrap.dataset.expanded = nowExpanded ? 'true' : 'false'
  btn.innerHTML = `<span class="chat-code-collapse-icon-inner">${nowExpanded ? SVG_CODE_COLLAPSE : SVG_CODE_EXPAND}</span>`
  btn.setAttribute('aria-expanded', nowExpanded ? 'true' : 'false')
  btn.setAttribute('aria-label', nowExpanded ? '收起代码' : `展开代码，共 ${lines} 行`)
}

function runEnhance() {
  nextTick(() => enhanceCollapsibleCodeBlocks(wrapRef.value))
}

watch(
  () => props.content,
  () => {
    runEnhance()
  },
  { flush: 'post' },
)

onMounted(() => {
  runEnhance()
  wrapRef.value?.addEventListener('click', onCollapseAreaClick)
})

onBeforeUnmount(() => {
  wrapRef.value?.removeEventListener('click', onCollapseAreaClick)
})
</script>

<template>
  <div ref="wrapRef" class="chat-md-wrap">
    <template v-for="(seg, i) in segments" :key="i">
      <div v-if="seg.kind === 'tool'" class="ai-tool-calls" role="group" aria-label="工具调用">
        <div v-for="(line, j) in seg.lines" :key="j" class="ai-tool-call-line">
          <span class="ai-tool-call-icon" aria-hidden="true">
            <EditOutlined />
          </span>
          <span class="ai-tool-call-text">{{ line }}</span>
        </div>
      </div>
      <div v-else class="chat-md" v-html="mdHtml(seg.text)" />
    </template>
  </div>
</template>

<style scoped>
.chat-md-wrap {
  display: flex;
  flex-direction: column;
  gap: 0;
  min-width: 0;
}

/* 工具调用：无框线，仅用灰字 + 编辑图标与正文、代码块区分 */
.ai-tool-calls {
  margin: 0.4em 0;
  padding: 0;
}
.ai-tool-call-line {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  font-size: 12.5px;
  line-height: 1.55;
  color: #64748b;
  letter-spacing: 0.01em;
}
.ai-tool-call-line + .ai-tool-call-line {
  margin-top: 4px;
}
.ai-tool-call-icon {
  flex-shrink: 0;
  display: inline-flex;
  margin-top: 1px;
  font-size: 14px;
  color: #94a3b8;
  opacity: 0.95;
}
.ai-tool-call-text {
  flex: 1;
  min-width: 0;
  font-family: ui-sans-serif, 'Noto Sans SC', system-ui, sans-serif;
  word-break: break-word;
  white-space: pre-wrap;
}

.chat-md {
  font-size: 14px;
  line-height: 1.65;
  color: #1d2129;
  word-break: break-word;
}
.chat-md :deep(p) {
  margin: 0 0 0.6em;
}
.chat-md :deep(p:last-child) {
  margin-bottom: 0;
}
.chat-md :deep(pre) {
  margin: 0.6em 0;
  padding: 12px 14px;
  border-radius: 8px;
  overflow-x: auto;
  background: #f6f8fa;
  border: 1px solid #e5e6eb;
}
/* 折叠容器承担外边距，内部 pre 不再重复外边距 */
.chat-md :deep(.chat-code-collapse pre) {
  margin: 0;
}
.chat-md :deep(.chat-code-collapse) {
  margin: 0.6em 0;
  min-width: 0;
}
.chat-md :deep(.chat-code-collapse-body) {
  position: relative;
  font-size: 12.5px;
  line-height: 1.5;
  border-radius: 8px;
}
/* 折叠高度：约 5 行 + 内边距 */
.chat-md :deep(.chat-code-collapse[data-expanded='false'] .chat-code-collapse-body) {
  max-height: calc(24px + 1.5em * 5);
  overflow: hidden;
}
/* 底部虚化：渐变 + 轻微毛玻璃，压在最后一行代码上 */
.chat-md :deep(.chat-code-collapse-fog) {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: calc(1.5em + 18px);
  z-index: 1;
  pointer-events: none;
  background: linear-gradient(
    to top,
    #f6f8fa 0%,
    rgba(246, 248, 250, 0.82) 35%,
    rgba(246, 248, 250, 0.35) 70%,
    transparent 100%
  );
  backdrop-filter: blur(4px);
  -webkit-backdrop-filter: blur(4px);
  transition: opacity 0.2s ease;
}
.chat-md :deep(.chat-code-collapse[data-expanded='true'] .chat-code-collapse-fog) {
  opacity: 0;
  visibility: hidden;
}
/* 展开后悬停时底部轻遮罩，便于看清收起图标 */
.chat-md :deep(.chat-code-collapse[data-expanded='true'] .chat-code-collapse-body::after) {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: calc(1.5em + 20px);
  z-index: 1;
  pointer-events: none;
  opacity: 0;
  background: linear-gradient(to top, rgba(246, 248, 250, 0.96), transparent);
  transition: opacity 0.2s ease;
}
.chat-md :deep(.chat-code-collapse[data-expanded='true']:hover .chat-code-collapse-body::after) {
  opacity: 1;
}
/* 图标条：叠在代码块底部最后一行区域 */
.chat-md :deep(.chat-code-collapse-actions) {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 2;
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: calc(1.5em + 8px);
  padding-bottom: 6px;
  pointer-events: none;
}
.chat-md :deep(.chat-code-collapse-btn) {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  padding: 0;
  margin: 0;
  border: none;
  border-radius: 50%;
  cursor: pointer;
  color: #165dff;
  background: rgba(255, 255, 255, 0.92);
  box-shadow: 0 1px 3px rgba(15, 23, 42, 0.12);
  opacity: 0;
  pointer-events: auto;
  transition:
    opacity 0.18s ease,
    transform 0.18s ease,
    background 0.18s ease;
}
.chat-md :deep(.chat-code-collapse-btn .chat-code-collapse-icon-inner) {
  display: inline-flex;
  line-height: 0;
}
.chat-md :deep(.chat-code-collapse-btn .chat-code-collapse-svg) {
  display: block;
}
/* 悬停整块代码区域时显示展开/收起图标（非单独一行） */
.chat-md :deep(.chat-code-collapse:hover .chat-code-collapse-btn),
.chat-md :deep(.chat-code-collapse:focus-within .chat-code-collapse-btn) {
  opacity: 1;
}
.chat-md :deep(.chat-code-collapse-btn:hover) {
  background: #fff;
  color: #4080ff;
  transform: scale(1.06);
}
.chat-md :deep(.chat-code-collapse-btn:focus-visible) {
  opacity: 1;
  outline: 2px solid #165dff;
  outline-offset: 2px;
}
@media (hover: none) {
  .chat-md :deep(.chat-code-collapse-btn) {
    opacity: 0.9;
  }
}
.chat-md :deep(code) {
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 12.5px;
}
.chat-md :deep(p code),
.chat-md :deep(li code) {
  padding: 2px 6px;
  border-radius: 4px;
  background: rgba(0, 0, 0, 0.06);
}
.chat-md :deep(ul),
.chat-md :deep(ol) {
  margin: 0.4em 0;
  padding-left: 1.4em;
}
.chat-md :deep(blockquote) {
  margin: 0.6em 0;
  padding: 4px 0 4px 12px;
  border-left: 3px solid #165dff;
  color: #4e5969;
  background: rgba(22, 93, 255, 0.06);
  border-radius: 0 6px 6px 0;
}
.chat-md :deep(a) {
  color: #165dff;
}
.chat-md :deep(h1),
.chat-md :deep(h2),
.chat-md :deep(h3) {
  margin: 0.75em 0 0.4em;
  font-weight: 600;
  line-height: 1.35;
}
.chat-md :deep(h1) {
  font-size: 1.25rem;
}
.chat-md :deep(h2) {
  font-size: 1.1rem;
}
.chat-md :deep(h3) {
  font-size: 1rem;
}
.chat-md :deep(table) {
  border-collapse: collapse;
  width: 100%;
  margin: 0.5em 0;
  font-size: 13px;
}
.chat-md :deep(th),
.chat-md :deep(td) {
  border: 1px solid #e5e6eb;
  padding: 6px 10px;
}
.chat-md :deep(th) {
  background: #f2f3f5;
}
</style>
