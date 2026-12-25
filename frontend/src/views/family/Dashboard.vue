<template>
  <div class="family-dashboard-container">
    <el-row justify="space-between" align="middle" class="selector-row">
      <el-col :xs="24" :sm="16">
        <div class="elder-selector-wrapper">
          <span class="selector-label">选择老人</span>
          <el-select
            v-model="currentElderId"
            placeholder="请选择要查看的老人"
            size="large"
            style="width: 260px"
            @change="onElderChange"
          >
            <el-option
              v-for="elder in elders"
              :key="elder.id"
              :label="elder.name"
              :value="elder.id"
            >
              <div class="elder-option-item">
                <span>{{ elder.name }}</span>
                <el-tag
                  size="small"
                  :type="elder.relation === '本人' ? 'primary' : 'success'"
                  class="relation-tag"
                >
                  {{ elder.relation }}
                </el-tag>
              </div>
            </el-option>
          </el-select>
        </div>
      </el-col>
      <el-col :xs="24" :sm="8" class="text-right">
        <el-button type="default" @click="$router.push('/family/bindings')">
          管理绑定
        </el-button>
      </el-col>
    </el-row>

    <!-- 长者信息 Card -->
    <el-card v-if="elderInfo" class="elder-info-card" shadow="hover">
      <el-row :gutter="20" align="middle">
        <el-col :xs="24" :sm="6" class="elder-avatar-col">
          <el-avatar
            :size="80"
            :src="elderInfo.avatar"
            class="elder-avatar"
          >
            {{ elderInfo.name?.charAt(0) }}
          </el-avatar>
        </el-col>
        <el-col :xs="12" :sm="8">
          <div class="elder-detail-info">
            <h2 class="elder-name">{{ elderInfo.name }}</h2>
            <p class="elder-meta">
              <span>{{ elderInfo.age }}岁</span>
              <el-divider direction="vertical" />
              <span>{{ elderInfo.gender === 'MALE' ? '男' : '女' }}</span>
            </p>
            <p class="elder-meta">
              <el-icon><Location /></el-icon>
              {{ elderInfo.community || '未分配社区' }}
            </p>
          </div>
        </el-col>
        <el-col :xs="12" :sm="10" class="text-right">
          <el-tag
            :type="riskBadgeType"
            size="large"
            class="risk-badge"
          >
            {{ elderInfo.riskLevel === 'HIGH' ? '高风险' : elderInfo.riskLevel === 'MEDIUM' ? '中等风险' : '低风险' }}
          </el-tag>
          <div class="elder-contact-info">
            <p v-if="elderInfo.address">
              <el-icon><HomeFilled /></el-icon>
              {{ elderInfo.address }}
            </p>
            <p v-if="elderInfo.emergencyContact">
              <el-icon><Phone /></el-icon>
              {{ elderInfo.emergencyContact }} ({{ elderInfo.emergencyPhone || '' }})
            </p>
          </div>
        </el-col>
      </el-row>
    </el-card>

    <!-- 健康数据 Cards -->
    <el-row :gutter="20" class="health-cards-row">
      <el-col :xs="24" :sm="8" v-for="card in healthCards" :key="card.type">
        <DataCard
          :title="card.title"
          :value="card.value"
          :unit="card.unit"
          :status="card.status"
          :loading="card.loading"
          @record="handleRecord(card.type)"
          @trend="handleViewTrend"
          @history="handleHistory(card.type)"
        />
      </el-col>
    </el-row>

    <!-- 健康趋势图表 -->
    <el-row :gutter="20" class="chart-row">
      <el-col :xs="24" :lg="12">
        <el-card shadow="never" class="chart-card">
          <LineChart title="体征趋势" :subtitle="vitalSubtitle" :series="vitalSeries" :height="220" :unit="vitalUnit">
            <template #extra>
              <el-radio-group v-model="vitalType" size="small">
                <el-radio-button value="BP">血压</el-radio-button>
                <el-radio-button value="GLU">血糖</el-radio-button>
                <el-radio-button value="HR">心率</el-radio-button>
              </el-radio-group>
            </template>
          </LineChart>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="never" class="chart-card">
          <DonutChart title="睡眠时长构成" subtitle="最近记录汇总" :items="sleepItems" :height="200" unit=" 小时"
            center-title="合计" />
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="never" class="chart-card">
          <TreemapChart title="活动类型分布" :subtitle="activitySubtitle" :items="activityItems" :height="200"
            :unit="activityUnit" />
        </el-card>
      </el-col>
    </el-row>

    <!-- 最近通知 -->
    <el-card class="recent-alerts-card" shadow="never">
      <template #header>
        <el-row justify="space-between" align="middle">
          <span class="card-header-title">
            <el-icon><Bell /></el-icon>
            最近通知
          </span>
          <el-button text type="primary" @click="$router.push('/family/risks')">
            查看全部
          </el-button>
        </el-row>
      </template>
      <div v-if="recentItems.length === 0" class="empty-alerts">
        <el-empty description="暂无通知" :image-size="80" />
      </div>
      <div v-else class="alert-list">
        <div
          v-for="item in recentItems"
          :key="item.key"
          class="alert-item"
          :class="{ 'alert-unread': !item.isRead }"
          @click="handleItemClick(item)"
        >
          <el-icon
            :size="20"
            :color="itemTypeColor(item.type)"
            class="alert-type-icon"
          >
            <component :is="alertIconMap[item.type] || Bell" />
          </el-icon>
          <div class="alert-content">
            <div class="alert-title-row">
              <span class="alert-title">{{ item.title }}</span>
              <el-tag :type="itemTagType(item)" size="small">{{ itemTagLabel(item) }}</el-tag>
            </div>
            <p class="alert-desc">{{ item.content }}</p>
            <span class="alert-time">{{ formatTime(item.time) }}</span>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 快捷操作 -->
    <el-row class="quick-actions-row">
      <el-col :span="24">
        <h3 class="section-title">快捷操作</h3>
      </el-col>
    </el-row>
    <el-row :gutter="16">
      <el-col :xs="12" :sm="6" v-for="action in quickActions" :key="action.title">
        <el-card
          class="quick-action-card"
          shadow="hover"
          :body-style="{ padding: '16px' }"
          @click="navigateTo(action.path)"
        >
          <div class="quick-action-content">
            <el-icon :size="28" :color="action.color">
              <component :is="action.icon" />
            </el-icon>
            <span class="quick-action-title">{{ action.title }}</span>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- SOS求助 Card -->
    <el-card
      class="sos-emergency-card"
      shadow="hover"
      :body-style="{ padding: '16px' }"
      @click="handleSosCall"
    >
      <div class="sos-content">
        <el-icon :size="40" color="#F56C6C"><WarningFilled /></el-icon>
        <div class="sos-text">
          <span class="sos-title">紧急求助</span>
          <span class="sos-desc">如遇紧急情况，请立即联系社区或拨打急救电话</span>
        </div>
      </div>
    </el-card>

    <!-- 录入弹窗 -->
    <el-dialog v-model="recordDialog" :title="'记录' + (recordType==='blood_pressure'?'血压':recordType==='blood_sugar'?'血糖':recordType==='heart_rate'?'心率':recordType==='sleep'?'睡眠':'活动')" width="380px" align-center>
      <template v-if="recordType === 'blood_pressure'">
        <el-alert type="info" :closable="false" show-icon title="正常参考值：收缩压 90-139 / 舒张压 60-89 mmHg" style="margin-bottom:12px" />
        <el-form label-width="80px"><el-form-item label="收缩压"><el-input v-model.number="recBp.sys" placeholder="mmHg" /></el-form-item><el-form-item label="舒张压"><el-input v-model.number="recBp.dia" placeholder="mmHg" /></el-form-item></el-form>
      </template>
      <template v-else-if="recordType === 'blood_sugar'">
        <el-alert type="info" :closable="false" show-icon title="正常参考值：空腹 3.9-6.1 mmol/L" style="margin-bottom:12px" />
        <el-form label-width="80px"><el-form-item label="血糖值"><el-input v-model.number="recSugar" placeholder="mmol/L" /></el-form-item></el-form>
      </template>
      <template v-else-if="recordType === 'heart_rate'">
        <el-alert type="info" :closable="false" show-icon title="正常参考值：60-100 次/分" style="margin-bottom:12px" />
        <el-form label-width="80px"><el-form-item label="心率"><el-input v-model.number="recHr" placeholder="次/分" /></el-form-item></el-form>
      </template>
      <template v-else-if="recordType === 'sleep'">
        <el-alert type="info" :closable="false" show-icon title="正常参考值：成年人 7-9 小时" style="margin-bottom:12px" />
        <el-form label-width="80px">
          <el-form-item label="总睡眠"><el-input v-model.number="recSleepHour" placeholder="小时" /></el-form-item>
          <el-row :gutter="12"><el-col :span="12"><el-form-item label="深睡"><el-input v-model.number="recSleepDeep" placeholder="小时" /></el-form-item></el-col><el-col :span="12"><el-form-item label="浅睡"><el-input v-model.number="recSleepLight" placeholder="小时" /></el-form-item></el-col></el-row>
          <el-form-item label="质量"><el-select v-model="recSleepQuality" style="width:100%"><el-option label="优" value="EXCELLENT"/><el-option label="良" value="GOOD"/><el-option label="中" value="FAIR"/><el-option label="差" value="POOR"/></el-select></el-form-item>
        </el-form>
      </template>
      <template v-else-if="recordType === 'activity'">
        <el-form label-width="80px">
          <el-form-item label="类型"><el-select v-model="recActType" style="width:100%"><el-option label="散步" value="WALK"/><el-option label="跑步" value="RUN"/><el-option label="太极" value="TAIJI"/><el-option label="广场舞" value="DANCE"/><el-option label="其他" value="OTHER"/></el-select></el-form-item>
          <el-form-item label="时长"><el-input v-model.number="recActMin" placeholder="分钟" /></el-form-item>
          <el-form-item label="步数"><el-input v-model.number="recSteps" placeholder="步" /></el-form-item>
          <el-form-item label="目标达成"><el-switch v-model="recTargetMet" active-text="是" inactive-text="否" /></el-form-item>
        </el-form>
      </template>
      <template #footer><el-button @click="recordDialog=false">取消</el-button><el-button type="primary" :loading="recordSaving" @click="submitRecord">保存</el-button></template>
    </el-dialog>

    <!-- 历史记录弹窗 -->
    <el-dialog v-model="historyDialog" :title="(historyType==='blood_pressure'?'血压':historyType==='blood_sugar'?'血糖':historyType==='heart_rate'?'心率':historyType==='sleep'?'睡眠':'活动')+'历史记录'" width="460px" align-center>
      <div v-loading="historyLoading" style="min-height:120px">
        <div v-if="!historyList.length && !historyLoading" style="text-align:center;padding:30px;color:#909399">暂无记录</div>
        <div v-for="(item,i) in historyList" :key="i" class="history-item" style="display:flex;justify-content:space-between;align-items:center;padding:8px 0;border-bottom:1px solid #f0f0f0">
          <span style="color:#909399;font-size:13px">{{ item.recordedAt || item.sleepDate || item.activityDate ? new Date(item.recordedAt || item.sleepDate || item.activityDate).toLocaleString('zh-CN',{month:'short',day:'numeric',hour:'2-digit',minute:'2-digit'}) : '-' }}</span>
          <span style="font-weight:500">
            <template v-if="item.systolic">{{ item.systolic }}/{{ item.diastolic }} mmHg</template>
            <template v-else-if="item.bloodSugar != null">{{ item.bloodSugar }} mmol/L</template>
            <template v-else-if="item.heartRate">{{ item.heartRate }} 次/分</template>
            <template v-else-if="item.totalMinutes != null">{{ (item.totalMinutes/60).toFixed(1) }}h <span v-if="item.deepMinutes!=null">(深{{(item.deepMinutes/60).toFixed(1)}}h)</span></template>
            <template v-else-if="item.steps != null">{{ item.steps }}步 {{ item.durationMinutes||0 }}分钟</template>
            <template v-else>-</template>
          </span>
        </div>
        <el-pagination v-if="historyTotal>10" v-model:current-page="historyPage" :page-size="10" :total="historyTotal" layout="prev,pager,next" size="small" style="margin-top:8px;justify-content:center" @current-change="fetchHistory" />
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  WarningFilled,
  Location,
  HomeFilled,
  Phone,
  List,
  Document,
  Bell,
  User
} from '@element-plus/icons-vue'
import request from '@/utils/request'
import DataCard from '@/components/DataCard.vue'
import LineChart from '@/components/LineChart.vue'
import DonutChart from '@/components/DonutChart.vue'
import TreemapChart from '@/components/TreemapChart.vue'
import { shortDate } from '@/utils/chartTheme'

