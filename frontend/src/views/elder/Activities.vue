<template>
  <div class="activities-container">
    <div class="page-header">
      <el-button text @click="$router.back()"><el-icon><ArrowLeft /></el-icon> 返回</el-button>
      <h1 class="page-title">社区活动</h1>
    </div>

    <el-tabs v-model="activeTab" class="activity-tabs">
      <el-tab-pane label="可报名" name="available">
        <div v-if="loading" v-loading="loading" class="loading-wrapper" />
        <div v-else-if="availableList.length === 0" class="empty-state">
          <el-empty description="暂无可报名的活动" />
        </div>
        <div v-else class="activity-grid">
          <el-row :gutter="20">
            <el-col
              v-for="act in availableList"
              :key="act.id"
              :xs="24"
              :sm="12"
              :lg="8"
            >
              <el-card class="activity-card" shadow="hover">
                <div class="activity-row" style="cursor:pointer" @click="showDetail(act)">
                <div class="activity-body">
                  <h3 class="activity-title">{{ act.title }}</h3>
                  <el-tag v-if="act.activityType" size="small" type="info" style="margin-bottom:8px">{{ activityTypeLabel(act.activityType) }}</el-tag>
                  <div class="activity-info">
                    <div class="info-item">
                      <el-icon><Clock /></el-icon>
                      <span>{{ formatDateTime(act.startTime) }}</span>
                    </div>
                    <div class="info-item">
                      <el-icon><Location /></el-icon>
                      <span>{{ act.location || '--' }}</span>
                    </div>
                    <div class="info-item">
                      <el-icon><User /></el-icon>
                      <span>{{ act.currentCount || 0 }}/{{ act.maxParticipants || '不限' }} 人</span>
                    </div>
                  </div>
                  <p class="activity-desc">{{ act.description }}</p>
                </div>
                <div class="activity-image" v-if="act.coverImage">
                  <el-image :src="act.coverImage" fit="cover" class="act-img" />
                </div>
                </div>
                <div class="activity-footer" @click.stop>
                  <el-button
                    v-if="act.maxParticipants > 0 && (act.currentCount || 0) >= act.maxParticipants"
                    type="info"
                    disabled
                  >已满</el-button>
                  <el-button
                    v-if="registeredIds.has(act.id)"
                    type="success"
                    disabled
                  >已报名</el-button>
                  <el-button
                    v-if="!registeredIds.has(act.id) && !(act.maxParticipants > 0 && (act.currentCount || 0) >= act.maxParticipants)"
                    type="primary"
                    :loading="registeringId === act.id"
                    @click="handleRegister(act)"
                  >
                    我要报名
                  </el-button>
                </div>
              </el-card>
            </el-col>
          </el-row>
        </div>
      </el-tab-pane>

      <el-tab-pane label="我的活动" name="mine">
        <div v-if="loading" v-loading="loading" class="loading-wrapper" />
        <div v-else-if="myActivities.length === 0" class="empty-state">
          <el-empty description="暂未参加任何活动" />
        </div>
        <div v-else class="activity-grid">
          <el-row :gutter="20">
            <el-col
              v-for="act in myActivities"
              :key="act.id"
              :xs="24"
              :sm="12"
              :lg="8"
            >
              <el-card class="activity-card" shadow="hover">
                <div class="activity-row" style="cursor:pointer" @click="showDetail(act)">
                <div class="activity-body">
                  <h3 class="activity-title">{{ act.title }}</h3>
                  <div style="margin-bottom:8px;display:flex;gap:6px;flex-wrap:wrap">
                    <el-tag v-if="act.activityType" size="small" type="info">{{ activityTypeLabel(act.activityType) }}</el-tag>
                    <el-tag v-if="act.status === 'UPCOMING'" size="small" type="primary">即将开始</el-tag>
                    <el-tag v-else-if="act.status === 'ONGOING'" size="small" type="success">进行中</el-tag>
                    <el-tag v-else-if="act.status === 'FINISHED'" size="small" type="info">已结束</el-tag>
                    <el-tag v-else-if="act.status === 'CANCELLED'" size="small" type="danger">已取消</el-tag>
                  </div>
                  <div class="activity-info">
                    <div class="info-item">
                      <el-icon><Clock /></el-icon>
                      <span>{{ formatDateTime(act.startTime) }}</span>
                    </div>
                    <div class="info-item">
                      <el-icon><Location /></el-icon>
                      <span>{{ act.location || '--' }}</span>
                    </div>
                    <div class="info-item">
                      <el-icon><User /></el-icon>
                      <span>{{ act.currentCount || 0 }}/{{ act.maxParticipants || '不限' }} 人</span>
                    </div>
                  </div>
                  <p class="activity-desc">{{ act.description }}</p>
                </div>
                <div class="activity-image" v-if="act.coverImage">
                  <el-image :src="act.coverImage" fit="cover" class="act-img" />
                </div>
                </div>
                <div class="activity-footer" v-if="act.status === 'UPCOMING'" @click.stop>
                  <el-button type="danger" size="small" :loading="cancellingId === act.id" @click="handleCancel(act)">取消报名</el-button>
                </div>
              </el-card>
            </el-col>
          </el-row>
          <div class="pagination-wrap">
            <el-pagination
              v-model:current-page="myPage"
              :page-size="myPageSize"
              :page-sizes="[10, 20, 50]"
              :total="myTotal"
              layout="total, sizes, prev, pager, next, jumper"
              @current-change="fetchMyActivities"
              @size-change="fetchMyActivities"
            />
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 详情 Dialog -->
    <el-dialog v-model="detailVisible" :title="detailData.title" width="600px" align-center>
      <div v-if="detailData.id">
        <div v-if="detailData.coverImage" style="margin-bottom:12px">
          <el-image :src="detailData.coverImage" fit="cover" style="width:100%;max-height:260px;border-radius:8px" />
        </div>
        <el-tag size="small" type="info">{{ activityTypeLabel(detailData.activityType) }}</el-tag>
        <el-tag v-if="detailData.status === 'UPCOMING'" size="small" type="primary" style="margin-left:8px">即将开始</el-tag>
        <el-tag v-else-if="detailData.status === 'ONGOING'" size="small" type="success" style="margin-left:8px">进行中</el-tag>
        <el-tag v-else-if="detailData.status === 'FINISHED'" size="small" type="info" style="margin-left:8px">已结束</el-tag>
        <el-tag v-else-if="detailData.status === 'CANCELLED'" size="small" type="danger" style="margin-left:8px">已取消</el-tag>
        <el-divider style="margin:12px 0" />
        <div style="font-size:14px;line-height:2;color:#606266">
          <div><strong>时间：</strong>{{ formatDateTime(detailData.startTime) }} 至 {{ formatDateTime(detailData.endTime) }}</div>
          <div><strong>地点：</strong>{{ detailData.location || '--' }}</div>
          <div><strong>报名人数：</strong>{{ detailData.currentCount || 0 }}/{{ detailData.maxParticipants || '不限' }}</div>
          <div v-if="detailData.registrationDeadline"><strong>报名截止：</strong>{{ formatDateTime(detailData.registrationDeadline) }}</div>
        </div>
        <el-divider style="margin:12px 0" />
        <div style="font-size:14px;line-height:1.8;color:#303133;white-space:pre-wrap">{{ detailData.description }}</div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { getUser } from '@/utils/auth'

