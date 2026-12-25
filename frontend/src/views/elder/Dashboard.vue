<template>
  <div class="dashboard-container">
    <el-row class="greeting-row" justify="space-between" align="middle">
      <el-col :span="16">
        <h1 class="greeting-text">
          您好，{{ userInfo.realName || '用户' }}
        </h1>
        <p class="date-text">{{ currentDate }}</p>
      </el-col>
      <el-col :span="8" class="text-right">
        <SosButton />
      </el-col>
    </el-row>

    <el-row>
      <el-col :span="9">
        <div class="grid-content ep-bg-purple-dark">
          <Announcements />
        </div>
      </el-col>
      <el-col :span="15">
        <el-row>
          <el-col :span="24">
            <!-- 血压、血糖等面板 -->
            <el-row :gutter="20" class="cards-row">
              <el-col :xs="16" :sm="10" :lg="7" v-for="card in dataCards" :key="card.type" :span="8" style="background: '#E9F7F7'">
                <DataCard :title="card.title" :value="card.value" :unit="card.unit" :status="card.status"
                  :loading="card.loading" @record="handleRecord(card.type)" @trend="handleTrend(card.type)"
                  @history="handleHistory(card.type)" 
                  :customStyle="{background: (card.isTodayUse?'rgb(121, 187, 255)':'rgb(253, 226, 226)')+' !important'}" />
              </el-col>
              <el-col :xs="16" :sm="10" :lg="7" :span="8">
                <DataCard title="病史" :customStyle="{ background: 'rgb(253, 226, 226) !important' }">
                  <template #value>
                    <div class="history-preview">
                      <span class="history-text" :class="{ 'is-empty': !elderProfile.diseaseTags }">
                        {{ elderProfile.diseaseTags || '暂无病史记录' }}
                      </span>
                    </div>
                  </template>
                  <template #actions>
                    <el-button size="small" type="primary" plain @click.stop="openHistoryRecord">录入</el-button>
                    <el-button size="small" plain @click.stop="openHistoryDetail">详情</el-button>
                  </template>
                </DataCard>
              </el-col>
            </el-row>
          </el-col>
          <el-col :span="24">
            <!-- 近 7 次健康趋势 -->
            <el-row :gutter="20" class="chart-row">
              <el-col :xs="24" :sm="12">
                <el-card shadow="never" class="chart-card">
                  <LineChart title="活动步数趋势" subtitle="最近 7 次记录" :series="activitySeries" :height="200"
                    unit=" 步" />
                </el-card>
              </el-col>
              <el-col :xs="24" :sm="12">
                <el-card shadow="never" class="chart-card">
                  <DonutChart title="睡眠时长构成" subtitle="最近记录汇总" :items="sleepItems" :height="200"
                    unit=" 小时" center-title="合计" />
                </el-card>
              </el-col>
            </el-row>
          </el-col>
          <el-col :span="24">
            <!-- 快捷入口按钮 -->
            <el-row class="quick-links-row">
              <el-col :span="24">
                <h2 class="section-title">快捷入口</h2>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :xs="8" :sm="6" :lg="4" v-for="link in quickLinks" :key="link.title">
                <el-card class="quick-link-card" :body-style="{ padding: '20px' }" shadow="hover"
                  @click="navigateTo(link.path)">
                  <div class="quick-link-content">
                    <el-icon :size="32" :color="link.color">
                      <component :is="link.icon" />
                    </el-icon>
                    <span class="quick-link-title">{{ link.title }}</span>
                  </div>
                </el-card>
              </el-col>
            </el-row>
          </el-col>
        </el-row>

      </el-col>
    </el-row>

    <!-- 录入弹窗 -->
    <el-dialog v-model="recordDialog" :title="'记录' + dataCards.find(c => c.type === recordType)?.title" width="360px"
      align-center>
      <el-form label-width="80px" size="small">
        <template v-if="recordType === 'blood_pressure'">
          <el-alert type="info" :closable="false" show-icon title="正常参考值：收缩压 90-139 mmHg / 舒张压 60-89 mmHg"
            style="margin-bottom:12px" />
          <el-form-item label="收缩压"><el-input v-model="recordSystolic" type="number"
              placeholder="收缩压 mmHg" /></el-form-item>
          <el-form-item label="舒张压"><el-input v-model="recordDiastolic" type="number"
              placeholder="舒张压 mmHg" /></el-form-item>
        </template>
        <el-form-item v-else-if="recordType === 'blood_sugar'" label="血糖值">
          <el-alert type="info" :closable="false" show-icon title="正常参考值：空腹 3.9-6.1 mmol/L"
            style="margin-bottom:12px" />
          <el-input v-model="recordSugar" type="number" step="0.1" placeholder="mmol/L" />
        </el-form-item>
        <el-form-item v-else-if="recordType === 'heart_rate'" label="心率">
          <el-alert type="info" :closable="false" show-icon title="正常参考值：60-100 次/分" style="margin-bottom:12px" />
          <el-input v-model="recordHeartRate" type="number" placeholder="次/分" />
        </el-form-item>
        <template v-else-if="recordType === 'sleep'">
          <el-alert type="info" :closable="false" show-icon title="正常参考值：成年人 7-9 小时" style="margin-bottom:12px" />
          <el-form-item label="总睡眠">
            <el-input v-model="recordValue" type="number" step="0.5" placeholder="小时" />
          </el-form-item>
          <el-row :gutter="12">
            <el-col :span="12">
              <el-form-item label="深睡">
                <el-input v-model="sleepDeep" type="number" step="0.1" placeholder="小时" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="浅睡">
                <el-input v-model="sleepLight" type="number" step="0.1" placeholder="小时" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-form-item label="质量">
            <el-radio-group v-model="sleepQuality">
              <el-radio value="EXCELLENT">优</el-radio>
              <el-radio value="GOOD">良</el-radio>
              <el-radio value="FAIR">中</el-radio>
              <el-radio value="POOR">差</el-radio>
            </el-radio-group>
          </el-form-item>
        </template>
        <template v-else-if="recordType === 'activity'">
          <el-alert type="info" :closable="false" show-icon title="正常参考值：每天6000步以上" style="margin-bottom:12px" />
          <el-form-item label="运动类型">
            <el-radio-group v-model="activityType">
              <el-radio value="WALK">散步</el-radio>
              <el-radio value="TAICHI">太极</el-radio>
              <el-radio value="DANCE">广场舞</el-radio>
              <el-radio value="OTHER">其他</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-row :gutter="12">
            <el-col :span="12">
              <el-form-item label="步数">
                <el-input v-model="recordValue" type="number" step="100" placeholder="步数" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="时长">
                <el-input v-model="activityMinutes" type="number" step="5" placeholder="分钟" />
              </el-form-item>
            </el-col>
          </el-row>
        </template>
        <el-form-item v-else label="数值">
          <el-input v-model="recordValue" placeholder="请输入数值" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="recordDialog = false">取消</el-button>
        <el-button size="small" type="primary" @click="submitRecord">保存</el-button>
      </template>
    </el-dialog>

    <!-- 趋势弹窗 -->
    <el-dialog v-model="trendDialog"
      :title="'近7天' + (trendType === 'blood_pressure' ? '血压' : trendType === 'blood_sugar' ? '血糖' : trendType === 'heart_rate' ? '心率' : '') + '趋势'"
      width="480px" align-center>
      <div v-loading="trendLoading">
        <div v-if="trendData.length === 0 && !trendLoading" style="text-align:center;padding:30px 0;color:#909399">
          暂无趋势数据
        </div>
        <!-- 折线图 -->
        <svg v-if="trendData.length > 0" :viewBox="'0 0 ' + chartW + ' ' + chartH" style="width:100%;height:200px">
          <defs>
            <linearGradient id="lineGrad" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stop-color="#21ADB3" stop-opacity="0.15" />
              <stop offset="100%" stop-color="#21ADB3" stop-opacity="0.02" />
            </linearGradient>
          </defs>
          <!-- 网格线 -->
          <line v-for="i in 4" :key="'g' + i" :x1="pad" :y1="pad + (chartH - pad * 2) / 4 * i" :x2="chartW - pad"
            :y2="pad + (chartH - pad * 2) / 4 * i" stroke="#f0f0f0" stroke-width="1" />
          <!-- 面积 -->
          <path :d="areaPath" fill="url(#lineGrad)" />
          <!-- 折线 -->
          <path :d="linePath" fill="none" stroke="#21ADB3" stroke-width="2" stroke-linejoin="round" />
          <!-- 数据点 -->
          <circle v-for="(p, i) in points" :key="'p' + i" :cx="p.x" :cy="p.y" r="4" fill="#fff" stroke="#21ADB3"
            stroke-width="2" />
          <!-- 标签 -->
          <text v-for="(p, i) in points" :key="'t' + i" :x="p.x" y="195" text-anchor="middle" font-size="10"
            fill="#909399">{{
              p.label }}</text>
          <text v-for="(p, i) in points" :key="'v' + i" :x="p.x" :y="p.y - 10" text-anchor="middle" font-size="11"
            fill="#303133">{{ p.val }}</text>
        </svg>
      </div>
    </el-dialog>

    <!-- 历史记录弹窗 -->
    <el-dialog v-model="historyDialog"
      :title="(historyType === 'blood_pressure' ? '血压' : historyType === 'blood_sugar' ? '血糖' : historyType === 'heart_rate' ? '心率' : historyType === 'sleep' ? '睡眠' : historyType === 'activity' ? '活动' : '') + '历史记录'"
      width="500px" align-center>
      <div v-loading="historyLoading" style="min-height:200px">
        <div v-if="historyList.length === 0 && !historyLoading" style="text-align:center;padding:40px 0;color:#909399">
          暂无记录
        </div>
        <div v-for="(item, idx) in historyList" :key="idx" class="history-item">
          <span class="trend-date">{{ item.recordedAt || item.sleepDate || item.activityDate ? new Date(item.recordedAt
            ||
            item.sleepDate ||
            item.activityDate).toLocaleString('zh-CN', {
              month: 'short', day: 'numeric',
              hour: '2-digit', minute: '2-digit'
            }) :
            '-'
          }}</span>
          <span class="trend-value">
            <template v-if="item.type === 'BP' || item.systolic">{{ item.systolic }}/{{ item.diastolic }} <span
                class="trend-unit">mmHg</span></template>
            <template v-else-if="item.type === 'GLU' || item.bloodSugar != null">{{ item.bloodSugar }} <span
                class="trend-unit">mmol/L</span></template>
            <template v-else-if="item.type === 'HR' || item.heartRate">{{ item.heartRate }} <span
                class="trend-unit">次/分</span></template>
            <template v-else-if="item.totalMinutes != null">{{ (item.totalMinutes / 60).toFixed(1) }}<span
                class="trend-unit">小时</span> <span v-if="item.deepMinutes != null">(深睡{{ (item.deepMinutes /
                  60).toFixed(1) }})</span></template>
            <template v-else-if="item.steps != null">{{ item.steps }}<span class="trend-unit">步</span> {{
              { WALK: '散步', TAICHI: '太极', DANCE: '广场舞', OTHER: '其他' }[item.activityType] || '' }} {{
                item.durationMinutes ?
                  item.durationMinutes + '分钟' : '' }}</template>
            <template v-else>{{ item.value || '-' }}</template>
          </span>
          <el-tag v-if="item.evaluation || item.quality"
            :type="item.evaluation === 'HIGH' ? 'danger' : item.quality === 'POOR' ? 'danger' : item.quality === 'FAIR' ? 'warning' : 'success'"
            size="small">{{ {
              EXCELLENT: '优', GOOD: '良', FAIR: '中', POOR: '差', NORMAL: '正常', HIGH: '偏高', LOW: '偏低'
            }[item.evaluation ||
              item.quality] || item.evaluation || item.quality }}</el-tag>
        </div>
        <el-pagination v-if="historyTotal > historyPageSize" v-model:current-page="historyPage"
          :page-size="historyPageSize" :total="historyTotal" layout="prev, pager, next" size="small"
          style="margin-top:12px;justify-content:center" @current-change="fetchHistory" />
      </div>
    </el-dialog>

    <!-- 病史录入弹窗 -->
    <el-dialog v-model="historyRecordDialog" title="录入病史" width="420px" align-center>
      <el-form label-width="60px" size="small">
        <el-form-item label="病史">
          <el-input v-model="historyForm" type="textarea" :rows="5" maxlength="500" show-word-limit
            placeholder="如：高血压史10年，糖尿病史5年，每日服药" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="historyRecordDialog = false">取消</el-button>
        <el-button size="small" type="primary" :loading="historySubmitting" @click="submitHistory">保存</el-button>
      </template>
    </el-dialog>

    <!-- 病史详情弹窗 -->
    <el-dialog v-model="historyDetailDialog" title="病史详情" width="420px" align-center>
      <template v-if="elderProfile.diseaseTags">
        <p class="history-detail-text">{{ elderProfile.diseaseTags }}</p>
        <p v-if="elderProfile.updatedAt" class="history-detail-time">更新时间：{{ elderProfile.updatedAt }}</p>
      </template>
      <el-empty v-else description="暂无病史记录" :image-size="80" />
      <template #footer>
        <el-button size="small" @click="historyDetailDialog = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { Bell, Calendar, List, Notification } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { getUser } from '@/utils/auth'
