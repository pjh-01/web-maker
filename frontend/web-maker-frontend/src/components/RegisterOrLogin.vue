<template>
  <div class="auth-wrap">
    <div class="auth-panel">
      <div class="auth-layout">
        <div class="auth-side">
          <div class="side-badge">AI · No Code</div>
          <h3 class="side-title">AI 零代码平台</h3>
          <p class="side-desc">
            快速搭建企业级应用，支持拖拽配置与 AI 生成模板，
            让产品从需求到上线，变得更轻盈、更高效。
          </p>

          <div class="side-image-wrap">
            <img
              class="side-image"
              src="https://picsum.photos/500/300?random=1"
              alt="AI零代码"
            />
          </div>

          <div class="side-footer">
            <span class="side-line"></span>
            <p class="side-note">立即注册，开启你的数字化工作流体验</p>
          </div>
        </div>

        <div class="auth-body">
          <div class="body-header">
            <h2 class="body-title">
              {{ activeKey === 'login' ? '欢迎回来' : '创建账号' }}
            </h2>
            <p class="body-subtitle">
              {{
                activeKey === 'login'
                  ? '登录后继续使用你的 AI 应用空间'
                  : '注册一个新账号，快速开始体验'
              }}
            </p>
          </div>

          <a-tabs v-model:activeKey="activeKey" class="auth-tabs" animated>
            <a-tab-pane key="login" tab="登录">
              <div class="form-panel">
                <a-form
                  :model="loginForm"
                  layout="vertical"
                  class="auth-form"
                  @submit.prevent="handleLogin"
                >
                  <a-form-item
                    label="账号"
                    name="userAccount"
                    :rules="[{ required: true, message: '请输入账号' }]"
                  >
                    <a-input
                      v-model:value="loginForm.userAccount"
                      size="large"
                      placeholder="请输入账号"
                    />
                  </a-form-item>

                  <a-form-item
                    label="密码"
                    name="userPassword"
                    :rules="[{ required: true, message: '请输入密码' }]"
                  >
                    <a-input-password
                      v-model:value="loginForm.userPassword"
                      size="large"
                      placeholder="请输入密码"
                    />
                  </a-form-item>

                  <div class="form-reserve-space"></div>

                  <a-form-item class="submit-item">
                    <a-button
                      type="primary"
                      block
                      size="large"
                      html-type="submit"
                      class="submit-btn"
                      :loading="loading"
                    >
                      登录
                    </a-button>
                  </a-form-item>
                </a-form>
              </div>
            </a-tab-pane>

            <a-tab-pane key="register" tab="注册">
              <div class="form-panel">
                <a-form
                  :model="registerForm"
                  layout="vertical"
                  class="auth-form"
                  @submit.prevent="handleRegister"
                >
                  <a-form-item
                    label="账号"
                    name="userAccount"
                    :rules="[{ required: true, message: '请输入账号' }]"
                  >
                    <a-input
                      v-model:value="registerForm.userAccount"
                      size="large"
                      placeholder="请输入账号"
                    />
                  </a-form-item>

                  <a-form-item
                    label="密码"
                    name="userPassword"
                    :rules="[{ required: true, message: '请输入密码' }]"
                  >
                    <a-input-password
                      v-model:value="registerForm.userPassword"
                      size="large"
                      placeholder="请输入密码"
                    />
                  </a-form-item>

                  <a-form-item
                    label="确认密码"
                    name="checkPassword"
                    :rules="[{ required: true, message: '请确认密码' }]"
                  >
                    <a-input-password
                      v-model:value="registerForm.checkPassword"
                      size="large"
                      placeholder="请再次输入密码"
                    />
                  </a-form-item>

                  <a-form-item class="submit-item">
                    <a-button
                      type="primary"
                      block
                      size="large"
                      html-type="submit"
                      class="submit-btn"
                      :loading="loading"
                    >
                      注册
                    </a-button>
                  </a-form-item>
                </a-form>
              </div>
            </a-tab-pane>
          </a-tabs>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { userLogin, userRegister } from '@/api/userController'
import { useLoginUserStore } from '@/stores/loginUser'

const emit = defineEmits<{
  (e: 'success'): void
}>()

const loginUserStore = useLoginUserStore()

const activeKey = ref('login')
const loading = ref(false)

const loginForm = ref({
  userAccount: '',
  userPassword: '',
})

const registerForm = ref({
  userAccount: '',
  userPassword: '',
  checkPassword: '',
})

