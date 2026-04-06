/// <reference types="vite/client" />

export {}

declare module 'vue-router' {
  interface RouteMeta {
    requiresAuth?: boolean
    /** 为 true 时 BasicLayout 内容区顶边紧贴固定顶栏（仅对话详情等页使用） */
    flushUnderHeader?: boolean
    /** 主页：浅灰底、横向通栏 */
    homeFullBleed?: boolean
  }
}