const router = useRouter()

const elders = ref([])
const currentElderId = ref(null)
const elderInfo = ref(null)
const recentAlerts = ref([])
const recentNotifications = ref([])

const healthCards = reactive([
  { type: 'blood_pressure', title: '血压', value: '--', unit: 'mmHg', status: 'normal', loading: false },
  { type: 'blood_sugar', title: '血糖', value: '--', unit: 'mmol/L', status: 'normal', loading: false },
  { type: 'heart_rate', title: '心率', value: '--', unit: 'bpm', status: 'normal', loading: false },
  { type: 'sleep', title: '睡眠', value: '--', unit: '小时', status: 'normal', loading: false },
  { type: 'activity', title: '活动', value: '--', unit: '步', status: 'normal', loading: false }
])

const alertIconMap = {
  VITAL_SIGN: WarningFilled,
  MEDICATION: Bell,
  SOS: WarningFilled,
  TASK_COMPLETED: List
}

const quickActions = [
  { title: '健康详情', icon: Document, path: '', color: '#21ADB3' },
  { title: '风险记录', icon: Bell, path: '/family/risks', color: '#E6A23C' },
  { title: '服务任务', icon: List, path: '/family/tasks', color: '#67C23A' },
  { title: '绑定管理', icon: User, path: '/family/bindings', color: '#909399' }
]

