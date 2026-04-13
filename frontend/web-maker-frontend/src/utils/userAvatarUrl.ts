import { API_BASE_URL } from '@/config/apiBase'

const SCREEN_SHOT_PREFIX = 'screen_shot/'

/**
 * 将后端返回的 classpath static 相对路径转为可请求的完整 URL（与 servlet context-path /api 对齐）。
 * 适用于 userAvatar、任意静态资源（不含「仅子路径」的 cover，见 {@link resolveAppCoverUrl}）。
 */
export function resolveStaticResourceUrl(path?: string | null): string {
  if (path == null || path === '') return ''
  let p = String(path).trim()
  if (p.startsWith('http://') || p.startsWith('https://')) return p
  p = p.replace(/\\/g, '/')
  // 若误传本机绝对路径，尽量截取 static/ 之后的相对段
  const staticIdx = p.toLowerCase().lastIndexOf('/static/')
  if (staticIdx !== -1) {
    p = p.slice(staticIdx + '/static/'.length)
  }
  const base = API_BASE_URL.replace(/\/$/, '')
  const rel = p.replace(/^\//, '')
  return `${base}/${rel}`
}

/**
 * 将后端 userAvatar 转为可展示的完整 URL（同 {@link resolveStaticResourceUrl}）。
 */
export function resolveUserAvatarUrl(path?: string | null): string {
  return resolveStaticResourceUrl(path)
}

/**
 * 应用封面：后端存 `0a646b2a/07450_compressed.jpg` 这类子路径，静态文件实际在 `screen_shot/` 下。
 * http(s) 外链原样返回；已含 `screen_shot/` 前缀则不再重复拼接。
 */
export function resolveAppCoverUrl(cover?: string | null): string {
  if (cover == null || cover === '') return ''
  let p = String(cover).trim()
  if (p.startsWith('http://') || p.startsWith('https://')) return p
  p = p.replace(/\\/g, '/')
  const staticIdx = p.toLowerCase().lastIndexOf('/static/')
  if (staticIdx !== -1) {
    p = p.slice(staticIdx + '/static/'.length)
  }
  p = p.replace(/^\//, '')
  if (p.toLowerCase().startsWith(SCREEN_SHOT_PREFIX)) {
    return resolveStaticResourceUrl(p)
  }
  return resolveStaticResourceUrl(`${SCREEN_SHOT_PREFIX}${p}`)
}