import SosButton from '@/components/SosButton.vue'
import DataCard from '@/components/DataCard.vue'
import LineChart from '@/components/LineChart.vue'
import DonutChart from '@/components/DonutChart.vue'
import Announcements from '@/views/elder/Announcements.vue'
import { shortDate } from '@/utils/chartTheme'

const router = useRouter()
const userInfo = ref(getUser() || {})

const currentDate = computed(() => {
  const now = new Date()
  const opts = { year: 'numeric', month: 'long', day: 'numeric', weekday: 'long' }
  return now.toLocaleDateString('zh-CN', opts)
})

const dataCards = reactive([
  { type: 'blood_pressure', title: '血压', value: '--', unit: 'mmHg', status: 'normal', loading: false, isTodayUse: false },
  { type: 'blood_sugar', title: '血糖', value: '--', unit: 'mmol/L', status: 'normal', loading: false, isTodayUse: false },
  { type: 'heart_rate', title: '心率', value: '--', unit: 'bpm', status: 'normal', loading: false, isTodayUse: false },
  { type: 'sleep', title: '睡眠', value: '--', unit: '小时', status: 'normal', loading: false, isTodayUse: false },
  { type: 'activity', title: '活动', value: '--', unit: '步', status: 'normal', loading: false, isTodayUse: false }
])

