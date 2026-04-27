import { API_BASE_URL } from '@/config/apiBase'

function normType(codeGenType: string): string {
  return (codeGenType || 'html').trim() || 'html'
}

/**
 * 构建 code_output 下某文件的相对 URL（以 /code_output 开头，含 _t 缓存键）
 */
export function buildCodeOutputFileRelative(
  appId: string,
  codeGenType: string,
  fileInDir: string,
  cacheKey: string | number,
): string {
  const t = normType(codeGenType)
  const dir = `${t}_${appId}`
  return `/code_output/${dir}/${fileInDir}?_t=${cacheKey}`
}

/**
 * code_output 下 index.html 的相对路径（不含 host，以 /code_output 开头）
 * Vue 工程模式默认可预览路径为 dist/index.html（需 npm 构建后才有）
 */
export function buildCodeOutputRelativePath(
  appId: string,
  codeGenType: string,
  cacheKey: string | number,
): string {
  const t = normType(codeGenType)
  const fileInDir = t === 'vue_project' ? 'dist/index.html' : 'index.html'
  return buildCodeOutputFileRelative(appId, codeGenType, fileInDir, cacheKey)
}

function buildPreviewUrlFromRel(rel: string): string {
  if (import.meta.env.DEV) {
    const origin = typeof window !== 'undefined' ? window.location.origin : ''
    return `${origin}/__wm_code_output${rel}`
  }
  const base = API_BASE_URL.replace(/\/$/, '')
  return `${base}${rel}`
}

/**
 * iframe 预览完整 URL。
 * 开发环境走 Vite 代理 `/__wm_code_output` → 与主站同域，便于注入选元素脚本；
 * 生产构建仍直连 API_BASE_URL（若前后端分域，可视化选区可能受限，需网关同源）。
 */
export function buildPreviewIframeUrl(
  appId: string,
  codeGenType: string,
  cacheKey: string | number,
): string {
  return buildPreviewUrlFromRel(buildCodeOutputRelativePath(appId, codeGenType, cacheKey))
}

/**
 * 解析最终 iframe 地址。
 * Vue 工程（vue_project）：若尚未构建出 dist（例如大模型只写了根目录 index.html、或没有 package.json 导致未跑 npm build），
 * 对 dist/index.html 的 HEAD 为 404 时回退到同目录下 index.html，避免白屏/Whitelabel 404。
 * HEAD 不可用时（如跨域）仍优先 dist，与旧版行为一致。
 */
export async function resolvePreviewIframeUrl(
  appId: string,
  codeGenType: string,
  cacheKey: string | number,
): Promise<string> {
  const t = normType(codeGenType)
  if (t !== 'vue_project') {
    return buildPreviewIframeUrl(appId, codeGenType, cacheKey)
  }
  const relDist = buildCodeOutputFileRelative(appId, t, 'dist/index.html', cacheKey)
  const uDist = buildPreviewUrlFromRel(relDist)
  const uRoot = buildPreviewUrlFromRel(buildCodeOutputFileRelative(appId, t, 'index.html', cacheKey))
  if (typeof fetch === 'undefined') {
    return uRoot
  }
  try {
    const r = await fetch(uDist, { method: 'HEAD', cache: 'no-store' })
    if (r.ok) return uDist
    if (r.status === 404) return uRoot
  } catch {
    // 保留 dist URL，与旧版一致
  }
  return uDist
}
