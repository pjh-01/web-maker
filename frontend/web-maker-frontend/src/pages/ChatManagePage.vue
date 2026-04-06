<script setup lang="ts">
import { computed, ref, onMounted } from 'vue'
import { message as antdMessage } from 'ant-design-vue'
import { listChatHistoryVoByPageAdmin } from '@/api/chatHistoryController'
import { useRouter } from 'vue-router'
import { useLoginUserStore } from '@/stores/loginUser'

const records = ref<API.ChatHistoryVO[]>([])
const loading = ref(false)
const pagination = ref({ current: 1, pageSize: 20, total: 0 })
const router = useRouter()
const loginUserStore = useLoginUserStore()
const isAdmin = computed(() => loginUserStore.loginUser.userRole === 'admin')

const queryForm = ref<{
  appId?: string
  userId?: string
  message?: string
  messageType?: string
}>({
  appId: undefined,
  message: '',
  messageType: undefined,
  userId: undefined,
})

const fetchChatList = async () => {
  loading.value = true
  const q = queryForm.value
  const uid = q.userId?.trim()
  const res = await listChatHistoryVoByPageAdmin({
    pageNum: pagination.value.current,
    pageSize: pagination.value.pageSize,
    appId: q.appId?.trim() || undefined,
    message: q.message?.trim() || undefined,
    messageType: q.messageType?.trim() || undefined,
    userId: uid || undefined,
  })
  loading.value = false
  if (res.data.code === 0 && res.data.data) {
    records.value = res.data.data.records || []
    pagination.value.total = res.data.data.totalRow || 0
  }
}

onMounted(async () => {
  await loginUserStore.fetchLoginUser().catch(() => {})
  if (!isAdmin.value) {
    antdMessage.error('仅管理员可进入该页面')
    router.push('/')
    return
  }
  fetchChatList()
})

const handleSearch = () => {
  pagination.value.current = 1
  fetchChatList()
}

const handleReset = () => {
  queryForm.value = { appId: undefined, message: '', messageType: undefined, userId: undefined }
  pagination.value.current = 1
  fetchChatList()
}

const goAppChat = (appId?: string | number) => {
  if (appId == null || appId === '') return
  router.push(`/app/${String(appId)}`)
}
</script>

<template>
  <div class="chat-manage">
    <h2>对话管理</h2>
    <a-card class="query-card">
      <a-form layout="inline">
        <a-form-item label="应用 ID">
          <a-input v-model:value="queryForm.appId" allow-clear placeholder="可选，字符串" style="width: 200px" />
        </a-form-item>
        <a-form-item label="用户 ID">
          <a-input v-model:value="queryForm.userId" allow-clear placeholder="Long 字符串" style="width: 200px" />
        </a-form-item>
        <a-form-item label="消息类型">
          <a-input v-model:value="queryForm.messageType" allow-clear placeholder="user / ai / ai_error" style="width: 160px" />
        </a-form-item>
        <a-form-item label="消息内容">
          <a-input v-model:value="queryForm.message" allow-clear placeholder="模糊" style="width: 220px" />
        </a-form-item>
        <a-form-item label="每页数量">
          <a-input-number v-model:value="pagination.pageSize" :min="1" :max="9999" />
        </a-form-item>
        <a-form-item>
          <a-space>
            <a-button type="primary" @click="handleSearch">查询</a-button>
            <a-button @click="handleReset">重置</a-button>
          </a-space>
        </a-form-item>
      </a-form>
    </a-card>
    <a-table :data-source="records" :loading="loading" row-key="id" bordered :scroll="{ x: 1200 }">
      <a-table-column title="ID" data-index="id" key="id" width="90" />
      <a-table-column title="应用 ID" data-index="appId" key="appId" width="100" />
      <a-table-column title="应用名称" data-index="appName" key="appName" width="140" />
      <a-table-column title="类型" data-index="messageType" key="messageType" width="100" />
      <a-table-column title="消息" key="message" ellipsis>
        <template #default="{ record }">
          <span :title="record.message">{{ record.message }}</span>
        </template>
      </a-table-column>
      <a-table-column title="用户" key="user" width="120">
        <template #default="{ record }">
          <span>{{ record.user?.userName || record.userId }}</span>
        </template>
      </a-table-column>
      <a-table-column title="创建时间" data-index="createTime" key="createTime" width="180" />
      <a-table-column title="操作" key="actions" width="120" fixed="right">
        <template #default="{ record }">
          <a-button type="link" size="small" @click="goAppChat(record.appId)">进入对话</a-button>
        </template>
      </a-table-column>
    </a-table>
    <a-pagination
      v-model:current="pagination.current"
      :total="pagination.total"
      :page-size="pagination.pageSize"
      @change="fetchChatList"
      style="margin-top: 16px; text-align: right"
    />
  </div>
</template>

<style scoped>
.chat-manage {
  padding: 0 4px 24px;
}
.query-card {
  margin-bottom: 16px;
}
h2 {
  margin: 0 0 16px;
  font-size: 1.25rem;
  font-weight: 600;
}
</style>
