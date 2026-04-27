<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Modal, message as antdMessage } from 'ant-design-vue'
import { DownOutlined, DownloadOutlined, EditOutlined } from '@ant-design/icons-vue'
import { getAppVoById, deployApp, deleteApp, deleteAppAdmin, downloadAppSourceCode } from '@/api/appController'
import AppChatPanel from '@/components/AppChatPanel.vue'
import AppWebPreview from '@/components/AppWebPreview.vue'
import PreviewGenerationWait from '@/components/PreviewGenerationWait.vue'
import PreviewGenerationError from '@/components/PreviewGenerationError.vue'
import { routeParamAsString } from '@/utils/routeParams'
import { API_BASE_URL } from '@/config/apiBase'
import { resolvePreviewIframeUrl } from '@/config/previewIframeUrl'
import { isPreviewUrlBroken } from '@/utils/previewUrlHealth'
import type { PreviewSelectedPayload } from '@/utils/previewVisualEditor'
import { useLoginUserStore } from '@/stores/loginUser'
import { resolveUserAvatarUrl } from '@/utils/userAvatarUrl'

const route = useRoute()
const router = useRouter()
const loginUserStore = useLoginUserStore()
const pageRoot = ref<HTMLElement | null>(null)
const appId = routeParamAsString(route.params.id)
const appInfo = ref<API.AppVO>()
const deployUrl = ref<string>('')
const deploying = ref(false)
const downloading = ref(false)
/** 右侧预览：可视化点选元素 */
const previewEditMode = ref(false)
const previewSelectedElement = ref<PreviewSelectedPayload | null>(null)
/** 右侧 iframe 是否成功注入选元素脚本（跨域时为 false；iframe 加载完成前为 false） */
const previewBridgeOk = ref(false)
/** 历史消息≥2 条时可展示右侧站点预览 */
const previewUnlockedByHistory = ref(false)
/** 流式生成完成后解锁预览 */
const previewUnlockedByStream = ref(false)
/** 左侧是否正在流式生成（右侧占位提示用） */
const isStreaming = ref(false)
/** 流已结束，等待磁盘写入后再加载 iframe（与手动访问 index.html 对齐） */
const previewPreparing = ref(false)
/** 流结束后刷新 iframe，避免缓存旧页面 */
const previewRefreshKey = ref(0)
/** 应用信息悬浮层显隐 */
const infoPopoverOpen = ref(false)

/** 已解析到预览 URL 后，校验收内容是否为有效页面（非 Whitelabel 等） */
const previewVerifying = ref(false)
/** 校验失败或 iframe 内检测到错误页，展示错误占位 */
const previewLoadError = ref(false)

/** 右侧占位：流式 / 准备 / 校验 URL / 静候 */
const previewWaitPhase = computed<'streaming' | 'preparing' | 'verifying' | 'idle'>(() => {
  if (isStreaming.value) return 'streaming'
  if (previewPreparing.value) return 'preparing'
  if (previewVerifying.value) return 'verifying'
  return 'idle'
})

async function fetchAppInfo() {
  if (!appId) return
  const res = await getAppVoById({ id: appId })
  if (res.data.code === 0) appInfo.value = res.data.data
}

/** 仅应用所有者可在该页发起对话（与后端权限一致） */
const canChat = computed(() => {
  const vo = appInfo.value
  if (!vo) return false
  const uid = loginUserStore.loginUser.id
  const owner = vo.userId
  if (uid == null || owner == null) return false
  return String(uid) === String(owner)
})

const isAdmin = computed(() => loginUserStore.loginUser.userRole === 'admin')

/** 创建者头像：后端返回 user_avatar/... 相对路径 */
const creatorAvatarUrl = computed(() => resolveUserAvatarUrl(appInfo.value?.user?.userAvatar))

