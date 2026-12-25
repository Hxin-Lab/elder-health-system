<template>
  <div class="volunteer-page">
    <header class="page-header">
      <h1 class="page-title">服务时长</h1>
    </header>
    <dl v-loading="summaryLoading" class="hours-summary">
      <div v-for="item in summaryItems" :key="item.label">
        <dt>{{ item.label }}</dt>
        <dd>
          {{ item.value }}
          <small>{{ item.unit }}</small>
        </dd>
      </div>
    </dl>
    <el-tabs v-model="activeTab" @tab-change="handleTabChange">
      <el-tab-pane label="时长记录" name="records">
        <form class="page-filters" @submit.prevent="resetRecords">
          <el-date-picker
            v-model="recordsFilter.month"
            type="month"
            placeholder="选择月份"
            value-format="YYYY-MM"
            clearable
          />
          <el-select v-model="recordsFilter.type" placeholder="服务类型" clearable>
            <el-option
              v-for="option in serviceTypeOptions"
              :key="option.value"
              :label="option.label"
              :value="option.value"
            />
          </el-select>
          <el-button type="primary" native-type="submit">搜索</el-button>
          <el-button @click="resetRecordsFilter">重置</el-button>
        </form>
        <el-table v-loading="recordsLoading" :data="records" stripe empty-text="暂无服务时长记录">
          <el-table-column label="服务日期" min-width="120">
            <template #default="{ row }">{{ formatDate(row.serviceDate || row.createdAt) }}</template>
          </el-table-column>
          <el-table-column prop="elderName" label="服务对象" min-width="100" />
          <el-table-column label="服务类型" min-width="100">
            <template #default="{ row }">{{ serviceTypeLabel(row.serviceType) }}</template>
          </el-table-column>
          <el-table-column label="时长（小时）" width="110" align="center">
            <template #default="{ row }">{{ Number(row.duration || 0).toFixed(1) }}</template>
          </el-table-column>
          <el-table-column label="评价" width="140">
            <template #default="{ row }">
              <el-rate v-if="row.rating != null" :model-value="Number(row.rating)" disabled size="small" />
              <span v-else>暂无评价</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <StatusTag :status="row.status" size="small" />
            </template>
          </el-table-column>
        </el-table>
        <div v-if="recordsTotal > 0" class="pagination-wrapper">
          <el-pagination
            v-model:current-page="recordsPagination.page"
            v-model:page-size="recordsPagination.pageSize"
            :total="recordsTotal"
            layout="total, sizes, prev, pager, next"
            @current-change="fetchRecords"
            @size-change="resetRecords"
          />
        </div>
      </el-tab-pane>
      <el-tab-pane label="时长排名" name="ranking">
        <form class="page-filters" @submit.prevent="fetchRanking">
          <el-date-picker
            v-model="rankingMonth"
            type="month"
            placeholder="选择月份"
            value-format="YYYY-MM"
            clearable
          />
          <el-button type="primary" native-type="submit">搜索</el-button>
          <el-button @click="resetRankingFilter">重置</el-button>
        </form>
        <p class="my-rank">
          <template v-if="myRank">
            我的排名：
            <strong>{{ myRank.rank }}</strong>
            ，
            累计服务
            {{ myRank.totalHours || 0 }}
            小时，完成
            {{ myRank.totalTasks || 0 }}
            次
          </template>
          <template v-else>暂无我的排名</template>
        </p>
        <el-table v-loading="rankingLoading" :data="rankingList" stripe empty-text="暂无排名数据">
          <el-table-column type="index" label="排名" width="70" />
          <el-table-column label="志愿者" min-width="140">
            <template #default="{ row }">
              <span :class="{ 'is-me': row.isMe }">{{ row.volunteerName || '未填写姓名' }}</span>
              <el-tag v-if="row.isMe" size="small">我</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="totalHours" label="服务时长（小时）" min-width="150" />
          <el-table-column label="评价" min-width="140">
            <template #default="{ row }">
              <el-rate :model-value="ratingStars(row.rating)" disabled size="small" />
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { computed, onMounted, onScopeDispose, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import StatusTag from '@/components/StatusTag.vue'
import { useTaskList } from '@/composables/useTaskList'
import { formatDate } from '@/utils/date'
import request from '@/utils/request'
import { serviceTypeLabel, serviceTypeOptions } from '@/utils/serviceType'

const activeTab = ref('records')
const summary = ref(null)
const summaryLoading = ref(false)
const recordsFilter = reactive({ month: '', type: '' })
const rankingMonth = ref('')
const rankingList = ref([])
const rankingLoading = ref(false)
const myRank = ref(null)
let rankingVersion = 0

const summaryItems = computed(() => [
  { label: '累计服务时长', value: summary.value?.totalHours ?? '--', unit: '小时' },
  { label: '完成服务次数', value: summary.value?.totalTasks ?? '--', unit: '次' },
  { label: '服务评价', value: summary.value?.rating == null || summary.value.rating === '--'
    ? '--' : (Number(summary.value.rating) * 5).toFixed(1), unit: '分' }
])

const {
  loading: recordsLoading,
  tasks: records,
  total: recordsTotal,
  pagination: recordsPagination,
  fetchTasks: fetchRecords,
  resetTasks: resetRecords
} = useTaskList(
  page => request.get('/api/volunteer/hours/my-hours', {
    params: { ...page, month: recordsFilter.month || undefined, serviceType: recordsFilter.type || undefined }
  }),
  error => ElMessage.error(error.message || '获取时长记录失败'),
  { pageSize: 10 }
)

function ratingStars(value) {
  return Math.max(0, Math.min(5, Number(value || 0) * 5))
}

async function fetchSummary() {
  summaryLoading.value = true
  try {
    const { data } = await request.get('/api/volunteer/hours/my-hours', { params: { type: 'summary' } })
    summary.value = data
  } catch (error) {
    ElMessage.error(error.message || '获取服务统计失败')
  } finally {
    summaryLoading.value = false
  }
}

async function fetchRanking() {
  const version = ++rankingVersion
  rankingLoading.value = true
  try {
    const { data } = await request.get('/api/volunteer/hours/ranking', {
      params: { month: rankingMonth.value || undefined }
    })
    if (version !== rankingVersion) return
    rankingList.value = data.records
    myRank.value = data.myRank || null
  } catch (error) {
    if (version === rankingVersion) ElMessage.error(error.message || '获取排名失败')
  } finally {
    if (version === rankingVersion) rankingLoading.value = false
  }
}

function resetRecordsFilter() {
  recordsFilter.month = ''
  recordsFilter.type = ''
  return resetRecords()
}

function resetRankingFilter() {
  rankingMonth.value = ''
  return fetchRanking()
}

function handleTabChange(tab) {
  return tab === 'ranking' ? fetchRanking() : fetchRecords()
}

onMounted(() => Promise.all([fetchSummary(), fetchRecords()]))
onScopeDispose(() => { rankingVersion++ })
</script>

<style scoped src="../../styles/volunteer-page.css"></style>

<style scoped>
.hours-summary {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: 24px;
  margin: 0 0 24px;
  padding: 20px;
  background: var(--color-primary-faint);
  border-radius: 8px;
}

.hours-summary dt {
  color: var(--text-secondary);
  font-size: 14px;
}

.hours-summary dd {
  margin: 8px 0 0;
  font-size: 26px;
  font-weight: 600;
}

.hours-summary small {
  color: var(--text-secondary);
  font-size: 14px;
  font-weight: 400;
}

.my-rank {
  margin: 0 0 16px;
  color: var(--text-secondary);
}

.is-me {
  margin-right: 8px;
  color: var(--color-primary);
  font-weight: 600;
}
</style>
