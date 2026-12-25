<template>
  <div class="announcements-container">
    <div class="page-header">
      <!-- <el-button text @click="$router.back()"><el-icon><ArrowLeft /></el-icon> 返回</el-button> -->
      <h1 class="page-title">公告通知</h1>
    </div>

    <!-- 公告列表 -->
    <div v-if="loading" v-loading="loading" class="loading-wrapper" />
    <div v-else-if="announcements.length === 0" class="empty-state">
      <el-empty description="暂无公告" />
    </div>
    <div v-else class="announcement-list">
      <div
        v-for="item in announcements"
        :key="item.id"
        class="announcement-item"
        @click="handleShowDetail(item)"
      >
        <el-badge :is-dot="!item.read" class="dot-badge">
        <div class="card-outer">
          <span v-if="item.status === 'OFFLINE'" class="offline-corner">已下架</span>
          <el-card shadow="hover" class="announcement-card">
            <div class="announcement-content">
              <div class="announcement-header">
                <h3 class="announcement-title">{{ item.title }}</h3>
                <el-tag v-if="item.type" size="small" type="info">{{ item.type }}</el-tag>
              </div>
              <p class="announcement-summary">{{ item.summary || item.content }}</p>
              <div class="announcement-footer">
                <span class="announcement-date">{{ formatDateTime(item.publishedAt) }}</span>
                <span class="announcement-source" v-if="item.publisher">{{ item.publisher }}</span>
              </div>
            </div>
          </el-card>
        </div>
        </el-badge>
      </div>
    </div>
    <div v-if="!loading && total > 0" class="pagination-wrap">
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="pageSize"
        :page-sizes="[5, 10, 20, 50]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @current-change="fetchAnnouncements"
        @size-change="fetchAnnouncements"
      />
    </div>

    <!-- 详情 Dialog -->
    <el-dialog
      v-model="showDetail"
      :title="detailData.title"
      width="640px"
      align-center
    >
      <div class="detail-meta">
        <span class="detail-date">{{ formatDateTime(detailData.publishedAt) }}</span>
        <el-tag v-if="detailData.type" size="small" type="info">{{ detailData.type }}</el-tag>
        <span v-if="detailData.publisher" class="detail-publisher">{{ detailData.publisher }}</span>
      </div>
      <div class="detail-body" v-html="detailData.content" />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const announcements = ref([])
const page = ref(1)
const pageSize = ref(5)
const total = ref(0)
const showDetail = ref(false)
const detailData = ref({})

function formatDateTime(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  const hour = String(d.getHours()).padStart(2, '0')
  const minute = String(d.getMinutes()).padStart(2, '0')
  return `${year}-${month}-${day} ${hour}:${minute}`
}

async function fetchAnnouncements() {
  loading.value = true
  try {
    const res = await request.get('/api/elder/announcements/list', {
      params: { page: page.value, pageSize: pageSize.value }
    })
    if (res.code === 200) {
      const d = res.data ?? res
      announcements.value = (d.list ?? []).map(item => ({
        ...item,
        read: item.read || false
      }))
      total.value = d.total ?? announcements.value.length
    } else {
      ElMessage.error(res.msg || '获取公告列表失败')
    }
  } catch (e) {
    console.error('announcements error:', e)
    ElMessage.error('获取公告列表失败: ' + (e.message || ''))
  } finally {
    loading.value = false
  }
}

async function fetchDetail(id) {
  try {
    const res = await request.get(`/api/elder/announcements/${id}`)
    if (res.code === 200 && res.data) {
      detailData.value = res.data
      showDetail.value = true
      const found = announcements.value.find(a => a.id === id)
      if (found) found.read = true
      // 刷新未读公告数
      window.dispatchEvent(new CustomEvent('announcement-read'))
    } else {
      ElMessage.error(res.msg || '获取公告详情失败')
    }
  } catch {
    ElMessage.error('获取公告详情失败')
  }
}

function handleShowDetail(item) {
  fetchDetail(item.id)
}

onMounted(() => {
  fetchAnnouncements()
})
</script>

<style scoped>
.announcements-container {
  padding: 0 24px;
}
.page-title {
  font-size: 24px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 24px;
}
.loading-wrapper {
  min-height: 200px;
}
.empty-state {
  margin-top: 60px;
}
.card-outer { position:relative; }
.offline-corner { position:absolute; top:8px; right:8px; z-index:10; background:#909399; color:#fff; font-size:11px; padding:2px 8px; border-radius:4px; }
.announcement-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.announcement-item {
  cursor: pointer;
}
.dot-badge {
  display: block;
  width: 100%;
}
.announcement-card {
  border-radius: 12px;
  transition: transform 0.2s;
}
.announcement-card:hover {
  transform: translateX(4px);
}
::deep .announcement-card .el-card__body {
  padding: 0 !important;
}
.announcement-content {
  padding: 4px 0;
}
.announcement-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}
.announcement-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.announcement-summary {
  font-size: 14px;
  color: #606266;
  margin: 0 0 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.announcement-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.announcement-date {
  font-size: 12px;
  color: #909399;
}
.announcement-source {
  font-size: 12px;
  color: #909399;
}
.detail-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
  font-size: 13px;
  color: #909399;
}
.detail-body {
  font-size: 15px;
  line-height: 1.8;
  color: #303133;
}
.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
}
</style>
