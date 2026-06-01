<script setup lang="ts">
import { computed, ref, onBeforeUnmount, nextTick, watch } from 'vue'
import { message as antdMessage } from 'ant-design-vue'
import { RobotOutlined } from '@ant-design/icons-vue'
import { API_BASE_URL } from '@/config/apiBase'
import { listChatHistoryVoByCursor } from '@/api/chatHistoryController'
import ChatMarkdown from '@/components/ChatMarkdown.vue'
import { useLoginUserStore } from '@/stores/loginUser'
import { resolveUserAvatarUrl } from '@/utils/userAvatarUrl'
import {
  formatSelectedForPrompt,
  type PreviewSelectedPayload,
  summarizeSelectionForAlert,
  summarizeSelectionForBubble,
} from '@/utils/previewVisualEditor'

const loginUserStore = useLoginUserStore()

/** 当前用户头像/昵称（新发送的消息与流式过程使用） */
const loginAvatar = computed(() => loginUserStore.loginUser.userAvatar)
const loginName = computed(() => loginUserStore.loginUser.userName || '')

/** 单条对话（历史带 id，本地流式可无 id；user 消息可带 UserVO 头像） */
type ChatMessageItem = {
  id?: string
  role: 'user' | 'ai'
  content: string
  /** 用户消息头像链接，来自 UserVO.userAvatar */
  userAvatar?: string
  /** 用于头像缺省时的首字 */
  userName?: string
  /** 仅本地发送时：预览选区一行摘要，用于气泡展示（接口历史无此字段） */
  previewContextLine?: string
}

const props = withDefaults(
  defineProps<{
    appId: string
    canSend?: boolean
    /** 可拉取历史：应用所有者或管理员 */
    canLoadHistory?: boolean
    /** 应用初始提示词，仅在本人、无历史时用于自动首条对话 */
    initPrompt?: string
    /** 可视化编辑选中的预览元素，发送时拼入提示词 */
    previewSelection?: PreviewSelectedPayload | null
  }>(),
  { canSend: true, canLoadHistory: false, initPrompt: '', previewSelection: null },
)

const emit = defineEmits<{
  (e: 'streamStart'): void
  (e: 'streamDone', payload: { userMessage: string; aiMessage: string }): void
  (e: 'streamError', payload: { userMessage: string; error: unknown }): void
  /** 首屏游标结果可推断「对话记录总条数≥2」时，父级解锁右侧预览（不区分 user/ai） */
  (e: 'historyMeta', payload: { totalKnownAtLeast2: boolean }): void
  /** 用户关闭 Alert 或需清空选中 */
  (e: 'clear-preview-selection'): void
  /** 已带选中上下文发送，父级应退出编辑模式并清空选中 */
  (e: 'preview-send-reset'): void
}>()

const messages = ref<ChatMessageItem[]>([])
const input = ref('')
const loading = ref(false)
const loadingOlder = ref(false)
const hasMoreHistory = ref(false)
/** 下一页更早记录的游标（对应后端 nextCursor，即当前批次中最早一条的 createTime） */
const olderCursor = ref<string | null>(null)
const historyReady = ref(false)
const autoInitStarted = ref(false)
/** 首屏正在拉取 /chatHistory/list/page/vo */
const initialHistoryLoading = ref(false)

const messageContainerRef = ref<HTMLDivElement | null>(null)
let currentEventSource: EventSource | null = null

function closeCurrentStream() {
  if (currentEventSource) {
    currentEventSource.close()
    currentEventSource = null
  }
}

async function scrollToBottom() {
  await nextTick()
  const el = messageContainerRef.value
  if (!el) return
  el.scrollTop = el.scrollHeight
  requestAnimationFrame(() => {
    el.scrollTop = el.scrollHeight
  })
}

function buildSseUrl(userMessage: string) {
  const base = API_BASE_URL.endsWith('/') ? API_BASE_URL : `${API_BASE_URL}/`
  const resolvedBase = /^https?:\/\//i.test(base)
    ? base
    : new URL(base, window.location.origin).toString()
  const url = new URL('app/chat', resolvedBase)
  url.searchParams.set('appId', String(props.appId))
  url.searchParams.set('userMessage', userMessage)
  return url.toString()
}

