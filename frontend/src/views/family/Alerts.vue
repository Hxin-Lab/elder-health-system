<template>
  <div class="alerts-container">
    <el-row justify="space-between" align="middle" class="header-row">
      <el-col :span="12">
        <h1 class="page-title">告警中心</h1>
      </el-col>
      <el-col :span="12" class="text-right">
        <el-button
          type="primary"
          plain
          :disabled="unreadCount === 0"
          :loading="bulkLoading"
          @click="handleMarkAllRead"
        >
          全部已读
        </el-button>
      </el-col>
    </el-row>

    <el-tabs v-model="activeTab" class="alert-tabs" @tab-change="fetchAlerts">
      <el-tab-pane
        v-for="tab in tabs"
        :key="tab.key"
        :label="tab.label"
        :name="tab.key"
      >
        <template #label>
          <span class="tab-label-wrapper">
            {{ tab.label }}
            <el-tag v-if="tab.count != null && tab.count > 0" size="small" type="danger" class="tab-count">
              {{ tab.count > 99 ? '99+' : tab.count }}
            </el-tag>
          </span>
        </template>
      </el-tab-pane>
    </el-tabs>

    <div v-if="loading" v-loading="loading" class="loading-wrapper" />

    <div v-else-if="alerts.length === 0" class="empty-state">
      <el-empty description="暂无告警" :image-size="100" />
    </div>

    <div v-else class="alert-list">
      <div
        v-for="alert in alerts"
        :key="alert.id"
        class="alert-card"
        :class="{ 'alert-unread': !alert.isRead }"
      >
        <el-card shadow="hover" :body-style="{ padding: '16px' }">
          <el-row :gutter="16" align="middle">
            <el-col :xs="4" :sm="2" class="alert-icon-col">
              <el-icon
                :size="28"
                :color="alertTypeColor(alert.type)"
              >
                <component :is="alertIconMap[alert.type] || WarningFilled" />
              </el-icon>
            </el-col>
            <el-col :xs="14" :sm="16">
              <div class="alert-main">
                <div class="alert-title-row">
                  <span class="alert-title">{{ alert.title }}</span>
                  <el-tag
                    :type="alertSeverityType(alert.level)"
                    size="small"
                    class="alert-severity"
                  >
                    {{ alertSeverityLabel(alert.level) }}
                  </el-tag>
                  <el-tag
                    v-if="alert.elderName"
                    type="info"
                    size="small"
                    plain
                    class="alert-elder-tag"
                  >
                    {{ alert.elderName }}
                  </el-tag>
                </div>
                <p class="alert-description">{{ alert.content }}</p>
                <span class="alert-time">{{ formatTime(alert.createdAt) }}</span>
              </div>
            </el-col>
            <el-col :xs="6" :sm="6" class="text-right">
              <el-button
                v-if="!alert.isRead"
                type="primary"
                size="small"
                plain
                :loading="readingIds.has(alert.id)"
                @click="handleMarkRead(alert)"
              >
                标为已读
              </el-button>
              <el-tag v-else type="info" size="small" effect="plain">已读</el-tag>
            </el-col>
          </el-row>
        </el-card>
      </div>
    </div>
    <div v-if="total > pageSize" class="pagination-wrapper">
      <el-pagination
        v-model:current-page="currentPage"
        :page-size="pageSize"
          :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next"
        background
        @current-change="fetchAlerts"
          @size-change="fetchList"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { WarningFilled, Bell, Phone } from '@element-plus/icons-vue'
import request from '@/utils/request'

const activeTab = ref('ALL')
const loading = ref(false)
const bulkLoading = ref(false)
const alerts = ref([])
const currentPage = ref(1)
const pageSize = ref(20)
const total = ref(0)
const readingIds = ref(new Set())

const TAB_TYPES = {
  ALL: null,
  VITAL_SIGN: 'VITAL_SIGN',
  MEDICATION: 'MEDICATION',
  SOS: 'SOS'
}

const tabs = reactive([
  { key: 'ALL', label: '全部', count: null },
  { key: 'VITAL_SIGN', label: '体征异常', count: null },
  { key: 'MEDICATION', label: '漏服提醒', count: null },
  { key: 'SOS', label: 'SOS', count: null }
])

