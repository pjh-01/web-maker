/**
 * 对话页右侧 iframe 内可视化选元素：悬浮描边、点击选中，并通过 postMessage 回传主站。
 * 依赖与主站同源（开发环境见 vite 代理 __wm_code_output）以便访问 iframe.contentDocument 注入脚本。
 */

export const PREVIEW_MSG_SOURCE = 'WEB_MAKER_PREVIEW'
export const PARENT_MSG_SOURCE = 'WEB_MAKER_PARENT'

export type PreviewSelectedPayload = {
  tagName: string
  id: string
  className: string
  textSnippet: string
  path: string
}

/** 拼入发给后端的 userMessage 前缀（不含 HTML，节省 token） */
export function formatSelectedForPrompt(p: PreviewSelectedPayload): string {
  const idPart = p.id ? `#${p.id}` : ''
  const cls = p.className
    ?.trim()
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 5)
    .join('.')
  return [
    '[预览页选中元素]',
    `标签: ${p.tagName}${idPart}${cls ? `.${cls}` : ''}`,
    `路径: ${p.path}`,
    `可见文本: ${p.textSnippet}`,
  ].join('\n')
}

/** Alert 简短展示 */
export function summarizeSelectionForAlert(p: PreviewSelectedPayload): string {
  const tail = p.textSnippet.length > 100 ? `${p.textSnippet.slice(0, 100)}…` : p.textSnippet
  return `${p.tagName}${p.id ? `#${p.id}` : ''} · ${tail}`
}

/** 用户消息气泡内一行摘要（与输入正文区分，仅本地展示） */
export function summarizeSelectionForBubble(p: PreviewSelectedPayload): string {
  const firstCls = p.className?.trim().split(/\s+/).filter(Boolean)[0]
  const head = p.id ? `${p.tagName}#${p.id}` : firstCls ? `${p.tagName}.${firstCls}` : p.tagName
  const pathShort = p.path.length > 64 ? `${p.path.slice(0, 64)}…` : p.path
  return `${head} · ${pathShort}`
}

/** iframe 内执行的桥接脚本（单文件字符串，不依赖外部符号） */
function getBridgeScriptText(): string {
  const PS = PARENT_MSG_SOURCE
  const WS = PREVIEW_MSG_SOURCE
  return `(function(){
  var HO='__wm-pe-hover', SEL='__wm-pe-sel';
  var enabled=false, hoverEl=null, selectedEl=null, raf=0, lx=0, ly=0;
  function post(t,payload){ try{ window.parent.postMessage({ source:'${WS}', type:t, payload:payload }, '*'); }catch(e){} }
  function clearHover(){ if(hoverEl){ hoverEl.classList.remove(HO); hoverEl=null; } }
  function clearSel(){ if(selectedEl){ selectedEl.classList.remove(SEL); } }
  function okEl(el){ if(!el||el.nodeType!==1) return null; if(el===document.documentElement||el===document.body) return null; return el; }
  function domPath(el){
    var parts=[], e=el;
    while(e && e!==document.body && e.nodeType===1){
      var tag=e.tagName.toLowerCase();
      var p=e.parentElement;
      if(!p) break;
      var same=[].filter.call(p.children, function(c){ return c.tagName===e.tagName; });
      var idx=same.indexOf(e)+1;
      parts.unshift(tag+':nth-of-type('+idx+')');
      e=p;
    }
    return 'body > '+parts.join(' > ');
  }
  function onMove(e){
    if(!enabled) return;
    lx=e.clientX; ly=e.clientY;
    if(raf) return;
    raf=requestAnimationFrame(function(){
      raf=0;
      if(!enabled) return;
      var el=okEl(document.elementFromPoint(lx,ly));
      if(el===hoverEl) return;
      clearHover();
      if(el && el!==selectedEl){ hoverEl=el; hoverEl.classList.add(HO); }
    });
  }
  function snipText(el){ var t=(el.innerText||'').replace(/\\s+/g,' ').trim(); return t.length>240 ? t.slice(0,240)+'…' : t; }
  function onDown(e){
    if(!enabled) return;
    var el=okEl(e.target);
    if(!el) return;
    e.preventDefault();
    e.stopPropagation();
    clearHover();
    clearSel();
    selectedEl=el;
    selectedEl.classList.add(SEL);
    post('element-selected', {
      tagName: el.tagName.toLowerCase(),
      id: el.id||'',
      className: (el.className && typeof el.className==='string') ? el.className : '',
      textSnippet: snipText(el),
      path: domPath(el)
    });
  }
  var st=document.createElement('style');
  st.textContent='.'+HO+'{outline:2px solid rgba(13,148,136,.55)!important;outline-offset:2px!important;}'+
    '.'+SEL+'{outline:2px solid #0f766e!important;outline-offset:2px!important;}';
  (document.head||document.documentElement).appendChild(st);
  document.addEventListener('mousemove', onMove, true);
  document.addEventListener('mousedown', onDown, true);
  window.addEventListener('message', function(ev){
    var d=ev.data;
    if(!d||d.source!=='${PS}'||d.type!=='set-edit-mode') return;
    enabled=!!d.enabled;
    if(!enabled){ clearHover(); clearSel(); selectedEl=null; }
  });
})();`
}

/** 尝试向同源 iframe 注入桥接脚本 */
export function tryInjectPreviewBridge(iframe: HTMLIFrameElement): boolean {
  try {
    const doc = iframe.contentDocument
    if (!doc) return false
    const id = '__wm-preview-bridge-script'
    if (doc.getElementById(id)) return true
    const script = doc.createElement('script')
    script.id = id
    script.textContent = getBridgeScriptText()
    ;(doc.head || doc.documentElement).appendChild(script)
    return true
  } catch {
    return false
  }
}

export function postEditModeToIframe(iframe: HTMLIFrameElement | null, enabled: boolean): void {
  iframe?.contentWindow?.postMessage(
    { source: PARENT_MSG_SOURCE, type: 'set-edit-mode', enabled },
    '*',
  )
}

/** 主窗口监听 iframe postMessage */
export function createPreviewSelectionListener(
  onSelect: (payload: PreviewSelectedPayload) => void,
): () => void {
  const handler = (ev: MessageEvent) => {
    const d = ev.data
    if (!d || d.source !== PREVIEW_MSG_SOURCE || d.type !== 'element-selected') return
    onSelect(d.payload as PreviewSelectedPayload)
  }
  window.addEventListener('message', handler)
  return () => window.removeEventListener('message', handler)
}