/** 生成类型展示（与后端 CodeGenTypeEnum、应用编辑页一致） */
const codeGenLabel = computed(() => {
  const v = appInfo.value?.codeGenType?.trim() || ''
  const map: Record<string, string> = {
    html: '原生 HTML 模式',
    multi_file: '原生多文件模式',
    vue_project: 'Vue 工程模式',
  }
  return map[v] || v || '—'
})

/** 与后端一致：所有者或管理员可拉取对话历史 */
const canLoadChatHistory = computed(() => canChat.value || isAdmin.value)

/** 本人或管理员可见：修改 / 删除 */
const canManageApp = computed(() => {
  if (!appInfo.value) return false
  if (canChat.value) return true
  return isAdmin.value
})

/** 非本人管理员删除时走管理端接口 */
const deleteUsesAdminApi = computed(() => isAdmin.value && !canChat.value)

function popupContainer() {
  return pageRoot.value ?? document.body
}

function goEdit() {
  if (!appId) return
  infoPopoverOpen.value = false
  router.push(`/app/edit/${appId}`)
}

function handleDeleteApp() {
  if (!appId) return
  infoPopoverOpen.value = false
  Modal.confirm({
    title: '确认删除该应用？',
    content: '删除后不可恢复',
    okText: '删除',
    okButtonProps: { danger: true },
    cancelText: '取消',
    onOk: async () => {
      const res = deleteUsesAdminApi.value
        ? await deleteAppAdmin({ id: appId })
        : await deleteApp({ id: appId })
      if (res.data.code === 0) {
        antdMessage.success('删除成功')
        router.push('/')
      } else {
        antdMessage.error(res.data.message || '删除失败')
      }
    },
  })
}

watch(
  () => appId,
  (id) => {
    if (!id) {
      appInfo.value = undefined
      return
    }
    appInfo.value = undefined
    void fetchAppInfo()
  },
  { immediate: true },
)

/** iframe 预览地址（vue_project 会异步探测 dist 是否存在，失败则回退根 index.html） */
const previewUrl = ref('')

let previewResolveSeq = 0
watch(
  () => [
    appId,
    appInfo.value?.codeGenType,
    previewRefreshKey.value,
    isStreaming.value,
    previewPreparing.value,
    previewUnlockedByHistory.value,
    previewUnlockedByStream.value,
  ],
  async () => {
    if (!appId) {
      previewUrl.value = ''
      previewLoadError.value = false
      previewVerifying.value = false
      return
    }
    if (isStreaming.value) {
      previewUrl.value = ''
      previewLoadError.value = false
      previewVerifying.value = false
      return
    }
    if (previewPreparing.value) {
      previewUrl.value = ''
      previewLoadError.value = false
      previewVerifying.value = false
      return
    }
    if (!previewUnlockedByHistory.value && !previewUnlockedByStream.value) {
      previewUrl.value = ''
      previewLoadError.value = false
      previewVerifying.value = false
      return
    }
    const seq = ++previewResolveSeq
    const codeGenType = appInfo.value?.codeGenType?.trim() || 'html'
    const u = await resolvePreviewIframeUrl(appId, codeGenType, previewRefreshKey.value)
    if (seq !== previewResolveSeq) return
    previewUrl.value = u
    previewLoadError.value = false
    previewVerifying.value = true
    const bad = await isPreviewUrlBroken(u)
    if (seq !== previewResolveSeq) return
    previewVerifying.value = false
    previewLoadError.value = bad
  },
  { immediate: true, flush: 'post' },
)

watch(
  previewUrl,
  (u) => {
    previewBridgeOk.value = false
    if (!u) {
      previewLoadError.value = false
      previewEditMode.value = false
      previewSelectedElement.value = null
    }
  },
  { immediate: true },
)

function onPreviewBroken() {
  previewLoadError.value = true
  previewBridgeOk.value = false
  previewEditMode.value = false
  previewSelectedElement.value = null
}

