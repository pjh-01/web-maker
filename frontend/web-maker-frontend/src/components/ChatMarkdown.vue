<script setup lang="ts">
import { computed } from 'vue'
import { renderMarkdownToSafeHtml } from '@/utils/markdownRender'
import 'highlight.js/styles/github.css'

const props = defineProps<{
  content: string
}>()

const html = computed(() => renderMarkdownToSafeHtml(props.content))
</script>

<template>
  <div class="chat-md" v-html="html" />
</template>

<style scoped>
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
