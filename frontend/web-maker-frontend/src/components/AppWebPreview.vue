<script setup lang="ts">
import { watch, onMounted, onBeforeUnmount, ref } from 'vue'
import { tryInjectPreviewBridge, postEditModeToIframe, createPreviewSelectionListener } from '@/utils/previewVisualEditor'
import { isIframeContentServerErrorPage } from '@/utils/previewUrlHealth'
import type { PreviewSelectedPayload } from '@/utils/previewVisualEditor'

const props = withDefaults(
  defineProps<{
    url: string
    /** 为 true 时在预览内启用点选（需同源注入成功） */
    editMode?: boolean
  }>(),
  { editMode: false },
)

const emit = defineEmits<{
  (e: 'select', payload: PreviewSelectedPayload): void
  /** 是否成功向 iframe 注入桥接脚本（跨域时为 false） */
  (e: 'bridge-ready', ok: boolean): void
  /** 加载内容为 Spring 错误/404 等占位页时（同源可读 document 时） */
  (e: 'preview-broken'): void
}>()

const iframeRef = ref<HTMLIFrameElement | null>(null)
/** 同源注入是否成功（失败时勿向子页开启编辑） */
const bridgeInjectOk = ref(false)
let removeListener: (() => void) | null = null

function onIframeLoad() {
  const el = iframeRef.value
  if (!el) return
  if (isIframeContentServerErrorPage(el.contentDocument ?? null)) {
    emit('preview-broken')
    bridgeInjectOk.value = false
    emit('bridge-ready', false)
    return
  }
  const ok = tryInjectPreviewBridge(el)
  bridgeInjectOk.value = ok
  emit('bridge-ready', ok)
  postEditModeToIframe(el, !!props.editMode && ok)
}

watch(
  () => props.editMode,
  () => {
    postEditModeToIframe(iframeRef.value, !!props.editMode && bridgeInjectOk.value)
  },
)

onMounted(() => {
  removeListener = createPreviewSelectionListener((payload) => {
    emit('select', payload)
  })
})

onBeforeUnmount(() => {
  removeListener?.()
  removeListener = null
})
</script>

<template>
  <div class="preview-frame-root" :class="{ 'preview-frame-root--editing': editMode }">
    <iframe ref="iframeRef" :src="url" class="preview-iframe" title="生成页面预览" @load="onIframeLoad" />
  </div>
</template>

<style scoped>
.preview-frame-root {
  width: 100%;
  height: 100%;
  min-height: 0;
  flex: 1;
  display: flex;
  flex-direction: column;
  border-radius: inherit;
}
.preview-frame-root--editing {
  outline: 2px solid rgba(13, 148, 136, 0.35);
  outline-offset: 0;
  border-radius: 12px;
}
.preview-iframe {
  flex: 1;
  width: 100%;
  min-height: 0;
  border: none;
  border-radius: inherit;
}
</style>