function togglePreviewEdit() {
  if (!previewUrl.value || previewLoadError.value) {
    antdMessage.warning('预览就绪后可使用可视化编辑')
    return
  }
  if (!canChat.value) return
  if (previewEditMode.value) {
    previewEditMode.value = false
    previewSelectedElement.value = null
  } else {
    if (!previewBridgeOk.value) {
      antdMessage.warning('预览为跨域，无法点选元素。请使用开发服务器（已配置同源代理）或将前后端部署为同域。')
      return
    }
    previewEditMode.value = true
  }
}

function onPreviewBridgeReady(ok: boolean) {
  previewBridgeOk.value = ok
}

function onPreviewElementSelect(payload: PreviewSelectedPayload) {
  if (!previewEditMode.value) return
  previewSelectedElement.value = payload
}

function clearPreviewSelection() {
  previewSelectedElement.value = null
}

function onPreviewSendReset() {
  previewSelectedElement.value = null
  previewEditMode.value = false
}

/** 首屏游标结果可推断「对话总条数≥2」时展示右侧预览（不区分 user/ai） */
function onHistoryMeta(payload: { totalKnownAtLeast2: boolean }) {
  if (payload.totalKnownAtLeast2) {
    previewUnlockedByHistory.value = true
    previewRefreshKey.value = Date.now()
  }
}

function onStreamStart() {
  previewUnlockedByStream.value = false
  previewPreparing.value = false
  isStreaming.value = true
}

async function onStreamDone() {
  await fetchAppInfo()
  isStreaming.value = false
  previewPreparing.value = true
  // 流结束后再稍等，降低「目录尚未写完就请求」导致的 404
  await new Promise((r) => setTimeout(r, 5000))
  // 在延迟结束后再更新缓存破坏参数，避免 iframe 在磁盘尚未写完时就请求并缓存旧/空响应
  previewRefreshKey.value = Date.now()
  previewUnlockedByStream.value = true
  previewPreparing.value = false
}

function onStreamError() {
  isStreaming.value = false
  previewPreparing.value = false
}

const handleDeploy = async () => {
  if (!appId) return
  deploying.value = true
  try {
    const res = await deployApp({ appId })
    if (res.data.code === 0 && res.data.data) {
      deployUrl.value = res.data.data
      Modal.info({
        title: '部署成功',
        content: `访问地址：${deployUrl.value}`,
        okText: '打开',
        onOk: () => window.open(deployUrl.value, '_blank'),
      })
    } else {
      antdMessage.error(res.data.message || '部署失败')
    }
  } finally {
    deploying.value = false
  }
}

/** 从 Content-Disposition 解析文件名 */
function filenameFromContentDisposition(header?: string): string | null {
  if (!header) return null
  const m =
    /filename\*=UTF-8''([^;\s]+)|filename\*=([^']+)'[^']*'([^;\s]+)|filename="([^"]+)"|filename=([^;\s]+)/i.exec(
      header,
    )
  if (!m) return null
  const raw = m[1] || m[3] || m[4] || m[5]
  if (!raw) return null
  try {
    return decodeURIComponent(raw.replace(/\+/g, ' '))
  } catch {
    return raw
  }
}

/** 下载应用源码 zip（GET 二进制） */
async function handleDownloadSource() {
  if (!appId) return
  downloading.value = true
  try {
    const res = await downloadAppSourceCode(
      { appId: appId as unknown as number },
      { responseType: 'blob' },
    )
    const blob = res.data as Blob
    if (blob.type.includes('application/json')) {
      const text = await blob.text()
      try {
        const j = JSON.parse(text) as { code?: number; message?: string }
        if (j.code !== undefined && j.code !== 0) {
          antdMessage.error(j.message || '下载失败')
          return
        }
      } catch {
        antdMessage.error('下载失败')
        return
      }
    }
    const cd = res.headers['content-disposition'] as string | undefined
    const name = filenameFromContentDisposition(cd) || `app-${appId}-source.zip`
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = name
    a.rel = 'noopener'
    document.body.appendChild(a)
    a.click()
    a.remove()
    URL.revokeObjectURL(url)
    antdMessage.success('已开始下载')
  } catch (e) {
    console.error(e)
    antdMessage.error('下载失败')
  } finally {
    downloading.value = false
  }
}
</script>

