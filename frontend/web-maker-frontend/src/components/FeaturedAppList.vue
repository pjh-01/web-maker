<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { listFeaturedAppVoByPage } from '@/api/appController'
import { useRouter } from 'vue-router'
import { hasValidDeployKey, openDeploySite } from '@/config/deploy'
import { resolveAppCoverUrl, resolveUserAvatarUrl } from '@/utils/userAvatarUrl'

const router = useRouter()
const apps = ref<API.AppVO[]>([])
const pagination = ref({ current: 1, pageSize: 20, total: 0 })
const loading = ref(false)
const searchName = ref('')

const fetchApps = async () => {
  loading.value = true
  const res = await listFeaturedAppVoByPage({
    pageNum: pagination.value.current,
    pageSize: pagination.value.pageSize,
    appName: searchName.value?.trim() || undefined,
  })
  loading.value = false
  if (res.data.code === 0 && res.data.data) {
    apps.value = res.data.data.records || []
    pagination.value.total = res.data.data.totalRow || 0
  }
}
onMounted(fetchApps)

const handleSearch = () => {
  pagination.value.current = 1
  fetchApps()
}

const goChat = (id?: string | number) => {
  if (id == null || id === '') return
  router.push(`/app/${id}`)
}

const openDeploy = (deployKey?: string) => {
  if (!hasValidDeployKey(deployKey)) return
  openDeploySite(deployKey!)
}
</script>

<template>
  <section class="list-section">
    <div class="section-header">
      <div class="section-titles">
        <h2 class="section-title">精选案例</h2>
        <p class="section-desc">社区精选应用，点击查看对话或已部署作品</p>
      </div>
      <a-input-search
        v-model:value="searchName"
        class="section-search"
        placeholder="按名称搜索"
        allow-clear
        @search="handleSearch"
      />
    </div>

    <a-spin :spinning="loading">
      <a-row :gutter="[16, 16]">
        <a-col v-for="item in apps" :key="item.id" :xs="24" :sm="12" :md="8" :lg="6">
          <a-card hoverable class="app-card" :body-style="{ padding: 0 }">
            <template #cover>
              <div class="cover-wrap">
                <img
                  v-if="item.cover"
                  :src="resolveAppCoverUrl(item.cover)"
                  class="cover-img"
                  alt=""
                />
                <div v-else class="cover-placeholder">暂无封面</div>
                <div class="cover-overlay" @click.stop>
                  <a-button type="primary" size="small" class="overlay-btn" @click.stop="goChat(item.id)">
                    查看对话
                  </a-button>
                  <a-button
                    v-if="hasValidDeployKey(item.deployKey)"
                    size="small"
                    class="overlay-btn overlay-btn-secondary"
                    @click.stop="openDeploy(item.deployKey)"
                  >
                    查看作品
                  </a-button>
                </div>
              </div>
            </template>
            <div class="card-info-row">
              <a-avatar
                class="card-avatar"
                :size="40"
                :src="resolveUserAvatarUrl(item.user?.userAvatar) || undefined"
              >
                {{ (item.user?.userName || '?').slice(0, 1) }}
              </a-avatar>
              <div class="card-info-text">
                <div class="card-info-title" :title="item.appName || '未命名应用'">
                  {{ item.appName || '未命名应用' }}
                </div>
                <div class="card-info-sub" :title="item.user?.userName || '未知用户'">
                  {{ item.user?.userName || '未知用户' }}
                </div>
              </div>
            </div>
          </a-card>
        </a-col>
      </a-row>
      <a-empty v-if="!loading && apps.length === 0" class="list-empty" />
    </a-spin>
    <div class="pagination-wrap">
      <a-pagination
        v-model:current="pagination.current"
        :total="pagination.total"
        :page-size="pagination.pageSize"
        show-less-items
        @change="fetchApps"
      />
    </div>
  </section>
</template>

<style scoped>
.list-section {
  margin-bottom: 8px;
}

.section-header {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  margin-bottom: 20px;
  padding-bottom: 16px;
  border-bottom: 1px solid #e8eaed;
}

.section-titles {
  min-width: 0;
}

.section-title {
  margin: 0 0 4px;
  font-size: 1.125rem;
  font-weight: 600;
  color: #111827;
  letter-spacing: -0.02em;
}

.section-desc {
  margin: 0;
  font-size: 0.8125rem;
  color: #6b7280;
  line-height: 1.4;
}

.section-search {
  width: 100%;
  max-width: 280px;
}

.section-search :deep(.ant-input),
.section-search :deep(.ant-input-affix-wrapper) {
  border-radius: 12px;
}

.app-card {
  overflow: hidden;
  border-radius: 14px !important;
}

.app-card :deep(.ant-card) {
  border: 1px solid #e8eaed;
  border-radius: 14px;
  box-shadow: none;
  transition:
    border-color 0.15s ease,
    box-shadow 0.15s ease;
}

.app-card :deep(.ant-card-hoverable:hover) {
  border-color: #dce0e6;
  box-shadow: 0 1px 3px rgba(15, 23, 42, 0.06);
}

.cover-wrap {
  position: relative;
  height: 140px;
  overflow: hidden;
  background: #f3f4f6;
}

.cover-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.cover-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 0.8125rem;
  color: #9ca3af;
}

.cover-overlay {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 12px;
  background: rgba(17, 24, 39, 0.55);
  opacity: 0;
  transition: opacity 0.18s ease;
  pointer-events: none;
}

.app-card:hover .cover-overlay {
  opacity: 1;
  pointer-events: auto;
}

.overlay-btn {
  min-width: 100px;
  border-radius: 10px !important;
}

.overlay-btn-secondary {
  background: #fff !important;
  color: #374151 !important;
  border-color: #e8eaed !important;
}

.card-info-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  min-height: 64px;
  border-top: 1px solid #eef0f3;
  background: #fff;
}

.card-avatar {
  flex-shrink: 0;
}

.card-info-text {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.card-info-title {
  font-size: 0.9375rem;
  font-weight: 600;
  color: #111827;
  line-height: 1.35;
  overflow: hidden;
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  line-clamp: 2;
}

.card-info-sub {
  font-size: 0.8125rem;
  color: #6b7280;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.list-empty {
  margin: 32px 0;
}

.pagination-wrap {
  display: flex;
  justify-content: center;
  margin-top: 24px;
}

.pagination-wrap :deep(.ant-pagination-item-active) {
  border-color: #111827;
}

.pagination-wrap :deep(.ant-pagination-item-active a) {
  color: #111827;
}
</style>
