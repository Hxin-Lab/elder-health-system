<template>
  <div class="dashboard-container">
    <h2 class="page-title">社区管理后台</h2>

    <!-- Stat Cards -->
    <el-row :gutter="20" class="stat-row">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card" @click="$router.push('/community/elders')">
          <div class="stat-inner">
            <div class="stat-icon bg-blue">
              <el-icon><UserFilled /></el-icon>
            </div>
            <div class="stat-info">
              <p class="stat-label">长者总数</p>
              <h3 class="stat-value">{{ stats.totalElders ?? '-' }}</h3>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card" @click="$router.push('/community/elders')">
          <div class="stat-inner">
            <div class="stat-icon bg-green">
              <el-icon><CircleCheckFilled /></el-icon>
            </div>
            <div class="stat-info">
              <p class="stat-label">已加入</p>
              <h3 class="stat-value">{{ stats.joinedElders ?? '-' }}</h3>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card" @click="$router.push('/community/activities')">
          <div class="stat-inner">
            <div class="stat-icon bg-orange">
              <el-icon><Calendar /></el-icon>
            </div>
            <div class="stat-info">
              <p class="stat-label">本月活动</p>
              <h3 class="stat-value">{{ stats.monthlyActivities ?? '-' }}</h3>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card"  @click="$router.push('/community/volunteers')">
          <div class="stat-inner">
            <div class="stat-icon bg-pink">
              <el-icon><User /></el-icon>
            </div>
            <div class="stat-info">
              <p class="stat-label">志愿者</p>
              <h3 class="stat-value">{{ stats.volunteerCount ?? '-' }}</h3>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 第二行统计 -->
    <el-row :gutter="20" class="stat-row">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card" @click="$router.push('/community/tasks')">
          <div class="stat-inner">
            <div class="stat-icon bg-cyan">
              <el-icon><List /></el-icon>
            </div>
            <div class="stat-info">
              <p class="stat-label">总任务</p>
              <h3 class="stat-value">{{ stats.taskCount ?? '-' }}</h3>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card" @click="$router.push('/community/tasks')">
          <div class="stat-inner">
            <div class="stat-icon bg-success">
              <el-icon><CircleCheck /></el-icon>
            </div>
            <div class="stat-info">
              <p class="stat-label">已完成</p>
              <h3 class="stat-value">{{ stats.completedTaskCount ?? '-' }}</h3>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card" @click="$router.push('/community/Tasks')">
          <div class="stat-inner">
            <div class="stat-icon bg-warning">
              <el-icon><Clock /></el-icon>
            </div>
            <div class="stat-info">
              <p class="stat-label">待接单</p>
              <h3 class="stat-value">{{ stats.pendingTaskCount ?? '-' }}</h3>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card" @click="$router.push('/community/tasks')">
          <div class="stat-inner">
            <div class="stat-icon bg-purple">
              <el-icon><DataAnalysis /></el-icon>
            </div>
            <div class="stat-info">
              <p class="stat-label">任务完成率</p>
              <h3 class="stat-value">{{ stats.taskCompletionRate ?? '-' }}%</h3>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 完成率进度条 -->
    <el-card shadow="hover" class="progress-card">
      <template #header>
        <div class="card-header">
          <span>任务完成率</span>
          <span class="progress-value">{{ stats.taskCompletionRate ?? 0 }}%</span>
        </div>
      </template>
      <el-progress :percentage="Number(stats.taskCompletionRate) || 0" :stroke-width="20" :text-inside="true" status="success" />
    </el-card>

    <!-- 图表区 -->
    <el-row :gutter="20" class="chart-row">
      <el-col :xs="24" :sm="12" :lg="8">
        <el-card shadow="hover" class="chart-card">
          <DonutChart title="任务状态分布" subtitle="全部任务" :items="taskStatusItems" :height="200" unit=" 个"
            center-title="任务总数" />
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :lg="8">
        <el-card shadow="hover" class="chart-card">
          <LineChart title="任务创建趋势" subtitle="近 6 个月" :series="taskTrendSeries" :height="200" unit=" 个" />
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :lg="8">
        <el-card shadow="hover" class="chart-card">
          <TreemapChart title="长者疾病标签分布" subtitle="按档案标签统计" :items="diseaseItems" :height="200"
            unit=" 人" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>
<script setup>
import { ref, onMounted } from 'vue'
import request from '@/utils/request'
import LineChart from '@/components/LineChart.vue'
import DonutChart from '@/components/DonutChart.vue'
import TreemapChart from '@/components/TreemapChart.vue'

const stats = ref({})

const taskStatusItems = ref([])
const taskTrendSeries = ref([])
const diseaseItems = ref([])