const riskBadgeType = computed(() => {
  if (!elderInfo.value) return 'success'
  const level = elderInfo.value.riskLevel
  if (level === 'HIGH') return 'danger'
  if (level === 'MEDIUM') return 'warning'
  return 'success'
})

function alertTypeLabel(t) {
  return { VITAL_SIGN:'体征异常', MEDICATION:'漏服提醒', ACTIVITY:'活动异常', SOS:'紧急求助' }[t] || t
}
function itemTypeColor(type) {
  const map = { VITAL_SIGN: '#E6A23C', MEDICATION: '#21ADB3', ACTIVITY: '#67C23A', SOS: '#F56C6C', TASK_COMPLETED: '#67C23A' }
  return map[type] || '#909399'
}

function alertSeverityType(level) {
  const map = { CRITICAL:'danger', RED:'danger', HIGH:'danger', WARNING:'warning', YELLOW:'warning', MEDIUM:'warning', INFO:'info', BLUE:'info', LOW:'info' }
  return map[level] || 'info'
}

function alertSeverityLabel(level) {
  const map = { CRITICAL:'严重', RED:'高风险', HIGH:'高风险', WARNING:'警告', YELLOW:'中风险', MEDIUM:'中风险', INFO:'一般', BLUE:'低风险', LOW:'低风险' }
  return map[level] || level
}