async function handleLogin() {
  if (!loginForm.value.userAccount || !loginForm.value.userPassword) return
  loading.value = true
  try {
    const res = await userLogin({
      userAccount: loginForm.value.userAccount,
      userPassword: loginForm.value.userPassword,
    })
    if (res.data?.code === 0 && res.data.data) {
      loginUserStore.setLoginUser(res.data.data)
      emit('success')
    }
  } finally {
    loading.value = false
  }
}

async function handleRegister() {
  if (!registerForm.value.userAccount || !registerForm.value.userPassword) return
  if (registerForm.value.userPassword !== registerForm.value.checkPassword) return
  loading.value = true
  try {
    const res = await userRegister({
      userAccount: registerForm.value.userAccount,
      userPassword: registerForm.value.userPassword,
      checkPassword: registerForm.value.checkPassword,
    })
    if (res.data?.code === 0) {
      activeKey.value = 'login'
    }
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-wrap {
  width: 100%;
}

.auth-panel {
  width: 920px;
  max-width: 100%;
  margin: 0 auto;
  border-radius: 28px;
  overflow: hidden;
  background: rgba(255, 255, 255, 0.96);
}

.auth-layout {
  display: flex;
  min-height: 560px;
}

.auth-side {
  position: relative;
  flex: 1.05;
  padding: 48px 40px;
  background: linear-gradient(160deg, #eef4ff 0%, #e9f0ff 42%, #f7faff 100%);
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  overflow: hidden;
}

.auth-side::before {
  content: '';
  position: absolute;
  right: -60px;
  top: -60px;
  width: 220px;
  height: 220px;
  border-radius: 50%;
  background: rgba(78, 121, 255, 0.08);
}

.auth-side::after {
  content: '';
  position: absolute;
  left: -80px;
  bottom: -80px;
  width: 240px;
  height: 240px;
  border-radius: 50%;
  background: rgba(119, 158, 255, 0.08);
}

.side-badge {
  position: relative;
  z-index: 1;
  display: inline-flex;
  align-items: center;
  width: fit-content;
  padding: 6px 14px;
  border-radius: 999px;
  background: rgba(58, 99, 255, 0.08);
  color: #3d5afe;
  font-size: 12px;
  font-weight: 600;
  border: 1px solid rgba(61, 90, 254, 0.12);
}

.side-title {
  position: relative;
  z-index: 1;
  margin: 18px 0 14px;
  font-size: 34px;
  line-height: 1.2;
  font-weight: 700;
  color: #182433;
}

.side-desc {
  position: relative;
  z-index: 1;
  margin: 0 0 28px;
  color: #5f6f81;
  font-size: 15px;
  line-height: 1.9;
  max-width: 420px;
}

.side-image-wrap {
  position: relative;
  z-index: 1;
  padding: 10px;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.62);
  border: 1px solid rgba(255, 255, 255, 0.9);
  box-shadow:
    0 18px 40px rgba(74, 98, 140, 0.08),
    inset 0 1px 0 rgba(255, 255, 255, 0.7);
}

.side-image {
  display: block;
  width: 100%;
  border-radius: 16px;
  object-fit: cover;
  aspect-ratio: 5 / 3;
}

.side-footer {
  position: relative;
  z-index: 1;
  margin-top: 26px;
}

.side-line {
  display: block;
  width: 52px;
  height: 3px;
  margin-bottom: 12px;
  border-radius: 999px;
  background: linear-gradient(90deg, #6f8cff 0%, #a7b8ff 100%);
}

.side-note {
  margin: 0;
  color: #7a8797;
  font-size: 13px;
  line-height: 1.7;
}

.auth-body {
  flex: 0.95;
  padding: 48px 42px 40px;
  background: #ffffff;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.body-header {
  margin-bottom: 28px;
}

.body-title {
  margin: 0 0 10px;
  color: #182433;
  font-size: 28px;
  font-weight: 700;
}

.body-subtitle {
  margin: 0;
  color: #8a95a6;
  font-size: 14px;
  line-height: 1.7;
}

/* 关键修复 1：tabs 占满整行 */
.auth-tabs :deep(.ant-tabs-nav) {
  margin-bottom: 26px;
}

.auth-tabs :deep(.ant-tabs-nav::before) {
  border-bottom: none;
}

.auth-tabs :deep(.ant-tabs-nav-wrap) {
  width: 100%;
}

.auth-tabs :deep(.ant-tabs-nav-list) {
  width: 100%;
  display: flex;
  background: #f4f7fb;
  border-radius: 14px;
  padding: 6px;
  gap: 6px;
}

.auth-tabs :deep(.ant-tabs-tab) {
  flex: 1 1 0;
  margin: 0 !important;
  padding: 10px 0;
  justify-content: center;
  text-align: center;
  border-radius: 10px;
  color: #6f7d90;
  font-weight: 600;
  transition: all 0.25s ease;
}

.auth-tabs :deep(.ant-tabs-tab-btn) {
  width: 100%;
  text-align: center;
}

.auth-tabs :deep(.ant-tabs-tab-active) {
  background: #ffffff;
  box-shadow: 0 6px 18px rgba(31, 50, 81, 0.06);
}

.auth-tabs :deep(.ant-tabs-tab-active .ant-tabs-tab-btn) {
  color: #1f2d3d;
}

.auth-tabs :deep(.ant-tabs-ink-bar) {
  display: none;
}

/* 关键修复 2：登录/注册高度一致 */
.form-panel {
  min-height: 332px;
  display: flex;
  flex-direction: column;
}

.form-reserve-space {
  height: 86px;
  flex-shrink: 0;
}

.auth-form {
  flex: 1;
}

.auth-form :deep(.ant-form-item) {
  margin-bottom: 20px;
}

.auth-form :deep(.ant-form-item-label > label) {
  color: #344255;
  font-weight: 600;
  font-size: 14px;
}

/* 关键修复 3：输入框背景和边框完全贴合 */
.auth-form :deep(.ant-input),
.auth-form :deep(.ant-input-affix-wrapper) {
  height: 48px;
  border-radius: 14px;
  border: 1px solid #e5ebf3;
  background: #f9fbfd;
  box-shadow: none;
  transition: all 0.25s ease;
  box-sizing: border-box;
}

.auth-form :deep(.ant-input-affix-wrapper) {
  padding: 0 14px;
}

.auth-form :deep(.ant-input) {
  padding: 0 14px;
  line-height: 48px;
}

.auth-form :deep(.ant-input-password .ant-input) {
  height: 100%;
  padding: 0;
  line-height: normal;
  background: transparent;
  border: none !important;
  box-shadow: none !important;
}

.auth-form :deep(.ant-input:hover),
.auth-form :deep(.ant-input-affix-wrapper:hover) {
  border-color: #cfd9e8;
  background: #ffffff;
}

.auth-form :deep(.ant-input:focus),
.auth-form :deep(.ant-input-focused),
.auth-form :deep(.ant-input-affix-wrapper-focused),
.auth-form :deep(.ant-input-affix-wrapper:focus-within) {
  border-color: #89a7ff;
  background: #ffffff;
  box-shadow: 0 0 0 4px rgba(105, 140, 255, 0.12);
}

.auth-form :deep(.ant-input::placeholder) {
  color: #a6b0bf;
}

.submit-item {
  margin-top: 10px;
  margin-bottom: 0 !important;
}

.submit-btn {
  height: 48px;
  border: none;
  border-radius: 14px;
  font-size: 15px;
  font-weight: 600;
  background: linear-gradient(135deg, #5b7cff 0%, #7b92ff 100%);
  box-shadow: 0 12px 24px rgba(91, 124, 255, 0.28);
  transition: all 0.25s ease;
}

.submit-btn:hover,
.submit-btn:focus {
  transform: translateY(-1px);
  box-shadow: 0 16px 28px rgba(91, 124, 255, 0.34);
}

.submit-btn:active {
  transform: translateY(0);
}

@media (max-width: 900px) {
  .auth-layout {
    flex-direction: column;
    min-height: auto;
  }

  .auth-side,
  .auth-body {
    padding: 28px 22px;
  }

  .side-title {
    font-size: 28px;
  }

  .body-title {
    font-size: 24px;
  }

  .auth-panel {
    border-radius: 22px;
  }

  .form-panel {
    min-height: auto;
  }

  .form-reserve-space {
    display: none;
  }
}

@media (max-width: 576px) {
  .auth-tabs :deep(.ant-tabs-tab) {
    padding: 8px 0;
    font-size: 14px;
  }

  .auth-form :deep(.ant-input),
  .auth-form :deep(.ant-input-affix-wrapper),
  .submit-btn {
    height: 44px;
    border-radius: 12px;
  }

  .side-desc,
  .body-subtitle {
    font-size: 13px;
  }
}
</style>