function voToMsg(vo: API.ChatHistoryVO): ChatMessageItem {
  const mt = (vo.messageType || '').toLowerCase()
  const role: 'user' | 'ai' = mt === 'user' ? 'user' : 'ai'
  const u = vo.user
  return {
    id: vo.id != null ? String(vo.id) : undefined,
    role,
    content: vo.message || '',
    userAvatar: u?.userAvatar,
    userName: u?.userName,
  }
}

/** 根据首屏游标页推断：数据库中对话总条数是否≥2（不区分类型） */
function inferTotalAtLeastTwo(recordsLen: number, hasMore: boolean) {
  return recordsLen >= 2 || hasMore === true
}

/** 总条数是否<2：仅当 0 条，或 1 条且没有更早记录 */
function inferTotalUnderTwo(recordsLen: number, hasMore: boolean) {
  return recordsLen === 0 || (recordsLen === 1 && !hasMore)
}

/** 将游标格式化为后端 @JsonFormat 期望的字符串 */
function formatBeforeCreateTime(cursor: unknown): string | undefined {
  if (cursor == null) return undefined
  if (typeof cursor === 'string') return cursor
  if (Array.isArray(cursor) && cursor.length >= 6) {
    const [y, mo, d, h, mi, s] = cursor as number[]
    const pad = (n: number) => String(n).padStart(2, '0')
    return `${y}-${pad(mo)}-${pad(d)} ${pad(h)}:${pad(mi)}:${pad(s)}`
  }
  return String(cursor)
}

function emitHistoryMeta(totalKnownAtLeast2: boolean) {
  emit('historyMeta', { totalKnownAtLeast2 })
}

/** 仅在「可判定总条数<2」且本人无历史消息时，用 initPrompt 自动触发 /app/chat */
function tryAutoInitFromPrompt() {
  if (autoInitStarted.value) return
  if (!historyReady.value) return
  if (!props.canSend) return
  if (messages.value.length > 0) return
  const p = props.initPrompt?.trim()
  if (!p) return
  autoInitStarted.value = true
  messages.value.push({
    role: 'user',
    content: p,
    userAvatar: loginAvatar.value,
    userName: loginName.value,
  })
  void nextTick(() => {
    void scrollToBottom()
    startStream(p)
  })
}

watch(
  () => props.initPrompt,
  () => {
    tryAutoInitFromPrompt()
  },
)

async function loadInitialHistory() {
  if (!props.appId) {
    historyReady.value = true
    emitHistoryMeta(false)
    tryAutoInitFromPrompt()
    return
  }
  // 无权限查看历史：不请求接口，由父级保证此时一般为访客
  if (!props.canLoadHistory) {
    historyReady.value = true
    emitHistoryMeta(false)
    tryAutoInitFromPrompt()
    return
  }
  initialHistoryLoading.value = true
  try {
    const res = await listChatHistoryVoByCursor({
      appId: props.appId,
      pageSize: 10,
    })
    if (res.data.code !== 0) {
      antdMessage.error(res.data.message || '加载对话历史失败')
      historyReady.value = true
      emitHistoryMeta(false)
      return
    }
    const data = res.data.data
    const records = data?.records ?? []
    const hasMore = data?.hasMore ?? false
    messages.value = records.map(voToMsg)
    hasMoreHistory.value = hasMore
    olderCursor.value = formatBeforeCreateTime(data?.nextCursor) ?? null
    historyReady.value = true

    const atLeast2 = inferTotalAtLeastTwo(records.length, hasMore)
    emitHistoryMeta(atLeast2)

    await scrollToBottom()
    // ≥2 条：不自动触发 /app/chat；<2 条：本人用 initPrompt 自动首条
    if (inferTotalUnderTwo(records.length, hasMore)) {
      tryAutoInitFromPrompt()
    }
  } catch (e) {
    console.error(e)
    antdMessage.error('加载对话历史失败')
    historyReady.value = true
    emitHistoryMeta(false)
  } finally {
    initialHistoryLoading.value = false
  }
}

