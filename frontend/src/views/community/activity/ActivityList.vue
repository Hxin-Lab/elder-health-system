<template>
  <div class="activity-list-container">
    <div class="header-bar">
      <h2 class="page-title">活动管理</h2>
      <el-button type="primary" @click="$router.push('/community/activities/edit')">
        <el-icon><Plus /></el-icon> 创建活动
      </el-button>
    </div>
    <el-card shadow="never" class="filter-card">
      <el-form :model="filter" inline>
        <el-form-item label="活动类型">
          <el-select v-model="filter.type" placeholder="全部" clearable style="width: 140px">
            <el-option label="义诊" value="FREE_CLINIC" />
            <el-option label="讲座" value="LECTURE" />
            <el-option label="运动" value="SPORTS" />
            <el-option label="文娱" value="ENTERTAINMENT" />
            <el-option label="其他" value="OTHER" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="filter.status" placeholder="全部" clearable style="width: 140px">
            <el-option label="即将开始" value="UPCOMING" />
            <el-option label="进行中" value="ONGOING" />
            <el-option label="已结束" value="FINISHED" />
            <el-option label="已取消" value="CANCELLED" />
          </el-select>
        </el-form-item>
        <el-form-item label="时间范围">
          <el-date-picker
            v-model="filter.dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始"
            end-placeholder="结束"
            value-format="YYYY-MM-DD"
            style="width: 220px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="resetFilter">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <el-table :data="list" v-loading="loading" stripe style="width: 100%">
        <el-table-column prop="title" label="活动名称" min-width="180" show-overflow-tooltip />
        <el-table-column label="类型" width="120">
          <template #default="{ row }">
            <el-tag :type="typeTag(row.type || row.activityType)" size="small">{{ activityLabel(row.type || row.activityType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="startTime" label="开始时间" width="160">
          <template #default="{ row }">{{ formatTime(row.startTime) }}</template>
        </el-table-column>
        <el-table-column prop="endTime" label="结束时间" width="160">
          <template #default="{ row }">{{ formatTime(row.endTime) }}</template>
        </el-table-column>
        <el-table-column prop="location" label="地点" width="150" show-overflow-tooltip />
        <el-table-column label="报名/上限" width="110">
          <template #default="{ row }">
            {{ row.currentCount ?? 0 }} / {{ row.maxParticipants || '不限' }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <StatusTag :status="row.status" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'UPCOMING'" type="warning" link size="small" @click="cancelActivity(row)">取消</el-button>
            <el-button v-if="row.status === 'ONGOING'" type="warning" link size="small" @click="endActivity(row)">结束</el-button>
            <el-button type="primary" link size="small" @click="viewDetail(row)">详情</el-button>
            <el-button v-if="canEdit(row)" type="primary" link size="small" @click="editActivity(row)">编辑</el-button>
            <el-button v-if="canDelete(row)" type="danger" link size="small" @click="deleteActivity(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="page"
          :page-size="pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @current-change="fetchList"
          @size-change="fetchList"
        />
      </div>
    </el-card>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" title="活动详情" width="640px" align-center>
      <div v-if="detailRow">
        <h3 style="margin:0 0 8px">{{ detailRow.title }}</h3>
        <div style="font-size:12px;color:#909399;margin-bottom:12px;display:flex;align-items:center;gap:8px;flex-wrap:wrap">
          <StatusTag :status="detailRow.status" />
          <span>{{ activityLabel(detailRow.activityType || detailRow.type) }}</span>
          <span>{{ detailRow.location }}</span>
        </div>
        <img v-if="detailRow.coverImage" :src="detailRow.coverImage" style="width:100%;max-height:250px;object-fit:cover;border-radius:8px;margin-bottom:12px" />
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="开始时间">{{ formatTime(detailRow.startTime) }}</el-descriptions-item>
          <el-descriptions-item label="结束时间">{{ formatTime(detailRow.endTime) }}</el-descriptions-item>
        <el-descriptions-item label="报名/上限">{{ detailRow.currentCount ?? 0 }} / {{ detailRow.maxParticipants || '不限' }}</el-descriptions-item>
          <el-descriptions-item label="报名截止">{{ formatTime(detailRow.registrationDeadline) || '-' }}</el-descriptions-item>
        </el-descriptions>
        <el-divider style="margin:12px 0" />
        <div style="font-size:14px;line-height:1.8;color:#303133;margin-bottom:12px">{{ detailRow.description || '暂无描述' }}</div>

        <h4 style="margin:0 0 8px">已报名长者</h4>
        <el-table :data="regList" v-loading="regLoading" stripe size="small">
          <el-table-column type="index" label="#" width="50" />
          <el-table-column prop="elderName" label="姓名" />
          <el-table-column prop="elderPhone" label="电话" />
          <el-table-column prop="registeredAt" label="报名时间" width="160">
            <template #default="{ row }">{{ formatTime(row.registeredAt) }}</template>
          </el-table-column>
        </el-table>
        <div class="pagination-wrap" style="margin-top:12px">
          <el-pagination
            v-model:current-page="regPage"
            :page-size="regPageSize"
            :total="regTotal"
            small
            layout="total, prev, pager, next"
            @current-change="fetchRegistrations"
          />
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import StatusTag from '@/components/StatusTag.vue'
import request from '@/utils/request'

const router = useRouter()

const list = ref([])
const loading = ref(false)
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)

const filter = reactive({
  type: '',
  status: '',
  dateRange: null,
})

function typeTag(t) {
  const map = { 'FREE_CLINIC': '', 'LECTURE': 'success', 'SPORTS': 'primary', 'ENTERTAINMENT': 'warning', 'OTHER': 'info' }
  return map[t] || 'info'
}
function canEdit(row) {
  return row.status !== 'FINISHED' && row.status !== 'CANCELLED'
}
function canDelete(row) {
  if (!row.startTime) return true
  return new Date(row.startTime) > new Date()
}
function activityLabel(t) {
  const map = { FREE_CLINIC: '义诊', LECTURE: '讲座', SPORTS: '运动', ENTERTAINMENT: '文娱', OTHER: '其他' }
  return map[t] || t
}
function formatTime(t) {
  if (!t) return '-'
  return new Date(t).toLocaleString('zh-CN', { hour12: false })
}

async function fetchList() {
  loading.value = true
  try {
    const params = { page: page.value, pageSize: pageSize.value }
    if (filter.type) params.type = filter.type
    if (filter.status) params.status = filter.status
    if (filter.dateRange) {
      params.startDate = filter.dateRange[0]
      params.endDate = filter.dateRange[1]
    }
    const res = await request.get('/api/community/activities/list', { params })
    list.value = res.data?.records ?? []
    total.value = res.data?.total ?? 0
  } catch {
    list.value = []
  } finally {
    loading.value = false
  }
}

function handleSearch() { page.value = 1; fetchList() }
function resetFilter() {
  filter.type = ''
  filter.status = ''
  filter.dateRange = null
  page.value = 1
  fetchList()
}

const detailVisible = ref(false)
const detailRow = ref(null)
const regList = ref([])
const regLoading = ref(false)
const regPage = ref(1)
const regPageSize = ref(10)
const regTotal = ref(0)

async function fetchRegistrations() {
  if (!detailRow.value?.id) return
  regLoading.value = true
  try {
    const res = await request.get(`/api/community/activities/${detailRow.value.id}/registrations`, {
      params: { page: regPage.value, pageSize: regPageSize.value }
    })
    const d = res.data ?? {}
    regList.value = d.list ?? []
    regTotal.value = d.total ?? 0
  } catch {
    regList.value = []
  } finally {
    regLoading.value = false
  }
}

function viewDetail(row) {
  detailRow.value = row
  regPage.value = 1
  detailVisible.value = true
  fetchRegistrations()
}

function editActivity(row) {
  router.push(`/community/activities/edit/${row.id}`)
}

function deleteActivity(row) {
  ElMessageBox.confirm('确定删除该活动吗？', '确认', { type: 'warning' }).then(async () => {
    try {
      await request.delete(`/api/community/activities/${row.id}`)
      ElMessage.success('已删除')
      fetchList()
    } catch {
      ElMessage.error('删除失败')
    }
  }).catch(() => {})
}

async function publishActivity(row) {
  try {
    await ElMessageBox.confirm(`确定发布活动「${row.title}」？`, '确认')
    await request.put(`/api/community/activities/${row.id}`, { status: 'UPCOMING' })
    ElMessage.success('已发布')
    fetchList()
  } catch {}
}

async function cancelActivity(row) {
  try {
    await ElMessageBox.confirm(`确定取消活动「${row.title}」？`, '确认', { type: 'warning' })
    await request.put(`/api/community/activities/${row.id}`, { status: 'CANCELLED' })
    ElMessage.success('已取消')
    fetchList()
  } catch {}
}

async function endActivity(row) {
  try {
    await ElMessageBox.confirm(`确定结束活动「${row.title}」？`, '确认')
    await request.put(`/api/community/activities/${row.id}`, { status: 'FINISHED' })
    ElMessage.success('已结束')
    fetchList()
  } catch {}
}

onMounted(fetchList)
</script>

<style scoped>
.activity-list-container {
  padding: 20px;
}
.header-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}
.page-title {
  font-size: 22px;
  font-weight: 600;
  margin: 0;
}
.filter-card {
  margin-bottom: 16px;
  border-radius: 8px;
}
.pagination-wrap {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>