const quickLinks = [
  { title: '公告', icon: Notification, path: '/elder/announcements', color: '#21ADB3' },
  { title: '活动', icon: Calendar, path: '/elder/activities', color: '#67C23A' },
  { title: '服务任务', icon: List, path: '/elder/tasks', color: '#E6A23C' }
]

const typeLabels = {
  blood_pressure: '血压',
  blood_sugar: '血糖',
  heart_rate: '心率',
  sleep: '睡眠',
  activity: '活动'
}

async function fetchLatestVital(type) {
  const card = dataCards.find(c => c.type === type)
  if (!card) return
  card.loading = true
  try {
    let res
    if (type === 'sleep') {
      res = await request.get('/api/elder/sleep/latest')
    } else if (type === 'activity') {
      res = await request.get('/api/elder/activity/today')
    } else {
      res = await request.get(`/api/elder/vital-signs/latest/${type}`)
    }
    if (res && res.code === 200 && res.data) {
      const d = type === 'activity' ? (Array.isArray(res.data) ? res.data[0] : res.data) : res.data
      if (type === 'blood_pressure') {
        card.value = `${d.systolic || '--'}/${d.diastolic || '--'}`
      } else if (type === 'sleep') {
        card.value = d.totalMinutes != null ? (d.totalMinutes / 60).toFixed(1) : '--'
        card.unit = '小时'
      } else if (type === 'activity') {
        card.value = d?.steps != null ? d.steps.toLocaleString() : '--'
        card.unit = '步'
      } else {
        card.value = d.value != null ? d.value : '--'
      }
      card.evaluation = d.evaluation || d.quality || ''
      card.isTodayUse = d.isTodayUse || false
      card.status = d.status || d.quality === 'EXCELLENT' || d.quality === 'GOOD' ? 'normal' : 'warning'
    } else {
      card.value = '--'
      card.status = 'normal'
    }
  } catch {
    card.value = '--'
    card.status = 'error'
  } finally {
    card.loading = false
  }
}