async function fetchStats() {
  try {
    const res = await request.get('/api/community/dashboard/stats')
    stats.value = res.data ?? res
  } catch {
    stats.value = { totalElders: 0, joinedElders: 0, monthlyActivities: 0, taskCompletionRate: 0 }
  }
}

// 任务状态分布：取已有统计接口的四种计数，差额归入「其他」
async function fetchTaskStatus() {
  try {
    const res = await request.get('/api/community/tasks/statistics')
    const d = res.data ?? {}
    const items = [
      { name: '已完成', value: Number(d.completedCount) || 0 },
      { name: '待审核', value: Number(d.pendingCount) || 0 },
      { name: '进行中', value: Number(d.inProgressCount) || 0 }
    ]
    const rest = (Number(d.totalCount) || 0) - items.reduce((sum, it) => sum + it.value, 0)
    if (rest > 0) items.push({ name: '其他', value: rest })
    taskStatusItems.value = items
  } catch {
    taskStatusItems.value = []
  }
}

// 任务创建趋势：拉全量任务按 createdAt 归月（近 6 个月）
async function fetchTaskTrend() {
  try {
    const res = await request.get('/api/community/tasks/list', { params: { page: 1, pageSize: 999 } })
    const list = res.data?.records ?? []
    const now = new Date()
    const months = []
    for (let i = 5; i >= 0; i--) {
      const d = new Date(now.getFullYear(), now.getMonth() - i, 1)
      months.push({
        key: `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`,
        label: `${d.getMonth() + 1}月`,
        value: 0
      })
    }
    const byKey = {}
    months.forEach(m => { byKey[m.key] = m })
    list.forEach(t => {
      const key = String(t.createdAt || '').slice(0, 7)
      if (byKey[key]) byKey[key].value += 1
    })
    taskTrendSeries.value = [{ name: '新增任务', points: months.map(m => ({ label: m.label, value: m.value })) }]
  } catch {
    taskTrendSeries.value = []
  }
}

// 长者疾病标签分布：disease_tags 是逗号分隔字符串，拆开计数
async function fetchDiseaseTags() {
  try {
    const res = await request.get('/api/community/elder/list', { params: { page: 1, pageSize: 999 } })
    const list = res.data?.records ?? []
    const counter = {}
    list.forEach(elder => {
      String(elder.diseaseTags || '')
        .split(/[,，、;；]/)
        .map(tag => tag.trim())
        .filter(Boolean)
        .forEach(tag => { counter[tag] = (counter[tag] || 0) + 1 })
    })
    diseaseItems.value = Object.entries(counter).map(([name, value]) => ({ name, value }))
  } catch {
    diseaseItems.value = []
  }
}

onMounted(() => {
  fetchStats()
  fetchTaskStatus()
  fetchTaskTrend()
  fetchDiseaseTags()
})
</script>

<style scoped>
.dashboard-container { padding:20px; }
.page-title { margin-bottom:20px; font-size:22px; font-weight:600; }
.stat-row { margin-bottom:20px; }
.stat-card { border-radius:12px; border:1px solid #ebeef5; }
.stat-inner { display:flex; align-items:center; gap:16px; }
.stat-icon {
  width:54px; height:54px; border-radius:12px;
  display:flex; align-items:center; justify-content:center;
  font-size:26px; color:#fff; flex-shrink:0;
}
.stat-info { flex:1; min-width:0; }
.stat-label { margin:0; font-size:13px; color:#909399; white-space:nowrap; }
.stat-value { margin:4px 0 0; font-size:26px; font-weight:700; color:#303133; }
.card-header { display:flex; justify-content:space-between; align-items:center; }
.progress-value { font-size:18px; font-weight:700; color:#67c23a; }
.progress-card { border-radius:12px; margin-bottom:20px; }
.chart-row { margin-bottom:20px; }
.chart-card { border-radius:12px; }
.chart-row .el-col { margin-bottom:16px; }

.bg-blue { background:linear-gradient(135deg,#21ADB3,#1A8A8F); }
.bg-green { background:linear-gradient(135deg,#67c23a,#529b2e); }
.bg-orange { background:linear-gradient(135deg,#e6a23c,#d48806); }
.bg-purple { background:linear-gradient(135deg,#742AB1,#68269F); }
.bg-cyan { background:linear-gradient(135deg,#96DBDE,#21ADB3); }
.bg-success { background:linear-gradient(135deg,#52c41a,#389e0d); }
.bg-warning { background:linear-gradient(135deg,#faad14,#d48806); }
.bg-pink { background:linear-gradient(135deg,#f56c6c,#e03030); }
</style>