const alertIconMap = {
  VITAL_SIGN: WarningFilled,
  MEDICATION: Bell,
  SOS: WarningFilled
}

const unreadCount = computed(() => {
  return alerts.value.filter(a => !a.isRead).length
})

function alertTypeColor(type) {
  const map = { VITAL_SIGN: '#E6A23C', MEDICATION: '#21ADB3', SOS: '#F56C6C' }
  return map[type] || '#909399'
}

function alertSeverityType(severity) {
  const map = { HIGH: 'danger', MEDIUM: 'warning', LOW: 'info' }
  return map[severity] || 'info'
}

function alertSeverityLabel(severity) {
  const map = { HIGH: '严重', MEDIUM: '中等', LOW: '一般' }
  return map[severity] || severity
}

function formatTime(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

async function fetchAlerts() {
  loading.value = true
  try {
    const params = {
      page: currentPage.value,
      pageSize: pageSize.value
    }
    const typeFilter = TAB_TYPES[activeTab.value]
    if (typeFilter) {
      params.type = typeFilter
    }

    const res = await request.get('/api/family/alerts/list', { params })
    if (res.code === 200) {
      const data = res.data
      if (data) {
        alerts.value = data.records || []
        total.value = data.total || 0
      } else {
        alerts.value = []
        total.value = 0
      }
    }
  } catch {
    ElMessage.error('获取告警列表失败')
  } finally {
    loading.value = false
  }
}

async function fetchTabCounts() {
  try {
    const res = await request.get('/api/family/alerts/counts')
    if (res.code === 200 && res.data) {
      const counts = res.data
      tabs.forEach(tab => {
        if (tab.key === 'ALL') {
          tab.count = counts.total || 0
        } else {
          tab.count = counts[tab.key] || 0
        }
      })
    }
  } catch {}
}

async function handleMarkRead(alert) {
  readingIds.value.add(alert.id)
  try {
    const res = await request.put(`/api/family/alerts/${alert.id}/read`)
    if (res.code === 200) {
      alert.isRead = true
      ElMessage.success('已标为已读')
      await fetchTabCounts()
    } else {
      ElMessage.error(res.msg || '操作失败')
    }
  } catch {
    ElMessage.error('操作失败')
  } finally {
    readingIds.value.delete(alert.id)
  }
}

async function handleMarkAllRead() {
  bulkLoading.value = true
  try {
    const params = {}
    const typeFilter = TAB_TYPES[activeTab.value]
    if (typeFilter) {
      params.type = typeFilter
    }

    const res = await request.put('/api/family/alerts/read-all', params)
    if (res.code === 200) {
      ElMessage.success(`已将当前列表全部标为已读`)
      alerts.value.forEach(a => { a.isRead = true })
      await fetchTabCounts()
    } else {
      ElMessage.error(res.msg || '操作失败')
    }
  } catch {
    ElMessage.error('操作失败')
  } finally {
    bulkLoading.value = false
  }
}

onMounted(() => {
  fetchAlerts()
  fetchTabCounts()
})
</script>

<style scoped>
.alerts-container {
  padding: 24px;
}
.header-row {
  margin-bottom: 16px;
}
.page-title {
  font-size: 24px;
  font-weight: 600;
  color: #303133;
  margin: 0;
}
.text-right {
  text-align: right;
}
.alert-tabs {
  margin-bottom: 16px;
}
.tab-label-wrapper {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.tab-count {
  margin-left: 2px;
}
.loading-wrapper {
  min-height: 300px;
}
.empty-state {
  margin-top: 60px;
}
.alert-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.alert-card {
  transition: all 0.2s;
  border-radius: 12px;
}
.alert-card:hover {
  transform: translateY(-1px);
}
.alert-unread {
  border-left: 3px solid #21ADB3;
}
.alert-icon-col {
  display: flex;
  justify-content: center;
  align-items: center;
}
.alert-main {
  min-width: 0;
}
.alert-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
  flex-wrap: wrap;
}
.alert-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}
.alert-severity {
  flex-shrink: 0;
}
.alert-elder-tag {
  flex-shrink: 0;
}
.alert-description {
  font-size: 14px;
  color: #606266;
  margin: 0 0 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.alert-time {
  font-size: 12px;
  color: #C0C4CC;
}
.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 24px;
}
</style>
