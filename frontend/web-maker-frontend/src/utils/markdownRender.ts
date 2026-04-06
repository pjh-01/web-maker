import MarkdownIt from 'markdown-it'
import hljs from 'highlight.js'
import DOMPurify from 'dompurify'

/**
 * Markdown → HTML（代码块使用 highlight.js），再经 DOMPurify 消毒后供 v-html 使用
 */
const md = new MarkdownIt({
  html: false,
  linkify: true,
  typographer: true,
  breaks: true,
  highlight(str, lang) {
    if (lang && hljs.getLanguage(lang)) {
      try {
        return hljs.highlight(str, { language: lang }).value
      } catch {
        return escapeHtml(str)
      }
    }
    return hljs.highlightAuto(str).value
  },
})

function escapeHtml(s: string) {
  return s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
}

/** 为代码块补上 hljs 类名，便于 highlight.js 主题着色 */
function ensureHljsClass(html: string): string {
  return html
    .replace(/<pre><code class="([^"]*)">/g, '<pre><code class="hljs $1">')
    .replace(/<pre><code>/g, '<pre><code class="hljs">')
}

export function renderMarkdownToSafeHtml(raw: string): string {
  const html = ensureHljsClass(md.render(raw || ''))
  return DOMPurify.sanitize(html, {
    ADD_ATTR: ['target', 'rel', 'class'],
  })
}