function fetchAllVitals() {
  dataCards.forEach(card => fetchLatestVital(card.type))
}

// 记录数据弹窗
const recordDialog = ref(false)
const recordType = ref('')
const recordValue = ref('')
const recordSystolic = ref('')
const recordDiastolic = ref('')
const recordSugar = ref('')
const recordHeartRate = ref('')

function handleRecord(type) {
  recordType.value = type
  recordValue.value = ''
  recordSystolic.value = ''
  recordDiastolic.value = ''
  recordSugar.value = ''
  recordHeartRate.value = ''
  sleepDeep.value = ''
  sleepLight.value = ''
  sleepQuality.value = 'GOOD'
  activityType.value = 'WALK'
  activityMinutes.value = 30
  submittingRecord.value = false
  recordDialog.value = true
}

const submittingRecord = ref(false)
const sleepDeep = ref('')
const sleepLight = ref('')
const sleepQuality = ref('GOOD')
const activityType = ref('WALK')
const activityMinutes = ref(30)

async function submitRecord() {
  if (submittingRecord.value) return
  submittingRecord.value = true
  try {
    const params = { type: recordType.value }
    if (recordType.value === 'blood_pressure') {
      params.type = 'BP'
      params.systolic = parseInt(recordSystolic.value)
      params.diastolic = parseInt(recordDiastolic.value)
      params.value = `${params.systolic}/${params.diastolic}`
    } else if (recordType.value === 'blood_sugar') {
      params.type = 'GLU'
      params.bloodSugar = parseFloat(recordSugar.value)
      params.value = params.bloodSugar + ''
    } else if (recordType.value === 'heart_rate') {
      params.type = 'HR'
      params.heartRate = parseInt(recordHeartRate.value)
      params.value = params.heartRate + ''
    } else if (recordType.value === 'sleep') {
      const totalMin = Math.round(parseFloat(recordValue.value || 0) * 60)
      await request.post('/api/elder/sleep', {
        sleepDate: new Date().toISOString().split('T')[0],
        totalMinutes: totalMin,
        deepMinutes: Math.round(parseFloat(sleepDeep.value || 0) * 60),
        lightMinutes: Math.round(parseFloat(sleepLight.value || 0) * 60),
        quality: sleepQuality.value
      })
      ElMessage.success('记录成功')
      recordDialog.value = false
      fetchAllVitals()
      return
    } else if (recordType.value === 'activity') {
      const steps = parseInt(recordValue.value || 0)
      await request.post('/api/elder/activity', {
        activityDate: new Date().toISOString().split('T')[0],
        activityType: activityType.value,
        durationMinutes: parseInt(activityMinutes.value) || 30,
        steps: steps,
        calories: 0,
        targetMet: steps >= 6000 ? 1 : 0
      })
      ElMessage.success('记录成功')
      recordDialog.value = false
      fetchAllVitals()
      return
    } else {
      params.value = recordValue.value
    }
    await request.post('/api/elder/vital-signs', params)
    ElMessage.success('记录成功')
    recordDialog.value = false
    fetchAllVitals()
  } catch { ElMessage.error('保存失败') }
  finally { submittingRecord.value = false }
}

