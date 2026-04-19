<script setup lang="ts">
import { computed } from 'vue'
import { EditOutlined } from '@ant-design/icons-vue'
import { renderMarkdownToSafeHtml } from '@/utils/markdownRender'
import 'highlight.js/styles/github.css'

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
</script>

<template>
  <div class="chat-md-wrap">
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
