<template>
  <div class="elder-detail-container">
    <!-- Header -->
    <div class="detail-header">
      <el-button text @click="$router.back()">
        <el-icon><ArrowLeft /></el-icon> 返回
      </el-button>
      <h2 class="page-title">长者详情</h2>
    </div>

    <el-card shadow="never" class="base-info-card" v-loading="loading">
      <!-- Info Header -->
      <div class="elder-header">
        <el-avatar :size="64" :src="elder.avatar || undefined">
          {{ elder.name?.charAt(0) }}
        </el-avatar>
        <div class="elder-meta">
          <h3>{{ elder.name }}</h3>
          <p>{{ elder.gender === 1 ? '男' : '女' }} · {{ elder.birthDate || '-' }} · {{ elder.age ? elder.age + '岁' : '' }} {{ elder.phone }}</p>
        </div>
      </div>

      <el-tabs v-model="activeTab" class="detail-tabs">
        <el-tab-pane label="基本信息" name="info">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="姓名">{{ elder.name }}</el-descriptions-item>
            <el-descriptions-item label="性别">{{ elder.gender === 1 ? '男' : '女' }}</el-descriptions-item>
            <el-descriptions-item label="出生日期">{{ elder.birthDate || '-' }}</el-descriptions-item>
            <el-descriptions-item label="年龄">{{ elder.age ?? '-' }}</el-descriptions-item>
            <el-descriptions-item label="电话">{{ elder.phone }}</el-descriptions-item>
            <el-descriptions-item label="紧急联系人">{{ elder.emergencyContact || '-' }}</el-descriptions-item>
            <el-descriptions-item label="紧急电话">{{ elder.emergencyPhone || '-' }}</el-descriptions-item>
            <el-descriptions-item label="住址" :span="2">{{ elder.address || '-' }}</el-descriptions-item>
            <el-descriptions-item label="所属社区" :span="2">{{ communityName || '-' }}</el-descriptions-item>
            <el-descriptions-item label="病史" :span="2">{{ elder.diseaseTags || '-' }}</el-descriptions-item>
            <el-descriptions-item label="注册时间">{{ elder.createdAt ? formatTime(elder.createdAt) : '-' }}</el-descriptions-item>
          </el-descriptions>
        </el-tab-pane>

        <el-tab-pane label="健康数据" name="health">
          <div class="section-toolbar">
            <h4>生命体征历史</h4>       
            <el-date-picker
                v-model="healthDateRange"
                type="daterange"
                range-separator="至"
                start-placeholder="开始日期"
                end-placeholder="结束日期"
                value-format="YYYY-MM-DD"
                clearable
                style="margin: 0 50px;"
                @change="healthPage = 1"
            />         
            <div>
              <el-button type="primary" @click="handleHealthSearch">搜索</el-button>
              <el-button @click="handleHealthReset">重置</el-button>
             </div>
          </div>
          <el-table :data="healthRecords" v-loading="healthLoading" stripe style="width: 100%">
            <el-table-column label="记录时间">
              <template #default="{ row }">{{ formatTime(row.recordedAt) }}</template>
            </el-table-column>
            <el-table-column label="类型" width="100">
              <template #default="{ row }">{{ row.type === 'BP' ? '血压' : row.type === 'GLU' ? '血糖' : row.type === 'HR' ? '心率' : row.type }}</template>
            </el-table-column>
            <el-table-column prop="value" label="测量值" width="120" />
            <el-table-column prop="heartRate" label="心率(bpm)" width="110" />
            <el-table-column prop="systolic" label="收缩压(mmHg)" width="150" />
            <el-table-column prop="diastolic" label="舒张压(mmHg)" width="150" />
            <el-table-column prop="bloodSugar" label="血糖(mmol/L)" width="150" />
          </el-table>
          <el-empty v-if="!healthRecords.length && !healthLoading" description="暂无健康记录" />
          <div v-if="healthTotal > 0" class="pagination-wrap">
            <el-pagination
              v-model:current-page="healthPage"
              v-model:page-size="healthPageSize"
              :page-sizes="[5, 10, 20, 50]"
              :total="healthTotal"
              layout="total, sizes, prev, pager, next, jumper"
              @current-change="handleHealthPageChange"
              @size-change="handleHealthSizeChange"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="服务记录" name="services">
          <el-table :data="serviceRecords" v-loading="serviceLoading" stripe style="width: 100%">
            <el-table-column prop="title" label="任务" min-width="160" show-overflow-tooltip />
            <el-table-column prop="volunteerName" label="志愿者" width="100" />
            <el-table-column label="服务时间" width="160">
              <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{ row }"><StatusTag :status="row.status" /></template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!serviceRecords.length && !serviceLoading" description="暂无服务记录" />
          <div v-if="serviceTotal > 0" class="pagination-wrap">
            <el-pagination v-model:current-page="servicePage" :page-size="servicePageSize" :page-sizes="[10,20,50]" :total="serviceTotal" layout="total,sizes,prev,pager,next" @current-change="fetchServiceRecords" @size-change="(v)=>{servicePageSize=v;fetchServiceRecords()}" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="风险记录" name="risks">
          <el-timeline>
            <el-timeline-item
              v-for="risk in riskRecords"
              :key="risk.riskId"
              :timestamp="formatTime(risk.assessmentDate)"
              :type="riskLevelType(risk.riskLevel)"
            >
              <el-card shadow="never" size="small">
                <h4>
                  <el-tag :type="riskLevelType(risk.riskLevel)" size="small">{{ riskLevelLabel(risk.riskLevel) }}</el-tag>
                  {{ risk.assessmentContent }}
                </h4>
                <p>{{ risk.assessmentContent }}</p>
              </el-card>
            </el-timeline-item>
          </el-timeline>
          <el-empty v-if="!riskRecords.length && !riskLoading" description="暂无风险记录" />
          <div v-if="riskTotal > 0" class="pagination-wrap">
            <el-pagination v-model:current-page="riskPage" :page-size="riskPageSize" :page-sizes="[10,20,50]" :total="riskTotal" layout="total,sizes,prev,pager,next" @current-change="fetchRiskRecords" @size-change="(v)=>{riskPageSize=v;fetchRiskRecords()}" />
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import StatusTag from '@/components/StatusTag.vue'
import request from '@/utils/request'

