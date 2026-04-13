<script setup lang="ts">
import { computed, reactive, ref, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getAppVoById, updateApp, updateAppAdmin } from '@/api/appController'
import { useLoginUserStore } from '@/stores/loginUser'
import { message as antdMessage } from 'ant-design-vue'
import type { Rule } from 'ant-design-vue/es/form'
import { routeParamAsString } from '@/utils/routeParams'
import { hasValidDeployKey } from '@/config/deploy'
import { resolveAppCoverUrl } from '@/utils/userAvatarUrl'

const route = useRoute()
const router = useRouter()
const appId = routeParamAsString(route.params.id)
const loginUserStore = useLoginUserStore()
const loading = ref(false)
const pageLoading = ref(true)

const isAdmin = computed(() => loginUserStore.loginUser.userRole === 'admin')
const canEdit = ref(true)

const formState = reactive({
  appName: '',
  cover: '',
  initPrompt: '',
  codeGenType: '',
  deployKey: '' as string | undefined,
  priority: undefined as number | undefined,
})

/** 生成类型展示文案（与后端 CodeGenTypeEnum 一致） */
const codeGenLabel = computed(() => {
  const v = formState.codeGenType?.trim() || ''
  const map: Record<string, string> = {
    html: '原生 HTML 模式',
    multi_file: '原生多文件模式',
    vue_project: 'Vue 工程模式',
  }
  return map[v] || v || '—'
})

const deployKeyDisplay = computed(() => {
  if (hasValidDeployKey(formState.deployKey)) return formState.deployKey
  return ''
})

/** 封面：http(s) 外链；或子路径如 `0a646b2a/07450_compressed.jpg`（前端拼 `screen_shot/`） */
const coverPreviewUrl = computed(() => resolveAppCoverUrl(formState.cover))

const rules: Record<string, Rule[]> = {
  appName: [{ required: true, message: '请输入应用名称', trigger: 'blur' }],
}

onMounted(async () => {
  if (!appId) {
    pageLoading.value = false
    return
  }
  const res = await getAppVoById({ id: appId })
  pageLoading.value = false
  if (res.data.code !== 0 || !res.data.data) {
    antdMessage.error(res.data.message || '加载失败')
    return
  }
  const vo = res.data.data
  const loginUserId = loginUserStore.loginUser.id
  const ownerId = vo.userId
  const allowed =
    isAdmin.value ||
    (loginUserId != null && ownerId != null && String(loginUserId) === String(ownerId))
  if (!allowed) {
    canEdit.value = false
    antdMessage.error('无权限编辑该应用')
    router.back()
    return
  }
  formState.appName = vo.appName || ''
  formState.cover = vo.cover || ''
  formState.initPrompt = vo.initPrompt || ''
  formState.codeGenType = vo.codeGenType || ''
  formState.deployKey = vo.deployKey
  formState.priority = vo.priority
})

async function handleSubmit() {
  if (!appId || !canEdit.value) return
  const name = formState.appName?.trim()
  if (!name) {
    antdMessage.warning('请填写应用名称')
    return
  }
  loading.value = true
  try {
    if (isAdmin.value) {
      const res = await updateAppAdmin({
        id: appId,
        appName: name,
        cover: formState.cover,
        priority: formState.priority,
        initPrompt: formState.initPrompt,
      })
      if (res.data.code !== 0) {
        antdMessage.error(res.data.message || '保存失败')
        return
      }
    } else {
      const res = await updateApp({
        id: appId,
        appName: name,
        cover: formState.cover,
        initPrompt: formState.initPrompt,
      })
      if (res.data.code !== 0) {
        antdMessage.error(res.data.message || '保存失败')
        return
      }
    }
    antdMessage.success('保存成功')
    router.back()
  } finally {
    loading.value = false
  }
}

/** 封面图加载失败时隐藏预览 */
const coverImgBroken = ref(false)
watch(
  () => formState.cover,
  () => {
    coverImgBroken.value = false
  }
)
</script>