<template>
  <div ref="pageRoot" class="app-chat-page">
    <header class="chat-header">
      <div class="header-inner">
        <div class="header-left">
          <div class="eyebrow">应用会话</div>
          <div class="title-row">
            <h1 class="app-title">{{ appInfo?.appName || '加载中…' }}</h1>
            <span v-if="appInfo" class="code-gen-badge" :title="appInfo.codeGenType || ''">{{ codeGenLabel }}</span>
            <a-popover
              :open="infoPopoverOpen"
              trigger="click"
              placement="bottomLeft"
              :arrow="false"
              overlay-class-name="app-chat-info-overlay"
              :get-popup-container="popupContainer"
              @open-change="infoPopoverOpen = $event"
            >
              <template #content>
                <div class="info-popover-body">
                  <div class="info-popover-section">
                    <div class="section-label">应用基础信息</div>
                    <div class="creator-block">
                      <span class="field-label">创建者</span>
                      <div class="creator-row">
                        <a-avatar :size="44" :src="creatorAvatarUrl || undefined" class="creator-avatar">
                          {{ (appInfo?.user?.userName || '?').slice(0, 1) }}
                        </a-avatar>
                        <span class="creator-name">{{ appInfo?.user?.userName || '未知用户' }}</span>
                      </div>
                    </div>
                    <div class="codegen-row">
                      <span class="field-label">生成类型</span>
                      <span class="codegen-value">{{ codeGenLabel }}</span>
                    </div>
                    <div class="time-row">
                      <span class="field-label">创建时间</span>
                      <span class="time-value">{{ appInfo?.createTime || '—' }}</span>
                    </div>
                  </div>
                  <div v-if="canManageApp" class="info-popover-actions">
                    <a-button type="primary" block class="btn-edit" @click="goEdit">修改</a-button>
                    <a-button danger block class="btn-del" @click="handleDeleteApp">删除</a-button>
                  </div>
                </div>
              </template>
              <button
                type="button"
                class="info-trigger"
                :class="{ 'is-open': infoPopoverOpen }"
                aria-label="查看应用信息"
                :aria-expanded="infoPopoverOpen"
              >
                <DownOutlined class="info-trigger-icon" />
              </button>
            </a-popover>
          </div>
          <p class="header-sub">实时对话与生成预览 · 左侧输入，右侧查看页面效果</p>
        </div>
        <div class="header-actions">
          <a-tooltip :title="previewEditMode ? '退出可视化编辑' : '可视化编辑（点选右侧预览元素）'">
            <a-button
              size="large"
              class="btn-preview-edit"
              :type="previewEditMode ? 'primary' : 'default'"
              :disabled="!appId || !previewUrl || previewLoadError || previewVerifying || !canChat"
              @click="togglePreviewEdit"
            >
              <EditOutlined />
            </a-button>
          </a-tooltip>
          <a-button
            size="large"
            class="btn-download"
            :loading="downloading"
            :disabled="!appId"
            @click="handleDownloadSource"
          >
            <template #icon>
              <DownloadOutlined />
            </template>
            下载源码
          </a-button>
          <a-button type="primary" size="large" class="btn-deploy" :loading="deploying" @click="handleDeploy">
            部署
          </a-button>
        </div>
      </div>
    </header>

    <div class="main-content">
      <div class="chat-col chat-surface">
        <!-- 等应用信息拉取后再挂载对话面板，此时 canLoadChatHistory / canChat 才准确，避免首屏跳过 listChatHistory 接口 -->
        <a-spin v-if="!appInfo" class="chat-panel-loading" tip="加载应用信息…" />
        <AppChatPanel
          v-else
          :app-id="appId"
          :can-send="canChat"
          :can-load-history="canLoadChatHistory"
          :init-prompt="appInfo.initPrompt ?? ''"
          :preview-selection="previewSelectedElement"
          @stream-start="onStreamStart"
          @stream-done="onStreamDone"
          @stream-error="onStreamError"
          @history-meta="onHistoryMeta"
          @clear-preview-selection="clearPreviewSelection"
          @preview-send-reset="onPreviewSendReset"
        />
      </div>
      <div class="preview-col preview-surface">
        <div class="preview-chrome">
          <div class="preview-label">
            <span class="preview-label-dot" />
            生成后的网页展示
          </div>
          <div v-if="!previewUrl || previewVerifying" class="preview-placeholder">
            <PreviewGenerationWait :phase="previewWaitPhase" />
          </div>
          <div v-else-if="previewLoadError" class="preview-placeholder">
            <PreviewGenerationError
              :hint-build="(appInfo?.codeGenType || '').trim() === 'vue_project'"
            />
          </div>
          <AppWebPreview
            v-else
            :key="'preview-' + String(previewRefreshKey)"
            :url="previewUrl"
            :edit-mode="previewEditMode && !!previewUrl"
            @select="onPreviewElementSelect"
            @bridge-ready="onPreviewBridgeReady"
            @preview-broken="onPreviewBroken"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
