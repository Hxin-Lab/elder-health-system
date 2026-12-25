<template>
  <div class="health-detail-container">
    <el-row justify="space-between" align="middle" class="header-row">
      <el-col :span="12">
        <el-button text @click="$router.back()">
          <el-icon><ArrowLeft /></el-icon>
          返回
        </el-button>
        <h1 class="page-title">健康详情</h1>
      </el-col>
      <el-col :span="12" class="text-right">
        <el-radio-group v-model="timeRange" size="default" @change="fetchTrends">
          <el-radio-button :value="7">近7天</el-radio-button>
          <el-radio-button :value="30">近30天</el-radio-button>
        </el-radio-group>
      </el-col>
    </el-row>

    <el-card v-if="elderInfo" class="elder-summary-card" shadow="never">
      <el-row :gutter="16" align="middle">
        <el-col :xs="6" :sm="3">
          <el-avatar :size="56" :src="elderInfo.avatar">
            {{ elderInfo.name?.charAt(0) }}
          </el-avatar>
        </el-col>
        <el-col :xs="18" :sm="9">
          <div class="summary-text">
            <h2 class="summary-name">{{ elderInfo.name }}</h2>
            <p class="summary-meta">{{ elderInfo.age }}岁 · {{ elderInfo.gender === 'MALE' ? '男' : '女' }}</p>
          </div>
        </el-col>
        <el-col :xs="24" :sm="12" class="text-right">
          <el-tag
            :type="elderInfo.riskLevel === 'HIGH' ? 'danger' : elderInfo.riskLevel === 'MEDIUM' ? 'warning' : 'success'"
            size="default"
          >
            {{ elderInfo.riskLevel === 'HIGH' ? '高风险' : elderInfo.riskLevel === 'MEDIUM' ? '中等风险' : '低风险' }}
          </el-tag>
          <span class="summary-community">
            <el-icon><Location /></el-icon>
            {{ elderInfo.community || '未分配社区' }}
          </span>
        </el-col>
      </el-row>
    </el-card>

    <div v-if="loading" v-loading="loading" class="loading-wrapper" />

    <template v-else>
      <el-row :gutter="20" class="chart-row">
        <el-col :xs="24" :lg="timeRange === 30 ? 24 : 12" v-for="chart in trendCharts" :key="chart.type">
          <el-card class="chart-card" shadow="never">
            <template #header>
              <div class="chart-card-header">
                <span class="chart-card-title">
                  <el-icon :color="chart.color"><TrendCharts /></el-icon>
                  {{ chart.label }}
                </span>
                <el-tag size="small" type="info">近{{ timeRange }}天</el-tag>
              </div>
            </template>
            <TrendChart
              :data="chart.data"
              :type="chart.type"
              :height="220"
              :color="chart.color"
              :show-switch="false"
              :x-field="chart.xField"
              :y-field="chart.yField"
            />
          </el-card>
        </el-col>
      </el-row>

    </template>

  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import TrendChart from '@/components/TrendChart.vue'

const route = useRoute()
const router = useRouter()
const elderId = computed(() => route.params.elderId)

const timeRange = ref(7)
const loading = ref(false)
const elderInfo = ref(null)

const trendCharts = reactive([
  { type: 'blood_pressure', label: '血压趋势', color: '#21ADB3', unit: 'mmHg', yField: 'systolic', xField: 'recordedAt', average: null, data: [] },
  { type: 'blood_sugar', label: '血糖趋势', color: '#67C23A', unit: 'mmol/L', yField: 'bloodSugar', xField: 'recordedAt', average: null, data: [] },
  { type: 'heart_rate', label: '心率趋势', color: '#E6A23C', unit: 'bpm', yField: 'heartRate', xField: 'recordedAt', average: null, data: [] },
  { type: 'sleep', label: '睡眠趋势', color: '#742AB1', unit: '分钟', yField: 'totalMinutes', xField: 'sleepDate', average: null, data: [] },
  { type: 'activity', label: '活动趋势', color: '#21ADB3', unit: '步', yField: 'steps', xField: 'activityDate', average: null, data: [] }
])