function rankOf(level) {
  const s = String(level || '').toUpperCase()
  if (['CRITICAL', 'RED', 'HIGH'].includes(s)) return 3
  if (['WARNING', 'YELLOW', 'MEDIUM'].includes(s)) return 2
  return 1
}

function itemTagLabel(item) {
  if (item.source === 'notification') return '服务通知'
  return alertSeverityLabel(item.level)
}
function itemTagType(item) {
  if (item.source === 'notification') return 'primary'
  return alertSeverityType(item.level)
}

const recentItems = computed(() => {
  const items = []
  for (const a of recentAlerts.value) {
    items.push({
      key: 'a' + a.id, source: 'alert', id: a.id, title: a.title, content: a.content,
      time: a.createdAt, level: a.level, type: a.type, isRead: a.isRead, rank: rankOf(a.level)
    })
  }
  for (const n of recentNotifications.value) {
    items.push({
      key: 'n' + n.id, source: 'notification', id: n.id, title: n.title, content: n.content,
      time: n.createdAt, level: n.priority, type: n.notifyType, isRead: n.isRead,
      relatedId: n.relatedId, relatedType: n.relatedType, rank: rankOf(n.priority)
    })
  }
  items.sort((x, y) => y.rank - x.rank || new Date(y.time) - new Date(x.time))
  return items
})

