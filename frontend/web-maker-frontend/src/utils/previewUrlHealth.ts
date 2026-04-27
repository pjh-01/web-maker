/**
 * 判断 HTML 内容是否为 Spring 等框架返回的错误/占位页，而非用户生成的正常页面
 */
function looksLikeServerErrorPageHtml(html: string): boolean {
  const s = html.slice(0, 16_000)
  return (
    s.includes('Whitelabel Error Page') ||
    s.includes('This application has no explicit mapping for /error') ||
    s.includes('no explicit mapping for /error') ||
    (s.includes('There was an unexpected error') && /\bstatus=404\b/i.test(s)) ||
    s.includes('HTTP Status 404') ||
    s.includes('HTTP Status 500')
  )
}

/**
 * 对预览地址做一次请求检测：非 2xx 或 HTML 为错误占位页时视为无法展示
 * fetch 失败（如跨域）时返回 false，不阻断 iframe（由 iframe 内同源回退再判）
 */
export async function isPreviewUrlBroken(previewUrl: string): Promise<boolean> {
  if (!previewUrl.trim()) return true
  try {
    const res = await fetch(previewUrl, {
      method: 'GET',
      cache: 'no-store',
      credentials: 'omit',
    })
    if (!res.ok) {
      return true
    }
    const ct = res.headers.get('content-type') || ''
    if (ct.includes('text/html') || ct.includes('application/xhtml') || !ct) {
      const text = await res.text()
      if (looksLikeServerErrorPageHtml(text)) {
        return true
      }
    }
    return false
  } catch {
    return false
  }
}

/** iframe 内 document 快速检测（同源时） */
export function isIframeContentServerErrorPage(doc: Document | null | undefined): boolean {
  if (!doc?.body) return false
  const t = doc.body.innerText
  if (t.length > 32_000) {
    return looksLikeServerErrorPageHtml(t.slice(0, 16_000))
  }
  return looksLikeServerErrorPageHtml(t)
}
