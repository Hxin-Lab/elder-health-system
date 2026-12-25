<template>
  <div class="risks-container">
    <h1 class="page-title">风险告警</h1>

    <el-tabs v-model="activeTab" @tab-change="onTabChange">
      <el-tab-pane label="风险记录" name="risks" />
      <el-tab-pane label="告警记录" name="alerts" />
    </el-tabs>

    <!-- 风险记录 -->
    <el-card v-if="activeTab === 'risks'" shadow="never">
      <el-table :data="riskList" v-loading="loading" stripe>
        <el-table-column prop="elderName" label="长者" min-width="120" />
        <el-table-column label="风险等级" width="100">
          <template #default="{ row }">
            <el-tag :type="riskLevelType(row.riskLevel)" size="small">{{ riskLevelLabel(row.riskLevel) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="assessmentBasis" label="异常描述" min-width="200" show-overflow-tooltip />
        <el-table-column prop="assessedAt" label="检测时间" width="160">
          <template #default="{ row }">{{ formatTime(row.assessedAt) }}</template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && !riskList.length" description="暂无风险记录" />
      <div v-if="riskTotal > 0" class="pagination-wrap">
        <el-pagination v-model:current-page="riskPage" :page-size="riskPageSize" :page-sizes="[10,20,50]" :total="riskTotal" layout="total,sizes,prev,pager,next" @current-change="fetchRisks" @size-change="(v)=>{riskPageSize=v;fetchRisks()}" />
      </div>
    </el-card>

    <!-- 告警记录 -->
    <el-card v-else shadow="never">
      <el-table :data="alertList" v-loading="loading" stripe>
        <el-table-column label="类型" width="80">
          <template #default="{ row }">
            <el-tag :type="alertTypeTag(row.type)" size="small">{{ alertTypeLabel(row.type) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="等级" width="80">
          <template #default="{ row }">
            <el-tag :type="riskLevelType(row.level)" size="small">{{ riskLevelLabel(row.level) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="标题" min-width="150" show-overflow-tooltip />
        <el-table-column prop="content" label="内容" min-width="200" show-overflow-tooltip />
        <el-table-column prop="elderName" label="长者" min-width="100" />
        <el-table-column prop="createdAt" label="时间" width="160">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && !alertList.length" description="暂无告警记录" />
      <div v-if="alertTotal > 0" class="pagination-wrap">
        <el-pagination v-model:current-page="alertPage" :page-size="alertPageSize" :page-sizes="[10,20,50]" :total="alertTotal" layout="total,sizes,prev,pager,next" @current-change="fetchAlerts" @size-change="(v)=>{alertPageSize=v;fetchAlerts()}" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const activeTab = ref('risks')
const loading = ref(false)

// 风险
const riskList = ref([])
const riskPage = ref(1)
const riskPageSize = ref(10)
const riskTotal = ref(0)

// 告警
const alertList = ref([])
const alertPage = ref(1)
const alertPageSize = ref(10)
const alertTotal = ref(0)

function riskLevelLabel(level) {
  return { CRITICAL:'严重', RED:'高风险', HIGH:'高风险', WARNING:'警告', YELLOW:'中风险', MEDIUM:'中风险', INFO:'一般', BLUE:'低风险', LOW:'低风险' }[level] || level
}
function riskLevelType(level) {
  return { CRITICAL:'danger', RED:'danger', HIGH:'danger', WARNING:'warning', YELLOW:'warning', MEDIUM:'warning', INFO:'info', BLUE:'info', LOW:'info' }[level] || 'info'
}
function alertTypeLabel(t) {
  return { VITAL_SIGN:'体征异常', MEDICATION:'漏服提醒', ACTIVITY:'活动异常', SOS:'紧急求助', HEALTH_RISK:'体征异常' }[t] || t
}
function alertTypeTag(t) {
  return { VITAL_SIGN:'warning', MEDICATION:'primary', ACTIVITY:'success', SOS:'danger', HEALTH_RISK:'warning' }[t] || 'info'
}
function formatTime(t) {
  if (!t) return '-'
  return new Date(t).toLocaleString('zh-CN', { hour12: false })
}

async function fetchRisks() {
  loading.value = true
  try {
    const res = await request.get('/api/family/alerts/risks', { params: { page: riskPage.value, pageSize: riskPageSize.value } })
    const d = res.data ?? res
    riskList.value = d.list ?? d.records ?? []
    riskTotal.value = d.total ?? riskList.value.length
  } catch { ElMessage.error('获取风险记录失败') }
  finally { loading.value = false }
}

async function fetchAlerts() {
  loading.value = true
  try {
    const res = await request.get('/api/family/alerts/list', { params: { page: alertPage.value, pageSize: alertPageSize.value } })
    const d = res.data ?? res
    alertList.value = d.list ?? d.records ?? []
    alertTotal.value = d.total ?? alertList.value.length
  } catch { ElMessage.error('获取告警记录失败') }
  finally { loading.value = false }
}

function onTabChange(tab) {
  if (tab === 'risks' && riskList.value.length === 0) fetchRisks()
  else if (tab === 'alerts' && alertList.value.length === 0) fetchAlerts()
}

fetchRisks()
</script>

<style scoped>
.risks-container { padding:24px; }
.page-title { font-size:24px; font-weight:600; margin:0 0 16px; }
.pagination-wrap { display:flex; justify-content:flex-end; margin-top:16px; }
</style>