// 趋势弹窗
const trendDialog = ref(false)
const trendType = ref('')
const trendData = ref([])
const trendLoading = ref(false)
const chartW = 460, chartH = 200, pad = 40

const points = computed(() => {
  const data = trendData.value.slice(0, 14).reverse()
  const vals = data.map(d => {
    if (trendType.value === 'blood_pressure') {
      const s = parseInt(d.systolic) || 0
      const dia = parseInt(d.diastolic) || 0
      return (s + dia) / 2
    }
    if (trendType.value === 'blood_sugar') return parseFloat(d.bloodSugar) || 0
    if (trendType.value === 'heart_rate') return parseInt(d.heartRate) || 0
    if (trendType.value === 'sleep') return (d.totalMinutes || 0) / 60
    if (trendType.value === 'activity') return d.steps || 0
    return parseFloat(d.value) || 0
  })
  const max = Math.max(...vals, 1) * 1.2
  const min = 0
  const plotW = chartW - pad * 2
  const plotH = chartH - pad * 2
  return data.map((d, i) => ({
    x: pad + (i / (data.length - 1 || 1)) * plotW,
    y: pad + plotH - ((vals[i] - min) / (max - min)) * plotH,
    label: d.recordedAt ? new Date(d.recordedAt).toLocaleDateString('zh-CN', { month: 'short', day: 'numeric' }).replace(/月/g, '/').replace(/日/g, '') : '',
    val: trendType.value === 'blood_pressure' ? (d.systolic + '/' + d.diastolic) : trendType.value === 'sleep' ? ((d.totalMinutes || 0) / 60 + 'h') : trendType.value === 'activity' ? (d.steps || 0) : (d.value || '')
  }))
})

