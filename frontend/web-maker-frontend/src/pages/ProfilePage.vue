<script setup lang="ts">
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { message as antdMessage } from 'ant-design-vue'
import type { UploadProps } from 'ant-design-vue'
import { updateUserProfile } from '@/api/userController'
import { useLoginUserStore } from '@/stores/loginUser'
import { resolveUserAvatarUrl } from '@/utils/userAvatarUrl'

const loginUserStore = useLoginUserStore()

const loading = ref(false)
const submitting = ref(false)

const form = ref({
  userName: '',
  userProfile: '',
})

/** 新选择的头像文件（未选则不上传） */
const avatarFile = ref<File | null>(null)
/** 本地预览地址，需释放 */
const previewObjectUrl = ref<string | null>(null)

const displayAvatar = computed(() => {
  if (previewObjectUrl.value) return previewObjectUrl.value
  return resolveUserAvatarUrl(loginUserStore.loginUser.userAvatar)
})

async function loadUser() {
  loading.value = true
  try {
    await loginUserStore.fetchLoginUser()
    const u = loginUserStore.loginUser
    form.value.userName = u.userName === '未登录' ? '' : u.userName || ''
    form.value.userProfile = u.userProfile || ''
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void loadUser()
})

onBeforeUnmount(() => {
  if (previewObjectUrl.value) {
    URL.revokeObjectURL(previewObjectUrl.value)
    previewObjectUrl.value = null
  }
})

const beforeUpload: UploadProps['beforeUpload'] = (file) => {
  const okType =
    file.type === 'image/jpeg' || file.type === 'image/png' || file.type === 'image/webp' || file.type === 'image/gif'
  if (!okType) {
    antdMessage.error('请上传 JPG、PNG、WebP 或 GIF 图片')
    return false
  }
  const max = 5 * 1024 * 1024
  if (file.size > max) {
    antdMessage.error('图片大小不能超过 5MB')
    return false
  }
  if (previewObjectUrl.value) {
    URL.revokeObjectURL(previewObjectUrl.value)
  }
  previewObjectUrl.value = URL.createObjectURL(file)
  avatarFile.value = file
  return false
}

async function handleSubmit() {
  const name = form.value.userName?.trim()
  if (!name) {
    antdMessage.warning('请输入用户名')
    return
  }
  submitting.value = true
  try {
    const body = {
      userName: name,
      userProfile: form.value.userProfile?.trim() ?? '',
    }
    const res = await updateUserProfile({}, body as Record<string, string>, avatarFile.value ?? undefined)
    const payload = res.data as API.BaseResponseBoolean
    if (payload.code === 0) {
      antdMessage.success('保存成功')
      avatarFile.value = null
      if (previewObjectUrl.value) {
        URL.revokeObjectURL(previewObjectUrl.value)
        previewObjectUrl.value = null
      }
      await loginUserStore.fetchLoginUser()
    } else {
      antdMessage.error(payload.message || '保存失败')
    }
  } catch (e) {
    console.error(e)
    antdMessage.error('保存失败')
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="profile-page">
    <a-card title="编辑资料" class="profile-card" :loading="loading">
      <a-form layout="vertical" class="profile-form" :model="form" @finish="handleSubmit">
        <a-form-item label="头像">
          <div class="avatar-row">
            <a-upload name="avatar" :show-upload-list="false" :before-upload="beforeUpload" accept="image/*">
              <div class="avatar-trigger">
                <a-avatar :size="96" :src="displayAvatar || undefined" class="avatar-preview">
                  {{ (form.userName || loginUserStore.loginUser.userName || '?').slice(0, 1) }}
                </a-avatar>
                <span class="avatar-hint">点击更换头像</span>
              </div>
            </a-upload>
            <p class="avatar-tip">支持 JPG / PNG / WebP / GIF，最大 5MB；不选择文件则保留原头像</p>
          </div>
        </a-form-item>

        <a-form-item label="用户名" name="userName" :rules="[{ required: true, message: '请输入用户名' }]">
          <a-input v-model:value="form.userName" allow-clear placeholder="展示名称" maxlength="32" show-count />
        </a-form-item>

        <a-form-item label="个人简介" name="userProfile">
          <a-textarea
            v-model:value="form.userProfile"
            :rows="5"
            allow-clear
            placeholder="介绍一下自己（选填）"
            :maxlength="500"
            show-count
          />
        </a-form-item>

        <a-form-item>
          <a-button type="primary" html-type="submit" :loading="submitting" size="large">保存</a-button>
        </a-form-item>
      </a-form>
    </a-card>
  </div>
</template>

<style scoped>
.profile-page {
  min-height: calc(100vh - 70px);
  padding: 0 16px 48px;
  background: #f5f7fa;
}

.profile-card {
  max-width: 560px;
  margin: 0 auto;
  border-radius: 12px;
}

.profile-form :deep(.ant-form-item-label > label) {
  font-weight: 500;
}

.avatar-row {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.avatar-trigger {
  display: inline-flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  cursor: pointer;
}

.avatar-preview {
  border: 1px solid #e5e6eb;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.avatar-hint {
  font-size: 13px;
  color: #165dff;
}

.avatar-tip {
  margin: 0;
  font-size: 12px;
  color: #86909c;
  line-height: 1.5;
}
</style>