<template>
  <div class="app-edit-page">
    <a-spin :spinning="pageLoading" size="large">
      <div class="edit-shell">
        <header class="edit-header">
          <p class="edit-eyebrow">应用设置</p>
          <h1 class="edit-title">编辑应用</h1>
          <p class="edit-desc">完善名称、封面与初始提示词；生成类型与部署密钥由系统管理，不可修改。</p>
        </header>

        <a-form
          class="edit-form"
          layout="vertical"
          :model="formState"
          :rules="rules"
          @finish="handleSubmit"
        >
          <a-form-item label="应用名称" name="appName" required>
            <a-input
              v-model:value="formState.appName"
              size="large"
              placeholder="给你的应用起个名字"
              :maxlength="64"
              show-count
            />
          </a-form-item>

          <a-form-item label="应用封面">
            <template #extra>
              <span class="field-extra">填写子路径（如 0a646b2a/07450_compressed.jpg）或图片 URL；展示时会请求 screen_shot/ 下静态文件</span>
            </template>
            <a-input
              v-model:value="formState.cover"
              size="large"
              placeholder="如 0a646b2a/07450_compressed.jpg 或 https://..."
            />
            <div v-if="coverPreviewUrl && !coverImgBroken" class="cover-preview">
              <img :src="coverPreviewUrl" alt="封面预览" @error="coverImgBroken = true" />
            </div>
          </a-form-item>

          <a-form-item label="初始提示词">
            <a-textarea
              v-model:value="formState.initPrompt"
              :rows="5"
              placeholder="创建应用时使用的初始需求描述，可随时调整"
              show-count
              :maxlength="4000"
            />
          </a-form-item>

          <a-form-item label="生成类型">
            <a-input :value="codeGenLabel" size="large" disabled class="readonly-input" />
          </a-form-item>

          <a-form-item label="部署密钥">
            <a-input
              :value="deployKeyDisplay || '无密钥'"
              size="large"
              disabled
              class="readonly-input deploy-key-field"
            />
          </a-form-item>

          <a-form-item v-if="isAdmin" label="优先级（管理员）">
            <a-input-number
              v-model:value="formState.priority"
              :min="0"
              :max="99"
              size="large"
              class="priority-input"
            />
          </a-form-item>

          <a-form-item class="submit-item">
            <a-button type="primary" html-type="submit" size="large" block :loading="loading" class="submit-btn">
              保存修改
            </a-button>
          </a-form-item>
        </a-form>
      </div>
    </a-spin>
  </div>
</template>

<style scoped>
.app-edit-page {
  font-family: 'Plus Jakarta Sans', 'Noto Sans SC', system-ui, sans-serif;
  min-height: calc(100vh - 70px);
  padding: 0 0 48px;
  background:
    radial-gradient(900px 420px at 8% -10%, rgba(13, 148, 136, 0.12), transparent 55%),
    radial-gradient(700px 360px at 96% 0%, rgba(99, 102, 241, 0.08), transparent 45%),
    linear-gradient(165deg, #f3f6fb 0%, #e8edf5 100%);
}

.edit-shell {
  max-width: 640px;
  margin: 0 auto;
  padding: 36px 40px 40px;
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.82);
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);
  border: 1px solid rgba(15, 23, 42, 0.06);
  box-shadow:
    0 1px 0 rgba(255, 255, 255, 0.95) inset,
    0 28px 56px -28px rgba(15, 23, 42, 0.2);
}

.edit-header {
  margin-bottom: 28px;
  padding-bottom: 22px;
  border-bottom: 1px solid rgba(15, 23, 42, 0.07);
}

.edit-eyebrow {
  margin: 0 0 8px;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: #0d9488;
}

.edit-title {
  margin: 0 0 10px;
  font-size: 1.65rem;
  font-weight: 700;
  letter-spacing: -0.02em;
  color: #0f172a;
}

.edit-desc {
  margin: 0;
  font-size: 14px;
  line-height: 1.65;
  color: #64748b;
}

.edit-form :deep(.ant-form-item-label > label) {
  font-weight: 600;
  color: #334155;
  font-size: 14px;
}

.field-extra {
  font-size: 12px;
  color: #94a3b8;
  font-weight: 400;
}

.cover-preview {
  margin-top: 12px;
  border-radius: 16px;
  overflow: hidden;
  border: 1px solid rgba(15, 23, 42, 0.08);
  background: #f8fafc;
  max-height: 200px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.cover-preview img {
  width: 100%;
  max-height: 200px;
  object-fit: cover;
  display: block;
}

.edit-form :deep(.ant-input),
.edit-form :deep(.ant-input-number-input),
.edit-form :deep(textarea.ant-input) {
  border-radius: 12px !important;
}

.readonly-input :deep(.ant-input[disabled]) {
  color: #475569 !important;
  background: #f1f5f9 !important;
  border-color: rgba(15, 23, 42, 0.08) !important;
  cursor: not-allowed;
}

.deploy-key-field :deep(.ant-input[disabled]) {
  font-family: ui-monospace, 'Cascadia Code', monospace;
  letter-spacing: 0.02em;
}

.priority-input {
  width: 100%;
}

.priority-input :deep(.ant-input-number-input) {
  border-radius: 12px !important;
}

.submit-item {
  margin-bottom: 0;
  margin-top: 8px;
}

.submit-btn {
  height: 46px !important;
  font-weight: 600 !important;
  border-radius: 14px !important;
  background: linear-gradient(135deg, #0d9488 0%, #0f766e 100%) !important;
  border: none !important;
  box-shadow: 0 10px 24px -10px rgba(13, 148, 136, 0.55);
}

.submit-btn:hover {
  filter: brightness(1.05);
}
</style>