const activeTab = ref('available')
const loading = ref(false)
const availableList = ref([])
const myActivities = ref([])
const myPage = ref(1)
const myPageSize = ref(10)
const myTotal = ref(0)
const registeringId = ref(null)
const cancellingId = ref(null)
const registeredIds = ref(new Set())
const detailVisible = ref(false)
const detailData = ref({})

const ACTIVITY_TYPE_MAP = {
  FREE_CLINIC: '义诊',
  LECTURE: '讲座',
  SPORTS: '运动',
  ENTERTAINMENT: '文娱',
  OTHER: '其他'
}

function showDetail(act) {
  detailData.value = act
  detailVisible.value = true
}

function activityTypeLabel(type) {
  return ACTIVITY_TYPE_MAP[type] || type
}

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

async function fetchAvailable() {
  loading.value = true
  try {
    const [listRes, regRes] = await Promise.all([
      request.get('/api/elder/activities/list', { params: { type: 'available' } }),
      request.get('/api/elder/activities/my-registrations')
    ])
    if (listRes.code === 200) {
      availableList.value = listRes.data || []
    }
    // 记录已报名的活动 ID
    if (regRes.code === 200) {
      registeredIds.value = new Set((regRes.data || []).map(r => r.activityId))
    }
  } catch {
    ElMessage.error('获取活动列表失败')
  } finally {
    loading.value = false
  }
}

