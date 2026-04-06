<script setup lang="ts">
import { computed, ref, onMounted } from 'vue'
import { Modal, message as antdMessage } from 'ant-design-vue'
import { listAppVoByPageAdmin, deleteAppAdmin, updateAppAdmin } from '@/api/appController'
import { useRouter } from 'vue-router'
import { useLoginUserStore } from '@/stores/loginUser'

const apps = ref<API.AppVO[]>([])
const loading = ref(false)
const pagination = ref({ current: 1, pageSize: 50, total: 0 })
const router = useRouter()
const loginUserStore = useLoginUserStore()
const isAdmin = computed(() => loginUserStore.loginUser.userRole === 'admin')

const queryForm = ref<Partial<API.AppQueryRequest>>({
  appName: '',
  userId: undefined,
  codeGenType: undefined,
  priority: undefined,
})

const fetchApps = async () => {
  loading.value = true
  const q = queryForm.value
  const res = await listAppVoByPageAdmin({
    pageNum: pagination.value.current,
    pageSize: pagination.value.pageSize,
    appName: q.appName?.trim() || undefined,
    userId: q.userId != null && String(q.userId).trim() !== '' ? String(q.userId).trim() : undefined,
    codeGenType: q.codeGenType?.trim() || undefined,
    priority: q.priority,
    id: q.id,
    cover: q.cover,
    deployKey: q.deployKey,
    sortField: q.sortField,
    sortOrder: q.sortOrder,
  })
  loading.value = false
  if (res.data.code === 0 && res.data.data) {
    apps.value = res.data.data.records || []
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
  fetchApps()
})

const handleEdit = (id?: string) => {
  if (id == null || id === '') return
  router.push(`/app/edit/${id}`)
}
const handleDelete = async (id?: string) => {
  if (id == null || id === '') return
  Modal.confirm({
    title: '确认删除该应用？',
    content: '删除后不可恢复',
    okText: '删除',
    okButtonProps: { danger: true },
    cancelText: '取消',
    onOk: async () => {
      const res = await deleteAppAdmin({ id: String(id) })
      if (res.data.code === 0) {
        antdMessage.success('删除成功')
        fetchApps()
      } else {
        antdMessage.error(res.data.message || '删除失败')
      }
    },
  })
}
const handleFeature = async (app: API.AppVO) => {
  if (app.id == null) return
  const res = await updateAppAdmin({ id: String(app.id), priority: 99 })
  if (res.data.code === 0) {
    antdMessage.success('已设为精选')
    fetchApps()
  } else {
    antdMessage.error(res.data.message || '操作失败')
  }
}

const handleSearch = () => {
  pagination.value.current = 1
  fetchApps()
}

const handleReset = () => {
  queryForm.value = { appName: '', userId: undefined, codeGenType: undefined, priority: undefined }
  pagination.value.current = 1
  fetchApps()
}
</script>

<template>
  <div>
    <h2>应用管理</h2>
    <a-card style="margin-bottom: 16px">
      <a-form layout="inline">
        <a-form-item label="应用名称">
          <a-input v-model:value="queryForm.appName" allow-clear placeholder="支持模糊查询" style="width: 220px" />
        </a-form-item>
        <a-form-item label="用户 ID">
          <a-input v-model:value="queryForm.userId" allow-clear placeholder="Long 字符串" style="width: 200px" />
        </a-form-item>
        <a-form-item label="生成类型">
          <a-input v-model:value="queryForm.codeGenType" allow-clear placeholder="HTML / MULTI_FILE 等" style="width: 160px" />
        </a-form-item>
        <a-form-item label="优先级">
          <a-input-number v-model:value="queryForm.priority" :min="0" :max="99" placeholder="可选" />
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
    <a-table :data-source="apps" :loading="loading" row-key="id" bordered>
      <a-table-column title="ID" data-index="id" key="id" width="90" />
      <a-table-column title="应用名称" data-index="appName" key="appName" />
      <a-table-column title="用户" key="user">
        <template #default="{ record }">
          <span>{{ record.user?.userName || record.userId }}</span>
        </template>
      </a-table-column>
      <a-table-column title="生成类型" data-index="codeGenType" key="codeGenType" />
      <a-table-column title="优先级" data-index="priority" key="priority" width="90" />
      <a-table-column title="操作" key="actions">
        <template #default="{ record }">
          <a-button size="small" @click="handleEdit(record.id)">编辑</a-button>
          <a-button size="small" danger style="margin-left:8px" @click="handleDelete(record.id)">删除</a-button>
          <a-button size="small" type="primary" style="margin-left:8px" @click="handleFeature(record)">精选</a-button>
        </template>
      </a-table-column>
    </a-table>
    <a-pagination
      v-model:current="pagination.current"
      :total="pagination.total"
      :page-size="pagination.pageSize"
      @change="fetchApps"
      style="margin-top: 16px; text-align: right;"
    />
  </div>
</template>