/** 上滑接近顶部时加载更早一页（与微信类似） */
function onMessagesScroll(e: Event) {
  const el = e.target as HTMLDivElement
  // 内容不足以产生滚动条时不触发，避免首屏 scrollTop=0 误加载
  if (el.scrollHeight <= el.clientHeight + 1) return
  if (el.scrollTop > 72) return
  if (!hasMoreHistory.value || loadingOlder.value || !olderCursor.value) return
  void loadOlderMessages()
}

async function loadOlderMessages() {
  if (!props.appId || !props.canLoadHistory) return
  if (!olderCursor.value || loadingOlder.value || !hasMoreHistory.value) return
  const el = messageContainerRef.value
  const prevScrollHeight = el?.scrollHeight ?? 0
  loadingOlder.value = true
  try {
    const res = await listChatHistoryVoByCursor({
      appId: props.appId,
      pageSize: 10,
      beforeCreateTime: olderCursor.value,
    })
    if (res.data.code !== 0) {
      antdMessage.error(res.data.message || '加载更多失败')
      return
    }
    const data = res.data.data
    const records = data?.records ?? []
    const older = records.map(voToMsg)
    messages.value = [...older, ...messages.value]
    hasMoreHistory.value = data?.hasMore ?? false
    olderCursor.value = formatBeforeCreateTime(data?.nextCursor) ?? null
    await nextTick()
    if (el) {
      el.scrollTop = el.scrollHeight - prevScrollHeight
    }
  } catch (e) {
    console.error(e)
    antdMessage.error('加载更多失败')
  } finally {
    loadingOlder.value = false
  }
}

watch(
  () => props.appId,
  (newId, oldId) => {
    if (!newId) return
    if (oldId !== undefined && newId === oldId) return
    messages.value = []
    hasMoreHistory.value = false
    olderCursor.value = null
    historyReady.value = false
    autoInitStarted.value = false
    initialHistoryLoading.value = false
    closeCurrentStream()
    loading.value = false
    void loadInitialHistory()
  },
  { immediate: true },
)

/**
 * @param backendMessage 发给 SSE/后端的完整文本（可含选中元素上下文）
 * @param displayUserMessage 展示在 streamDone/错误里的人类可读用户句（气泡内仍为用户原文）
 */
function startStream(backendMessage: string, displayUserMessage?: string) {
  if (!props.canSend) return
  const displayTag = displayUserMessage ?? backendMessage
  closeCurrentStream()
  loading.value = true
  emit('streamStart')

  let aiMsg = ''
  const sseUrl = buildSseUrl(backendMessage)

  const es = new EventSource(sseUrl, { withCredentials: true } as any)
  currentEventSource = es

  let finishedByDoneEvent = false

  const finishOk = () => {
    if (finishedByDoneEvent) return
    finishedByDoneEvent = true
    loading.value = false
    emit('streamDone', { userMessage: displayTag, aiMessage: aiMsg })
    void scrollToBottom()
  }

  const ensureAiMessage = () => {
    if (messages.value[messages.value.length - 1]?.role === 'ai') return
    messages.value.push({ role: 'ai', content: '', userName: 'AI' })
  }

  function appendFromSseData(raw: string) {
    if (raw === '' || raw === '[DONE]') {
      if (raw === '[DONE]') {
        es.close()
        if (currentEventSource === es) currentEventSource = null
        finishOk()
      }
      return
    }
    let piece = raw
    try {
      const parsed = JSON.parse(raw) as { d?: string }
      piece = parsed.d ?? ''
    } catch {
      // 非 JSON 时按纯文本追加
    }
    aiMsg += piece
    ensureAiMessage()
    messages.value[messages.value.length - 1].content = aiMsg
    void scrollToBottom()
  }

  es.onmessage = (event: MessageEvent) => {
    const chunk = typeof event.data === 'string' ? event.data : ''
    appendFromSseData(chunk)
  }

  es.addEventListener('done', () => {
    es.close()
    if (currentEventSource === es) currentEventSource = null
    finishOk()
  })

  es.onerror = (err) => {
    if (finishedByDoneEvent) return
    const isClosed = es.readyState === EventSource.CLOSED
    es.close()
    if (currentEventSource === es) currentEventSource = null

    loading.value = false
    if (isClosed) {
      emit('streamDone', { userMessage: displayTag, aiMessage: aiMsg })
    } else {
      antdMessage.error('对话连接异常，请稍后重试')
      emit('streamError', { userMessage: displayTag, error: err })
    }
    void scrollToBottom()
  }
}