function formatTime(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

async function fetchElders() {
  try {
    const res = await request.get('/api/family/dashboard/elders')
    if (res.code === 200) {
      elders.value = res.data || []
      if (elders.value.length > 0 && !currentElderId.value) {
        currentElderId.value = elders.value[0].id
        await onElderChange()
      }
    }
  } catch {
    ElMessage.error('获取绑定老人列表失败')
  }
}

async function fetchElderInfo() {
  if (!currentElderId.value) return
  try {
    const res = await request.get(`/api/family/dashboard/elder/${currentElderId.value}`)
    if (res.code === 200) {
      elderInfo.value = res.data
    }
  } catch {
    ElMessage.error('获取老人信息失败')
  }
}

async function fetchHealthData() {
  if (!currentElderId.value) return
  for (const card of healthCards) card.loading = true
  try {
    // 体征
    const res = await request.get(`/api/family/dashboard/elder/${currentElderId.value}/vitals`)
    if (res.code === 200 && res.data) {
      const vitals = res.data
      for (const card of healthCards) {
        if (card.type === 'sleep' || card.type === 'activity') continue
        const typeMap = { blood_pressure: 'BP', blood_sugar: 'GLU', heart_rate: 'HR' }
        const v = vitals.find(v => v && v.type === typeMap[card.type])
        if (v) {
          if (card.type === 'blood_pressure') card.value = `${v.systolic || '--'}/${v.diastolic || '--'}`
          else if (card.type === 'blood_sugar') card.value = v.bloodSugar != null ? v.bloodSugar : (v.value || '--')
          else card.value = v.heartRate != null ? v.heartRate : (v.value || '--')
        } else card.value = '--'
        card.loading = false
      }
    }
    // 睡眠
    try {
      const sleepRes = await request.get(`/api/family/dashboard/elder/${currentElderId.value}/sleep-latest`)
      const sc = healthCards.find(c => c.type === 'sleep')
      if (sc && sleepRes.code === 200 && sleepRes.data) {
        sc.value = (sleepRes.data.totalMinutes / 60).toFixed(1)
        sc.loading = false
      }
    } catch { const sc = healthCards.find(c => c.type === 'sleep'); if (sc) sc.loading = false }
    // 活动
    try {
      const actRes = await request.get(`/api/family/dashboard/elder/${currentElderId.value}/activity-latest`)
      const ac = healthCards.find(c => c.type === 'activity')
      if (ac && actRes.code === 200 && actRes.data) {
        ac.value = actRes.data.steps || '--'
        ac.loading = false
      }
    } catch { const ac = healthCards.find(c => c.type === 'activity'); if (ac) ac.loading = false }
  } catch {
    for (const card of healthCards) { card.value = '--'; card.loading = false }
  }
}

// 健康趋势图表：一次 trends ：BP/GLU/HR/SLEEP/ACTIVITY数据
const MAX_POINTS = 7
const vitalType = ref('BP')
const trends = ref({ BP: [], GLU: [], HR: [], SLEEP: [], ACTIVITY: [] })

const ACTIVITY_LABEL = { WALK: '散步', RUN: '跑步', TAICHI: '太极', DANCE: '广场舞', OTHER: '其他' }
const VITAL_META = {
  BP: { unit: ' mmHg', subtitle: `最近 ${MAX_POINTS} 次测量` },
  GLU: { unit: ' mmol/L', subtitle: `最近 ${MAX_POINTS} 次测量` },
  HR: { unit: ' 次/分', subtitle: `最近 ${MAX_POINTS} 次测量` }
}

async function fetchTrends() {
  if (!currentElderId.value) return
  try {
    const res = await request.get(`/api/family/dashboard/elder/${currentElderId.value}/trends`, { params: { days: 90 } })
    trends.value = res.data || { BP: [], GLU: [], HR: [], SLEEP: [], ACTIVITY: [] }
  } catch {
    trends.value = { BP: [], GLU: [], HR: [], SLEEP: [], ACTIVITY: [] }
  }
}

// 返回按时间倒序，取最近 N 条后翻正序
function recentAsc(list) {
  return (list || []).slice(0, MAX_POINTS).reverse()
}

const vitalUnit = computed(() => VITAL_META[vitalType.value]?.unit || '')
const vitalSubtitle = computed(() => VITAL_META[vitalType.value]?.subtitle || '')

const vitalSeries = computed(() => {
  if (vitalType.value === 'BP') {
    const rows = recentAsc(trends.value.BP)
    return [
      { name: '收缩压', points: rows.map(r => ({ label: shortDate(r.recordedAt), value: r.systolic })) },
      { name: '舒张压', points: rows.map(r => ({ label: shortDate(r.recordedAt), value: r.diastolic })) }
    ]
  }
  const isSugar = vitalType.value === 'GLU'
  const rows = recentAsc(trends.value[vitalType.value])
  return [{
    name: isSugar ? '血糖' : '心率',
    points: rows.map(r => ({ label: shortDate(r.recordedAt), value: isSugar ? r.bloodSugar : r.heartRate }))
  }]
})

const sleepItems = computed(() => {
  const rows = (trends.value.SLEEP || []).slice(0, MAX_POINTS)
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

const activityMetric = computed(() =>
  (trends.value.ACTIVITY || []).some(r => Number(r.steps) > 0) ? 'steps' : 'minutes'
)
const activityUnit = computed(() => (activityMetric.value === 'steps' ? ' 步' : ' 分钟'))

const activityItems = computed(() => {
  const rows = (trends.value.ACTIVITY || []).slice(0, MAX_POINTS)
  const counter = {}
  rows.forEach(r => {
    const name = ACTIVITY_LABEL[r.activityType] || r.activityType || '其他'
    const amount = activityMetric.value === 'steps'
      ? Number(r.steps) || 0
      : Number(r.durationMinutes) || 0
    counter[name] = (counter[name] || 0) + amount
  })
  return Object.entries(counter).map(([name, value]) => ({ name, value }))
})

const activitySubtitle = computed(() => {
  const count = (trends.value.ACTIVITY || []).slice(0, MAX_POINTS).length
  return count ? `最近 ${count} 次记录` : '暂无记录'
})

async function fetchRecentAlerts() {
  if (!currentElderId.value) return
  try {
    const res = await request.get('/api/family/alerts/list', {
      params: { elderId: currentElderId.value, pageSize: 3 }
    })
    if (res.code === 200) {
      recentAlerts.value = res.data?.records || []
    }
  } catch {}
}

async function fetchRecentNotifications() {
  try {
    const res = await request.get('/api/common/notifications', {
      params: { page: 1, pageSize: 10 }
    })
    if (res.code === 200) {
      recentNotifications.value = res.data?.records || []
    }
  } catch {}
}

async function onElderChange() {
  if (!currentElderId.value) return
  await Promise.all([
    fetchElderInfo(),
    fetchHealthData(),
    fetchTrends(),
    fetchRecentAlerts()
  ])
  quickActions[0].path = `/family/health-detail/${currentElderId.value}`
}

function handleViewTrend() {
  if (currentElderId.value) router.push(`/family/health-detail/${currentElderId.value}`)
}

// 录入
const recordDialog = ref(false)
const recordType = ref('blood_pressure')
const recordSaving = ref(false)
const recBp = reactive({ sys: null, dia: null })
const recSugar = ref(null)
const recHr = ref(null)
const recSleepHour = ref(null)
const recSleepDeep = ref(null)
const recSleepLight = ref(null)
const recSleepQuality = ref('GOOD')
const recActType = ref('WALK')
const recActMin = ref(null)
const recSteps = ref(null)
const recTargetMet = ref(false)

function handleRecord(type) {
  recordType.value = type
  recBp.sys = null; recBp.dia = null; recSugar.value = null; recHr.value = null
  recordDialog.value = true
}

async function submitRecord() {
  recordSaving.value = true
  try {
    const base = `/api/family/health/elder/${currentElderId.value}`
    let payload = {}
    if (recordType.value === 'blood_pressure') {
      if (!recBp.sys || !recBp.dia) { ElMessage.warning('请输入收缩压和舒张压'); recordSaving.value = false; return }
      payload = { type: 'BP', systolic: recBp.sys, diastolic: recBp.dia }
    } else if (recordType.value === 'blood_sugar') {
      if (!recSugar.value) { ElMessage.warning('请输入血糖值'); recordSaving.value = false; return }
      payload = { type: 'GLU', bloodSugar: recSugar.value }
    } else if (recordType.value === 'heart_rate') {
      if (!recHr.value) { ElMessage.warning('请输入心率'); recordSaving.value = false; return }
      payload = { type: 'HR', heartRate: recHr.value }
    }
    let url = `${base}/vital-signs`
    if (recordType.value === 'sleep') {
      if (!recSleepHour.value) { ElMessage.warning('请输入睡眠时长'); recordSaving.value = false; return }
      payload = { totalMinutes: Math.round(recSleepHour.value * 60), deepMinutes: recSleepDeep.value ? Math.round(recSleepDeep.value * 60) : null, lightMinutes: recSleepLight.value ? Math.round(recSleepLight.value * 60) : null, quality: recSleepQuality.value }
      url = `${base}/sleep`
      recSleepHour.value = null; recSleepDeep.value = null; recSleepLight.value = null
    } else if (recordType.value === 'activity') {
      if (!recActMin.value) { ElMessage.warning('请输入活动时长'); recordSaving.value = false; return }
      payload = { activityType: recActType.value, durationMinutes: recActMin.value, steps: recSteps.value || 0, targetMet: recTargetMet.value ? 1 : 0 }
      url = `${base}/activity`
      recActMin.value = null; recSteps.value = null
    }
    const res = await request.post(url, payload)
    if (res.code === 200) { ElMessage.success('已保存'); recordDialog.value = false; fetchHealthData() }
    else ElMessage.error(res.msg || '保存失败')
  } catch { ElMessage.error('保存失败') }
  finally { recordSaving.value = false }
}

// 历史
const historyDialog = ref(false)
const historyType = ref('blood_pressure')
const historyLoading = ref(false)
const historyList = ref([])
const historyPage = ref(1)
const historyTotal = ref(0)

function handleHistory(type) {
  historyType.value = type
  historyPage.value = 1
  fetchHistory()
  historyDialog.value = true
}

async function fetchHistory() {
  historyLoading.value = true
  try {
    const elderId = currentElderId.value
    let url = `/api/family/dashboard/elder/${elderId}/vitals-history`
    let params = { page: historyPage.value, pageSize: 10 }
    if (historyType.value === 'sleep') {
      url = `/api/family/dashboard/elder/${elderId}/sleep-history`
    } else if (historyType.value === 'activity') {
      url = `/api/family/dashboard/elder/${elderId}/activity-history`
    } else {
      const typeMap = { blood_pressure: 'BP', blood_sugar: 'GLU', heart_rate: 'HR' }
      params.type = typeMap[historyType.value]
    }
    const res = await request.get(url, { params })
    const d = res.data ?? res
    historyList.value = d.list ?? d.records ?? []
    historyTotal.value = d.total ?? historyList.value.length
  } catch { ElMessage.error('获取历史失败') }
  finally { historyLoading.value = false }
}

function handleItemClick(item) {
  if (item.source === 'notification' && item.relatedType === 'TASK' && item.relatedId) {
    request.put(`/api/common/notifications/${item.id}/read`).catch(() => {})
    router.push(`/family/tasks?taskId=${item.relatedId}`)
  } else {
    router.push('/family/risks')
  }
}

async function handleSosCall() {
  try {
    await ElMessageBox.confirm(
      '是否为当前选中的长者发起紧急求助？提交后将生成社区求助记录。',
      '紧急求助',
      {
        confirmButtonText: '立即求助',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    const res = await request.post('/api/family/dashboard/sos', {
      elderId: currentElderId.value
    })
    if (res.code === 200) {
      ElMessage.success(res.msg || '求助已提交社区，请保持电话畅通')
    } else {
      ElMessage.error(res.msg || '求助发送失败')
    }
  } catch {}
}

function navigateTo(path) {
  if (path) router.push(path)
}

onMounted(() => {
  fetchElders()
  fetchRecentNotifications()
})
</script>

<style scoped>
.family-dashboard-container {
  padding: 24px;
}
.selector-row {
  margin-bottom: 20px;
}
.elder-selector-wrapper {
  display: flex;
  align-items: center;
  gap: 12px;
}
.selector-label {
  font-size: 16px;
  font-weight: 500;
  color: #303133;
  white-space: nowrap;
}
.elder-option-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
}
.relation-tag {
  flex-shrink: 0;
}
.text-right {
  text-align: right;
}
.elder-info-card {
  margin-bottom: 20px;
  border-radius: 12px;
}
.elder-avatar-col {
  display: flex;
  justify-content: center;
}
.elder-avatar {
  border: 2px solid #21ADB3;
}
.elder-detail-info {
  padding: 4px 0;
}
.elder-name {
  font-size: 22px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 8px;
}
.elder-meta {
  font-size: 14px;
  color: #606266;
  margin: 4px 0;
  display: flex;
  align-items: center;
  gap: 4px;
}
.risk-badge {
  font-size: 14px;
  font-weight: 600;
  padding: 6px 16px;
  margin-bottom: 8px;
}
.elder-contact-info {
  margin-top: 8px;
  font-size: 13px;
  color: #909399;
}
.elder-contact-info p {
  margin: 2px 0;
  display: flex;
  align-items: center;
  gap: 4px;
}
.health-cards-row {
  margin-bottom: 20px;
}
.chart-row {
  margin-bottom: 20px;
}
.chart-row .el-col {
  margin-bottom: 16px;
}
.chart-card {
  border-radius: 12px;
  height: 100%;
}
.recent-alerts-card {
  margin-bottom: 20px;
  border-radius: 12px;
}
.card-header-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  display: flex;
  align-items: center;
  gap: 6px;
}
.empty-alerts {
  padding: 16px 0;
}
.alert-list {
  display: flex;
  flex-direction: column;
}
.alert-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px solid #f0f0f0;
  cursor: pointer;
  transition: background-color 0.2s;
}
.alert-item:last-child {
  border-bottom: none;
}
.alert-item:hover {
  background-color: #fafafa;
}
.alert-unread {
  background-color: #E9F7F7;
  border-left: 3px solid #21ADB3;
  padding-left: 9px;
}
.alert-type-icon {
  margin-top: 2px;
  flex-shrink: 0;
}
.alert-content {
  flex: 1;
  min-width: 0;
}
.alert-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}
.alert-title {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
}
.alert-desc {
  font-size: 13px;
  color: #606266;
  margin: 0 0 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.alert-time {
  font-size: 12px;
  color: #C0C4CC;
}
.quick-actions-row {
  margin-bottom: 12px;
}
.section-title {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
  margin: 0;
}
.quick-action-card {
  border-radius: 12px;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
  margin-bottom: 16px;
}
.quick-action-card:hover {
  transform: translateY(-4px);
}
.quick-action-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
}
.quick-action-title {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
}
.sos-emergency-card {
  border-radius: 12px;
  cursor: pointer;
  border: 1px solid #f56c6c;
  background: linear-gradient(135deg, #fff5f5 0%, #fff 100%);
  transition: transform 0.2s;
}
.sos-emergency-card:hover {
  transform: translateY(-2px);
}
.sos-content {
  display: flex;
  align-items: center;
  gap: 16px;
}
.sos-text {
  display: flex;
  flex-direction: column;
}
.sos-title {
  font-size: 18px;
  font-weight: 600;
  color: #F56C6C;
}
.sos-desc {
  font-size: 13px;
  color: #909399;
  margin-top: 2px;
}
</style>