function computeAverage(data, type) {
  if (!data || data.length === 0) return null
  if (type === 'blood_pressure') {
    const systolics = data.filter(d => d.systolic != null).map(d => d.systolic)
    const diastolics = data.filter(d => d.diastolic != null).map(d => d.diastolic)
    if (systolics.length === 0 || diastolics.length === 0) return null
    return `${(systolics.reduce((a,b)=>a+b,0)/systolics.length).toFixed(0)}/${(diastolics.reduce((a,b)=>a+b,0)/diastolics.length).toFixed(0)}`
  }
  if (type === 'sleep') {
    const vals = data.filter(d => d.totalMinutes != null).map(d => d.totalMinutes)
    return vals.length ? (vals.reduce((a,b)=>a+b,0)/vals.length/60).toFixed(1) + 'h' : null
  }
  if (type === 'activity') {
    const vals = data.filter(d => d.steps != null).map(d => d.steps)
    return vals.length ? Math.round(vals.reduce((a,b)=>a+b,0)/vals.length) + '步' : null
  }
  const vals = data.filter(d => d.value != null).map(d => d.value)
  return vals.length ? (vals.reduce((a,b)=>a+b,0)/vals.length).toFixed(1) : null
}

async function fetchElderInfo() {
  try {
    const res = await request.get(`/api/family/dashboard/elder/${elderId.value}`)
    if (res.code === 200) {
      elderInfo.value = res.data
    }
  } catch {}
}

async function fetchTrends() {
  loading.value = true
  try {
    const res = await request.get(`/api/family/dashboard/elder/${elderId.value}/trends`, {
      params: { days: timeRange.value }
    })
    if (res.code === 200 && res.data) {
      const trends = res.data
      const typeMap = { blood_pressure: 'BP', blood_sugar: 'GLU', heart_rate: 'HR', sleep: 'SLEEP', activity: 'ACTIVITY' }
      for (const chart of trendCharts) {
        chart.data = trends[typeMap[chart.type]] || []
        chart.average = computeAverage(chart.data, chart.type)
      }
    }
  } catch {
    ElMessage.error('获取健康趋势失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchElderInfo()
  fetchTrends()
})
</script>

<style scoped>
.health-detail-container {
  padding: 24px;
}
.header-row {
  margin-bottom: 20px;
}
.page-title {
  font-size: 24px;
  font-weight: 600;
  color: #303133;
  margin: 8px 0 0;
}
.text-right {
  text-align: right;
}
.elder-summary-card {
  margin-bottom: 20px;
  border-radius: 12px;
}
.summary-text {
  padding: 4px 0;
}
.summary-name {
  font-size: 20px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 4px;
}
.summary-meta {
  font-size: 14px;
  color: #909399;
  margin: 0;
}
.summary-community {
  font-size: 13px;
  color: #909399;
  margin-left: 12px;
  display: inline-flex;
  align-items: center;
  gap: 2px;
}
.loading-wrapper {
  min-height: 300px;
}
.loading-wrapper-sm {
  min-height: 120px;
}
.chart-row {
  margin-bottom: 20px;
}
.chart-card {
  margin-bottom: 20px;
  border-radius: 12px;
}
.chart-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.chart-card-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  display: flex;
  align-items: center;
  gap: 6px;
}
.compliance-card {
  border-radius: 12px;
  margin-bottom: 20px;
}
.empty-chart {
  padding: 20px 0;
}
.compliance-chart-container {
  overflow-x: auto;
}
.compliance-bar-wrapper {
  display: flex;
  gap: 16px;
  min-width: 600px;
  padding: 8px 0;
}
.compliance-bar-label {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}
.compliance-bar-column {
  width: 100%;
}
.compliance-bar-value {
  font-size: 12px;
  color: #606266;
  display: block;
  text-align: center;
  margin-bottom: 2px;
}
.compliance-bar-date {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}
</style>