/* 现代工作台：冷色底 + 青绿强调，与生成/部署场景契合 */
.app-chat-page {
  --chat-ink: #0f172a;
  --chat-muted: #64748b;
  --chat-accent: #0d9488;
  --chat-accent-hover: #0f766e;
  --chat-glass: rgba(255, 255, 255, 0.72);
  --chat-border: rgba(15, 23, 42, 0.08);
  font-family: 'Plus Jakarta Sans', 'Noto Sans SC', system-ui, sans-serif;
  /* 与 BasicLayout 配合：仅 margin-top 占顶栏，无重复 padding-top，故可用高度 +70px */
  height: calc(100vh - 24px - 48px - 48px);
  max-height: calc(100vh - 24px - 48px - 48px);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  border-radius: 0 0 20px 20px;
  background:
    radial-gradient(1200px 480px at 12% -8%, rgba(13, 148, 136, 0.14), transparent 55%),
    radial-gradient(900px 400px at 92% 0%, rgba(59, 130, 246, 0.1), transparent 50%),
    linear-gradient(165deg, #f4f7fb 0%, #eef2f7 45%, #e8edf4 100%);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.85),
    0 24px 48px -24px rgba(15, 23, 42, 0.18);
  animation: chatPageIn 0.5s cubic-bezier(0.22, 1, 0.36, 1) both;
}

@keyframes chatPageIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.chat-header {
  position: relative;
  flex-shrink: 0;
  padding: 0;
  overflow: hidden;
  border-radius: 0;
  border-bottom: 1px solid var(--chat-border);
  background: var(--chat-glass);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
}

.header-inner {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  padding: 18px 28px 20px;
  flex-wrap: wrap;
}

.header-left {
  min-width: 0;
  flex: 1;
}

.eyebrow {
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: var(--chat-accent);
  margin-bottom: 6px;
  font-family: 'Plus Jakarta Sans', sans-serif;
}

.title-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px 12px;
  margin-bottom: 8px;
}

.app-title {
  margin: 0;
  font-size: clamp(1.35rem, 2.5vw, 1.65rem);
  font-weight: 700;
  letter-spacing: -0.02em;
  line-height: 1.25;
  color: var(--chat-ink);
  font-family: 'Noto Sans SC', 'Plus Jakarta Sans', sans-serif;
  max-width: min(100%, 52ch);
}