const sendMessage = async () => {
  if (!props.canSend) return
  const userMessage = input.value?.trim()
  if (!userMessage) return
  const hadSelection = !!props.previewSelection
  let backendMessage = userMessage
  if (hadSelection) {
    backendMessage = `${formatSelectedForPrompt(props.previewSelection!)}\n\n【用户说明】\n${userMessage}`
  }
  const previewLine = hadSelection ? summarizeSelectionForBubble(props.previewSelection!) : undefined
  messages.value.push({
    role: 'user',
    content: userMessage,
    previewContextLine: previewLine,
    userAvatar: loginAvatar.value,
    userName: loginName.value,
  })
  input.value = ''
  if (hadSelection) {
    emit('preview-send-reset')
  }
  await scrollToBottom()
  startStream(backendMessage, userMessage)
}

/** 回车发送；Shift+Enter 换行 */
function onInputKeydown(e: KeyboardEvent) {
  if (!props.canSend || loading.value) return
  if (e.key !== 'Enter') return
  if (e.shiftKey) return
  e.preventDefault()
  void sendMessage()
}

function msgKey(msg: ChatMessageItem, idx: number) {
  if (msg.id != null) return `h-${msg.id}`
  return `l-${idx}-${msg.role}-${msg.content.slice(0, 12)}`
}

onBeforeUnmount(() => {
  closeCurrentStream()
})
</script>

<template>
  <div class="chat-panel">
    <div ref="messageContainerRef" class="messages" @scroll.passive="onMessagesScroll">
      <div v-if="initialHistoryLoading && messages.length === 0" class="history-initial-wrap">
        <a-spin size="large" tip="加载对话历史…" />
      </div>
      <template v-else>
        <div v-if="loadingOlder && canLoadHistory" class="load-more-hint">加载更早的消息…</div>
        <div v-else-if="hasMoreHistory && canLoadHistory" class="load-more-hint load-more-hint--muted">
          上滑可加载更早消息
        </div>
        <div v-for="(msg, idx) in messages" :key="msgKey(msg, idx)" :class="['msg-row', msg.role]">
          <a-avatar v-if="msg.role === 'ai'" class="msg-avatar msg-avatar--ai" :size="36">
            <template #icon>
              <RobotOutlined />
            </template>
          </a-avatar>
          <div class="msg-bubble">
            <div v-if="msg.role === 'user'" class="user-bubble-body">
              <div v-if="msg.previewContextLine" class="user-preview-block">
                <span class="user-preview-label">选区</span>
                <p class="user-preview-line">{{ msg.previewContextLine }}</p>
              </div>
              <span class="user-plain">{{ msg.content }}</span>
            </div>
            <ChatMarkdown v-else :content="msg.content" />
          </div>
          <a-avatar
            v-if="msg.role === 'user'"
            class="msg-avatar msg-avatar--user"
            :size="36"
            :src="resolveUserAvatarUrl(msg.userAvatar) || undefined"
          >
            {{ (msg.userName || '?').slice(0, 1) }}
          </a-avatar>
        </div>
      </template>
    </div>
    <div class="input-bar">
      <a-alert
        v-if="canSend && previewSelection"
        type="info"
        show-icon
        closable
        class="preview-selection-alert"
        @close="emit('clear-preview-selection')"
      >
        <template #message>已选预览元素</template>
        <template #description>
          <span class="preview-selection-desc">{{ summarizeSelectionForAlert(previewSelection) }}</span>
        </template>
      </a-alert>
      <a-tooltip v-if="!canSend" title="无法在别人的作品下对话哦~">
        <span class="input-tooltip-wrap">
          <a-textarea
            v-model:value="input"
            disabled
            :auto-size="{ minRows: 3, maxRows: 6 }"
            placeholder="有想法，就落地"
            class="chat-textarea"
          />
        </span>
      </a-tooltip>
      <a-textarea
        v-else
        v-model:value="input"
        :disabled="loading"
        :auto-size="{ minRows: 3, maxRows: 8 }"
        placeholder="有想法，就落地"
        class="chat-textarea"
        @keydown="onInputKeydown"
      />
    </div>
  </div>
