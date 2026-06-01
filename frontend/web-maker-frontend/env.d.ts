/// <reference types="vite/client" />

export {}

interface ImportMetaEnv {
  readonly VITE_ENV_PROFILE?: 'local' | 'prod'
  readonly VITE_LOCAL_API_BASE_URL?: string
  readonly VITE_PROD_API_BASE_URL?: string
  readonly VITE_LOCAL_DEPLOY_SITE_ORIGIN?: string
  readonly VITE_PROD_DEPLOY_SITE_ORIGIN?: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}

declare module 'vue-router' {
  interface RouteMeta {
    requiresAuth?: boolean
    /** 为 true 时 BasicLayout 内容区顶边紧贴固定顶栏（仅对话详情等页使用） */
    flushUnderHeader?: boolean
    /** 主页：浅灰底、横向通栏 */
    homeFullBleed?: boolean
  }
}