.code-gen-badge {
  flex-shrink: 0;
  align-self: center;
  font-size: 12px;
  font-weight: 600;
  line-height: 1.2;
  padding: 4px 10px;
  border-radius: 999px;
  background: rgba(13, 148, 136, 0.12);
  color: #0f766e;
  border: 1px solid rgba(13, 148, 136, 0.25);
  max-width: min(200px, 40vw);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.info-trigger {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  padding: 0;
  border: 1px solid var(--chat-border);
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.85);
  color: var(--chat-muted);
  cursor: pointer;
  transition:
    color 0.2s,
    border-color 0.2s,
    background 0.2s,
    transform 0.25s cubic-bezier(0.34, 1.56, 0.64, 1);
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.06);
}

.info-trigger:hover {
  color: var(--chat-accent);
  border-color: rgba(13, 148, 136, 0.35);
  background: #fff;
}

.info-trigger.is-open {
  color: var(--chat-accent);
  border-color: rgba(13, 148, 136, 0.45);
  background: rgba(13, 148, 136, 0.08);
}

.info-trigger-icon {
  font-size: 13px;
  transition: transform 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.info-trigger.is-open .info-trigger-icon {
  transform: rotate(180deg);
}

.header-sub {
  margin: 0;
  font-size: 13px;
  line-height: 1.55;
  color: var(--chat-muted);
  max-width: 640px;
}

.header-actions {
  display: flex;
  align-items: center;
  flex-shrink: 0;
  gap: 12px;
  padding-bottom: 2px;
}

.btn-preview-edit {
  width: 60px;
  min-width: 60px;
  height: 40px;
  padding: 0 !important;
  font-weight: 600;
  border-radius: 12px !important;
}

/* 未进入编辑：青绿浅底+清晰描边，避免与白底顶栏融在一起 */
.btn-preview-edit.ant-btn-default {
  background: linear-gradient(180deg, #ecfdf5 0%, #d1fae5 100%) !important;
  border: 1px solid rgba(13, 148, 136, 0.45) !important;
  color: #0f766e !important;
  box-shadow: 0 1px 3px rgba(13, 148, 136, 0.12);
}
.btn-preview-edit.ant-btn-default:hover {
  border-color: #0d9488 !important;
  color: #115e59 !important;
  background: linear-gradient(180deg, #d1fae5 0%, #a7f3d0 100%) !important;
}

.btn-download {
  min-width: 120px;
  height: 40px;
  font-weight: 600;
  border-radius: 12px !important;
  border-color: rgba(15, 23, 42, 0.12) !important;
  color: var(--chat-ink) !important;
  background: rgba(255, 255, 255, 0.92) !important;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.06);
}

.btn-download:hover {
  border-color: rgba(13, 148, 136, 0.35) !important;
  color: var(--chat-accent) !important;
}

.btn-deploy {
  min-width: 108px;
  height: 40px;
  font-weight: 600;
  border-radius: 12px !important;
  background: linear-gradient(135deg, #0d9488 0%, #0f766e 100%) !important;
  border: none !important;
  box-shadow: 0 8px 20px -8px rgba(13, 148, 136, 0.65);
}

.btn-deploy:hover {
  filter: brightness(1.06);
}

.main-content {
  display: grid;
  grid-template-columns: 1fr 3fr;
  flex: 1;
  min-height: 0;
  overflow: hidden;
  border-radius: 0 0 20px 20px;
}

.chat-col,
.preview-col {
  min-width: 0;
  display: flex;
  flex-direction: column;
  min-height: 0;
  overflow: hidden;
}

.chat-col {
  border-right: 1px solid rgba(15, 23, 42, 0.07);
}

.chat-panel-loading {
  flex: 1;
  min-height: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
}

/* 与主面板统一的对话区底色 */
.chat-surface :deep(.chat-panel) {
  background: linear-gradient(180deg, rgba(248, 250, 252, 0.95) 0%, rgba(241, 245, 249, 0.98) 100%);
}

.chat-surface :deep(.input-bar) {
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(8px);
  border-top: 1px solid rgba(15, 23, 42, 0.06);
  padding-bottom: 10px;
}

.preview-surface {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  padding: 12px;
  background: linear-gradient(145deg, rgba(226, 232, 240, 0.55) 0%, rgba(241, 245, 249, 0.35) 100%);
}

/* 右侧预览：标签 + 内容区平铺，无内层嵌套「画框」 */
.preview-chrome {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  border-radius: 18px;
  background: linear-gradient(180deg, #ffffff 0%, #f8fafc 100%);
  box-shadow:
    0 1px 0 rgba(255, 255, 255, 0.9) inset,
    0 12px 32px -16px rgba(15, 23, 42, 0.12);
  overflow: hidden;
}

.preview-label {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 18px;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  color: #475569;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.95) 0%, rgba(248, 250, 252, 0.9) 100%);
  border-bottom: 1px solid rgba(15, 23, 42, 0.07);
  font-family: 'Plus Jakarta Sans', 'Noto Sans SC', sans-serif;
  box-shadow: 0 1px 0 rgba(255, 255, 255, 0.75) inset;
}

.preview-label-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: linear-gradient(135deg, #3b82f6, #0d9488);
  box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.2);
  animation: pulseDot 2.4s ease-in-out infinite;
}

@keyframes pulseDot {
  0%,
  100% {
    opacity: 1;
    transform: scale(1);
  }
  50% {
    opacity: 0.85;
    transform: scale(0.92);
  }
}

.preview-chrome :deep(.preview-frame-root) {
  flex: 1;
  min-height: 0;
  border-radius: 0;
  overflow: hidden;
  box-shadow: none;
  background: #fff;
}

.preview-placeholder {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

/* 悬浮窗内容（结构在 Popover slot 内，用深度选择器配合 overlay class） */
.info-popover-body {
  min-width: 260px;
  max-width: 320px;
}

.info-popover-section {
  padding-bottom: 4px;
}

.section-label {
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: #64748b;
  margin-bottom: 14px;
  font-family: 'Plus Jakarta Sans', sans-serif;
}

.field-label {
  display: block;
  font-size: 12px;
  color: #94a3b8;
  margin-bottom: 6px;
}

.codegen-row {
  margin-bottom: 16px;
}

.codegen-value {
  display: block;
  font-size: 14px;
  font-weight: 500;
  color: #334155;
  line-height: 1.45;
}

.creator-block {
  margin-bottom: 16px;
}

.creator-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.creator-avatar {
  flex-shrink: 0;
  box-shadow: 0 4px 14px rgba(15, 23, 42, 0.12);
}

.creator-name {
  font-size: 15px;
  font-weight: 600;
  color: #0f172a;
}

.time-row {
  padding-top: 4px;
}

.time-value {
  font-size: 14px;
  color: #334155;
  font-variant-numeric: tabular-nums;
}

.info-popover-actions {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 18px;
  padding-top: 16px;
  border-top: 1px solid rgba(15, 23, 42, 0.08);
}

.btn-edit {
  border-radius: 10px !important;
  height: 38px !important;
  font-weight: 600 !important;
}

.btn-del {
  border-radius: 10px !important;
  height: 38px !important;
  font-weight: 600 !important;
}
</style>

<style>
/* Popover 挂载在页面根节点，需非 scoped 样式 */
.app-chat-info-overlay .ant-popover-inner {
  padding: 0;
  border-radius: 16px !important;
  overflow: hidden;
  box-shadow:
    0 24px 48px -12px rgba(15, 23, 42, 0.22),
    0 0 0 1px rgba(15, 23, 42, 0.06);
}

.app-chat-info-overlay .ant-popover-inner-content {
  padding: 20px 20px 18px;
  background: linear-gradient(180deg, #ffffff 0%, #f8fafc 100%);
}
</style>