const route = useRoute()
const router = useRouter()
const elderId = route.params.id

const loading = ref(false)
const activeTab = ref('info')
const healthDateRange = ref(null)

const elder = reactive({
  name: '', gender: 1, birthDate: '', age: null, phone: '',
  emergencyContact: '', emergencyPhone: '', address: '',
  diseaseTags: '', avatar: '', createdAt: '', communityId: null,
})

const communityName = ref('')

const healthRecords = ref([])
const healthLoading = ref(false)
const healthPage = ref(1)
const healthPageSize = ref(10)
const healthTotal = ref(0)
const serviceRecords = ref([])
const serviceLoading = ref(false)
const servicePage = ref(1)
const servicePageSize = ref(10)
const serviceTotal = ref(0)
const riskRecords = ref([])
const riskLoading = ref(false)
const riskPage = ref(1)
const riskPageSize = ref(10)
const riskTotal = ref(0)

function riskLevelLabel(level) {
  return { RED: '高风险', YELLOW: '中风险', BLUE: '低风险' }[level] || level
}
function riskLevelType(level) {
  return { RED: 'danger', YELLOW: 'warning', BLUE: 'info' }[level] || 'info'
}

function formatTime(t) {
  if (!t) return '-'
  return new Date(t).toLocaleString('zh-CN', { hour12: false })
}

const communityMap = ref({})

async function fetchDetail() {
  loading.value = true
  try {
    const commRes = await request.get('/api/common/region/community/all')
    if (commRes.code === 200) {
      (commRes.data || []).forEach(c => { communityMap.value[c.id] = c.communityName })
    }

    const res = await request.get(`/api/community/elder/${elderId}`)
    const d = res.data ?? res
    Object.assign(elder, d)
    communityName.value = communityMap.value[elder.communityId] || ''
  } catch {
    ElMessage.error('获取长者信息失败')
  } finally {
    loading.value = false
  }
}

async function fetchHealthRecords() {
  healthLoading.value = true
  try {
    const params = { elderId, page: healthPage.value, pageSize: healthPageSize.value }
    if (healthDateRange.value) {
      params.startDate = healthDateRange.value[0]
      params.endDate = healthDateRange.value[1]
    }
    const res = await request.get('/api/community/elder/health-records', { params })
    healthRecords.value = res.data?.records ?? []
    healthTotal.value = res.data?.total ?? 0
  } catch {
    healthRecords.value = []
    healthTotal.value = 0
  } finally {
    healthLoading.value = false
  }
}

function handleHealthPageChange() {
  fetchHealthRecords()
}

function handleHealthSizeChange(val) {
  healthPageSize.value = val
  healthPage.value = 1
  fetchHealthRecords()
}

function handleHealthSearch() {
  healthPage.value = 1
  fetchHealthRecords()
}

function handleHealthReset() {
  healthDateRange.value = null
  healthPage.value = 1
  fetchHealthRecords()
}

async function fetchServiceRecords() {
  serviceLoading.value = true
  try {
    const res = await request.get('/api/community/elder/service-records', {
      params: { elderId, page: servicePage.value, pageSize: servicePageSize.value }
    })
    const d = res.data ?? res
    serviceRecords.value = d.list ?? d.records ?? []
    serviceTotal.value = d.total ?? serviceRecords.value.length
  } catch {
    serviceRecords.value = []
  } finally {
    serviceLoading.value = false
  }
}

async function fetchRiskRecords() {
  riskLoading.value = true
  try {
    const res = await request.get('/api/community/elder/risk-records', {
      params: { elderId, page: riskPage.value, pageSize: riskPageSize.value }
    })
    const d = res.data ?? res
    riskRecords.value = d.list ?? d.records ?? []
    riskTotal.value = d.total ?? riskRecords.value.length
  } catch {
    riskRecords.value = []
  } finally {
    riskLoading.value = false
  }
}

watch(activeTab, (tab) => {
  if (tab === 'health') fetchHealthRecords()
  else if (tab === 'services') fetchServiceRecords()
  else if (tab === 'risks') fetchRiskRecords()
})

onMounted(fetchDetail)
</script>

<style scoped>
.elder-detail-container {
  padding: 20px;
}
.detail-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}
.page-title {
  flex: 1;
  font-size: 22px;
  font-weight: 600;
  margin: 0;
}
.base-info-card {
  border-radius: 8px;
}
.elder-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 20px;
  padding-bottom: 16px;
  border-bottom: 1px solid #ebeef5;
}
.elder-meta h3 {
  margin: 0 0 4px;
  font-size: 18px;
  display: flex;
  align-items: center;
  gap: 8px;
}
.elder-meta p {
  margin: 0;
  color: #909399;
  font-size: 14px;
}
.detail-tabs {
  margin-top: 8px;
}
.section-toolbar {
  display: flex;
  width: 900px;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}
.section-toolbar h4 {
  margin: 0;
}
.pagination-wrap {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