</template>

<style scoped>
.chat-panel {
  height: 100%;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: #fafbfc;
}
.history-initial-wrap {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 200px;
}
.load-more-hint {
  text-align: center;
  font-size: 12px;
  color: #0d9488;
  padding: 6px 0 10px;
  flex-shrink: 0;
}
.load-more-hint--muted {
  color: #94a3b8;
}
.messages {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  overflow-x: hidden;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 14px;
  -webkit-overflow-scrolling: touch;
  overscroll-behavior: contain;
}
.msg-row {
  display: flex;
  width: 100%;
  align-items: flex-end;
  gap: 8px;
}
.msg-row.user {
  justify-content: flex-end;
  flex-direction: row;
}
.msg-row.ai {
  justify-content: flex-start;
  align-items: flex-start;
  flex-direction: row;
}
.msg-avatar {
  flex-shrink: 0;
}
.msg-avatar--ai {
  background: linear-gradient(135deg, #0d9488 0%, #0f766e 100%) !important;
  color: #fff;
}
.msg-avatar--user {
  background: #e8f3ff;
  color: #1d2129;
}
.msg-bubble {
  max-width: 100%;
  min-width: 0;
}
.msg-row.user .msg-bubble {
  max-width: min(88%, calc(100% - 44px));
  padding: 10px 14px;
  background: #e8f3ff;
  border-radius: 12px 12px 4px 12px;
  border: 1px solid #d6e8ff;
}
.msg-row.ai .msg-bubble {
  width: 100%;
  padding: 12px 14px;
  background: #fff;
  border-radius: 12px 12px 12px 4px;
  border: 1px solid #e8e8e8;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.04);
}
.user-bubble-body {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-width: 0;
  width: 100%;
}
.user-preview-block {
  padding: 8px 10px;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.75);
  border: 1px dashed rgba(13, 148, 136, 0.35);
}
.user-preview-label {
  display: block;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.06em;
  color: #0d9488;
  margin-bottom: 4px;
}
.user-preview-line {
  margin: 0;
  font-size: 12px;
  line-height: 1.45;
  color: #475569;
  word-break: break-word;
}
.user-plain {
  white-space: pre-wrap;
  word-break: break-word;
  font-size: 14px;
  line-height: 1.6;
  color: #1d2129;
}
.preview-selection-alert {
  margin-bottom: 10px;
  border-radius: 10px !important;
}
.preview-selection-desc {
  font-size: 13px;
  line-height: 1.5;
  word-break: break-word;
}
.input-bar {
  flex-shrink: 0;
  padding: 14px 16px 12px;
  border-top: 1px solid #eee;
  background: #fff;
}
.input-tooltip-wrap {
  display: block;
  width: 100%;
}
.chat-textarea {
  width: 100%;
  border-radius: 16px !important;
  padding: 12px 16px !important;
  font-size: 14px;
  line-height: 1.65;
  resize: none !important;
  border: 1px solid rgba(15, 23, 42, 0.1) !important;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.06);
  transition:
    border-color 0.2s,
    box-shadow 0.2s;
}
.chat-textarea:hover:not(:disabled) {
  border-color: rgba(13, 148, 136, 0.35) !important;
}
.chat-textarea:focus {
  border-color: #0d9488 !important;
  box-shadow: 0 0 0 3px rgba(13, 148, 136, 0.15) !important;
}
.chat-textarea:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}
</style>