const linePath = computed(() => {
  return points.value.map((p, i) => `${i === 0 ? 'M' : 'L'} ${p.x} ${p.y}`).join(' ')
})

const areaPath = computed(() => {
  if (points.value.length === 0) return ''
  const pts = points.value
  return linePath.value + ` L ${pts[pts.length - 1].x} ${chartH - pad} L ${pts[0].x} ${chartH - pad} Z`
})

async function handleTrend(type) {
  trendType.value = type
  trendData.value = []
  trendDialog.value = true
  trendLoading.value = true
  try {
    let res
    if (type === 'sleep') {
      res = await request.get('/api/elder/sleep/trend', { params: { days: 7 } })
    } else if (type === 'activity') {
      res = await request.get('/api/elder/activity/trend', { params: { days: 7 } })
    } else {
      const apiType = { blood_pressure: 'BP', blood_sugar: 'GLU', heart_rate: 'HR' }[type] || type
      res = await request.get(`/api/elder/vital-signs/trend/${apiType}`, { params: { days: 7 } })
    }
    trendData.value = res.data ?? []
  } catch { trendData.value = [] }
  finally { trendLoading.value = false }
}

// 历史记录弹窗
const historyDialog = ref(false)
const historyType = ref('')
const historyList = ref([])
const historyLoading = ref(false)
const historyPage = ref(1)
const historyPageSize = ref(10)
const historyTotal = ref(0)
let historyApiType = ''

// 缓存全部数据
let historyAllData = []

async function fetchHistory() {
  historyLoading.value = true
  try {
    let res
    if (historyApiType === 'sleep') {
      res = await request.get('/api/elder/sleep/trend', { params: { days: 30 } })
    } else if (historyApiType === 'activity') {
      res = await request.get('/api/elder/activity/trend', { params: { days: 30 } })
    } else {
      res = await request.get('/api/elder/vital-signs/history', { params: { type: historyApiType, page: historyPage.value, pageSize: historyPageSize.value } })
    }
    const d = res.data ?? res
    if (historyApiType === 'sleep' || historyApiType === 'activity') {
      historyAllData = Array.isArray(d) ? d : []
      historyTotal.value = historyAllData.length
      const start = (historyPage.value - 1) * historyPageSize.value
      historyList.value = historyAllData.slice(start, start + historyPageSize.value)
    } else {
      historyList.value = d.records ?? d.list ?? d ?? []
      historyTotal.value = d.total ?? historyList.value.length
    }
  } catch { historyList.value = []; historyTotal.value = 0 }
  finally { historyLoading.value = false }
}

async function handleHistory(type) {
  historyType.value = type
  historyApiType = type
  historyPage.value = 1
  historyDialog.value = true
  fetchHistory()
}

// 近 7 次健康趋势图表
const MAX_POINTS = 7
const activityTrend = ref([])
const sleepTrend = ref([])

async function fetchHealthTrends() {
  try {
    const [actRes, sleepRes] = await Promise.all([
      request.get('/api/elder/activity/trend', { params: { days: 90 } }),
      request.get('/api/elder/sleep/trend', { params: { days: 90 } })
    ])
    activityTrend.value = Array.isArray(actRes.data) ? actRes.data : []
    sleepTrend.value = Array.isArray(sleepRes.data) ? sleepRes.data : []
  } catch {
    activityTrend.value = []
    sleepTrend.value = []
  }
}

const activitySeries = computed(() => {
  const rows = activityTrend.value.slice(0, MAX_POINTS).reverse()
  return [{ name: '步数', points: rows.map(r => ({ label: shortDate(r.activityDate), value: r.steps || 0 })) }]
})