async function fetchMyActivities() {
  loading.value = true
  try {
    const res = await request.get('/api/elder/activities/list', {
      params: { type: 'mine', page: myPage.value, pageSize: myPageSize.value }
    })
    if (res.code === 200) {
      const d = res.data ?? res
      myActivities.value = d.list ?? []
      myTotal.value = d.total ?? myActivities.value.length
    }
  } catch {
    ElMessage.error('获取我的活动失败')
  } finally {
    loading.value = false
  }
}

async function handleRegister(act) {
  registeringId.value = act.id
  try {
    const res = await request.post(`/api/elder/activities/${act.id}/register`)
    if (res.code === 200) {
      ElMessage.success('报名成功')
      act.currentCount = (act.currentCount || 0) + 1
      registeredIds.value = new Set([...registeredIds.value, act.id])
    } else {
      ElMessage.error(res.msg || '报名失败')
    }
  } catch {
    ElMessage.error('报名失败')
  } finally {
    registeringId.value = null
  }
}

async function handleCancel(act) {
  cancellingId.value = act.id
  try {
    const res = await request.post(`/api/elder/activities/${act.id}/cancel`)
    if (res.code === 200) {
      ElMessage.success('已取消报名')
      myActivities.value = myActivities.value.filter(a => a.id !== act.id)
      const newSet = new Set(registeredIds.value)
      newSet.delete(act.id)
      registeredIds.value = newSet
    } else {
      ElMessage.error(res.msg || '取消失败')
    }
  } catch {
    ElMessage.error('取消失败')
  } finally {
    cancellingId.value = null
  }
}

watch(activeTab, (val) => {
  if (val === 'available') {
    fetchAvailable()
  } else {
    fetchMyActivities()
  }
})

onMounted(() => {
  fetchAvailable()
})
</script>

<style scoped>
.activities-container {
  padding: 24px;
}
.page-title {
  font-size: 24px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 16px;
}
.activity-tabs {
  margin-top: 8px;
}
.loading-wrapper {
  min-height: 200px;
}
.empty-state {
  margin-top: 60px;
}
.activity-grid {
  margin-top: 8px;
}
.activity-card {
  margin-bottom: 20px;
  border-radius: 12px;
  overflow: hidden;
}
.activity-row { display:flex; }
.activity-body { flex:1; padding:12px 16px; }
.activity-image { width:50%; min-height:120px; overflow:hidden; display:flex; align-items:stretch; padding:12px 12px 12px 0; }
.act-img { width:100%; height:100%; object-fit:cover; border-radius:8px; }
.activity-title {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 8px;
}
.status-tag {
  margin-bottom: 8px;
}
.activity-info {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-bottom: 8px;
}
.info-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #606266;
}
.activity-desc {
  font-size: 14px;
  color: #909399;
  margin: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.activity-footer {
  display: flex;
  justify-content: flex-end;
  padding-top: 8px;
  border-top: 1px solid #f0f0f0;
}
.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
}
</style>
