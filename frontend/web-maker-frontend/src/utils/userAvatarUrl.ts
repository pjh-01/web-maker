import { API_BASE_URL } from '@/config/apiBase'

/**
 * 将后端 userAvatar 转为可展示的完整 URL。
 * 后端存于 classpath static（如 user_avatar/xxx.png），随 servlet context-path（/api）暴露，
 * 故相对路径需拼在 API_BASE_URL（含 /api）之后，而非去掉 /api 的根域名。
 */
export function resolveUserAvatarUrl(path?: string | null): string {
  if (path == null || path === '') return ''
  const p = String(path).trim()
  if (p.startsWith('http://') || p.startsWith('https://')) return p
  const base = API_BASE_URL.replace(/\/$/, '')
  const rel = p.replace(/^\//, '')
  return `${base}/${rel}`
}