const sleepItems = computed(() => {
  const rows = sleepTrend.value.slice(0, MAX_POINTS)
  if (!rows.length) return []
  const sumOf = key => rows.reduce((acc, r) => acc + (Number(r[key]) || 0), 0)
  const deep = sumOf('deepMinutes') / 60
  const light = sumOf('lightMinutes') / 60
  const other = Math.max(0, sumOf('totalMinutes') / 60 - deep - light)
  const items = [
    { name: '深睡', value: Math.round(deep * 10) / 10 },
    { name: '浅睡', value: Math.round(light * 10) / 10 }
  ]
  if (other > 0.05) items.push({ name: '其他', value: Math.round(other * 10) / 10 })
  return items.filter(it => it.value > 0)
})

// 病史卡片
const elderProfile = ref({ diseaseTags: '', updatedAt: '' })
const historyRecordDialog = ref(false)
const historyDetailDialog = ref(false)
const historyForm = ref('')
const historySubmitting = ref(false)

async function fetchElderProfile() {
  try {
    const res = await request.get('/api/elder/profile/disease-tags')
    elderProfile.value = res.data ?? { diseaseTags: '', updatedAt: '' }
  } catch {
    elderProfile.value = { diseaseTags: '', updatedAt: '' }
  }
}

function openHistoryRecord() {
  historyForm.value = elderProfile.value.diseaseTags || ''
  historyRecordDialog.value = true
}

function openHistoryDetail() {
  historyDetailDialog.value = true
}

async function submitHistory() {
  if (historySubmitting.value) return
  historySubmitting.value = true
  try {
    await request.put('/api/elder/profile/disease-tags', { diseaseTags: historyForm.value })
    ElMessage.success('保存成功')
    historyRecordDialog.value = false
    fetchElderProfile()
  } catch {
    ElMessage.error('保存失败')
  } finally {
    historySubmitting.value = false
  }
}

function navigateTo(path) {
  if (path) router.push(path)
  else if (path === null) showProfile.value = true
}

onMounted(() => {
  fetchAllVitals()
  fetchElderProfile()
  fetchHealthTrends()
})
</script>

<style scoped>
.dashboard-container {
  padding: 24px;
}

.greeting-row {
  margin-bottom: 24px;
}

.greeting-text {
  font-size: 28px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 8px;
}

.date-text {
  font-size: 14px;
  color: #909399;
  margin: 0;
}

.text-right {
  text-align: right;
}

.cards-row {
  margin-bottom: 20px;
  margin-top: 20px;
}

.chart-row .el-col {
  margin-bottom: 16px;
}

.chart-card {
  border-radius: 12px;
  height: 100%;
}

.cards-row .el-col {
  margin-bottom: 16px;
}

.section-title {
  font-size: 20px;
  font-weight: 500;
  color: #303133;
  margin: 0 0 16px;
}

.quick-links-row {
  margin-bottom: 12px;
}

.quick-link-card {
  cursor: pointer;
  border-radius: 12px;
  transition: transform 0.2s;
}

.quick-link-card:hover {
  transform: translateY(-4px);
}

.quick-link-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
}

.quick-link-title {
  font-size: 16px;
  font-weight: 500;
  color: #303133;
}

.trend-item,
.history-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 0;
  border-bottom: 1px solid #f0f0f0;
  font-size: 14px;
}

.trend-date {
  color: #909399;
  min-width: 80px;
}

.trend-value {
  flex: 1;
  font-weight: 500;
  color: #303133;
}

.trend-unit {
  font-size: 11px;
  color: #909399;
  font-weight: 400;
}

/* 病史卡片：与体征卡片等高，内容一排显示、超出省略 */
.history-preview {
  height: 38px;
  display: flex;
  align-items: center;
}

.history-text {
  width: 100%;
  font-size: 14px;
  color: #303133;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.history-text.is-empty {
  color: #c0c4cc;
}

.history-detail-text {
  margin: 0;
  font-size: 14px;
  line-height: 1.7;
  color: #303133;
  white-space: pre-wrap;
  word-break: break-word;
}

.history-detail-time {
  margin: 12px 0 0;
  font-size: 12px;
  color: #909399;
}
</style>
