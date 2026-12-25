<template>
  <div class="sos-list-container">
    <h2 class="page-title">SOS 求助管理</h2>

    <!-- Filters -->
    <el-card shadow="never" class="filter-card">
      <el-form :model="filter" inline>
        <el-form-item label="长者姓名">
          <el-input v-model="filter.elderName" placeholder="姓名" clearable style="width: 140px" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="filter.status" placeholder="全部" clearable style="width: 120px">
            <el-option label="待处理" value="PENDING" />
            <el-option label="处理中" value="PROCESSING" />
            <el-option label="已解决" value="RESOLVED" />
          </el-select>
        </el-form-item>
        <el-form-item label="日期范围">
          <el-date-picker
            v-model="filter.dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            style="width: 180px"
            clearable
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="resetFilter">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- Table -->
    <el-card shadow="never">
      <el-table :data="list" v-loading="loading" stripe style="width: 100%">
        <el-table-column type="index" label="#" width="55" />
        <el-table-column label="长者姓名" width="100">
          <template #default="{ row }">{{ row.elderName || '-' }}</template>
        </el-table-column>
        <el-table-column label="电话" width="130">
          <template #default="{ row }">{{ row.elderPhone || '-' }}</template>
        </el-table-column>
        <el-table-column label="亲属姓名" width="110">
          <template #default="{ row }">{{ row.emergencyContact || '-' }}</template>
        </el-table-column>
        <el-table-column label="亲属联系电话" width="140">
          <template #default="{ row }">{{ row.emergencyPhone || '-' }}</template>
        </el-table-column>
        <el-table-column label="求助时间" width="160">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="位置" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">{{ row.location || '-' }}</template>
        </el-table-column>
        <el-table-column label="描述" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">{{ row.description || '-' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag v-if="row.status === 'PENDING'" type="danger" size="small">待处理</el-tag>
            <el-tag v-else-if="row.status === 'PROCESSING'" type="warning" size="small">处理中</el-tag>
            <el-tag v-else type="success" size="small">已解决</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="处理结果" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">{{ row.resultDesc || '-' }}</template>
        </el-table-column>
        <el-table-column label="异常" width="80">
          <template #default="{ row }">
            <el-tag v-if="row.anomalyFlag === 1" type="danger" size="small">异常</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'PENDING'" type="primary" link size="small" @click="doProcess(row)">处理</el-button>
            <el-button v-else-if="row.status === 'PROCESSING'" type="success" link size="small" @click="openResolve(row)">处理完成</el-button>
            <el-button type="warning" link size="small" @click="openAnomaly(row)">异常上报</el-button>
            <el-button type="info" link size="small" @click="viewDetail(row)">详情</el-button>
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
          @size-change="(val) => { pageSize = val; page = 1; fetchList() }"
        />
      </div>
    </el-card>

    <!-- 解决窗口 -->
    <el-dialog v-model="resolveVisible" title="完成处理" width="480px" :close-on-click-modal="false">
      <div v-if="resolveRow">
        <el-descriptions :column="1" border size="small">
          <el-descriptions-item label="长者">{{ resolveRow.elderName }}</el-descriptions-item>
          <el-descriptions-item label="电话">{{ resolveRow.elderPhone }}</el-descriptions-item>
          <el-descriptions-item label="求助时间">{{ formatTime(resolveRow.createdAt) }}</el-descriptions-item>
          <el-descriptions-item label="位置">{{ resolveRow.location || '-' }}</el-descriptions-item>
          <el-descriptions-item label="描述">{{ resolveRow.description || '-' }}</el-descriptions-item>
        </el-descriptions>
        <el-input
          v-model="resolveResult"
          type="textarea"
          :rows="3"
          placeholder="请填写处理结果（必填）"
          style="margin-top: 16px"
        />
      </div>
      <template #footer>
        <el-button @click="resolveVisible = false">取消</el-button>
        <el-button type="success" :loading="resolveLoading" :disabled="!resolveResult.trim()" @click="doResolve">确认完成</el-button>
      </template>
    </el-dialog>

    <!-- 异常上报 Dialog -->
    <el-dialog v-model="anomalyVisible" title="异常上报" width="460px" :close-on-click-modal="false">
      <div v-if="anomalyRow">
        <el-descriptions :column="1" border size="small">
          <el-descriptions-item label="长者">{{ anomalyRow.elderName }}</el-descriptions-item>
          <el-descriptions-item label="求助时间">{{ formatTime(anomalyRow.createdAt) }}</el-descriptions-item>
        </el-descriptions>
        <el-input v-model="anomalyDesc" type="textarea" :rows="3" placeholder="请描述异常情况（必填）" style="margin-top: 16px" />
      </div>
      <template #footer>
        <el-button @click="anomalyVisible = false">取消</el-button>
        <el-button type="danger" :loading="anomalyLoading" :disabled="!anomalyDesc.trim()" @click="doAnomaly">确认上报</el-button>
      </template>
    </el-dialog>

    <!-- 详情 Dialog -->
    <el-dialog v-model="detailVisible" title="SOS 求助详情" width="500px" align-center>
      <div v-if="detailRow">
        <el-descriptions :column="1" border size="small">
          <el-descriptions-item label="长者姓名">{{ detailRow.elderName }}</el-descriptions-item>
          <el-descriptions-item label="电话">{{ detailRow.elderPhone }}</el-descriptions-item>
          <el-descriptions-item label="亲属姓名">{{ detailRow.emergencyContact || '-' }}</el-descriptions-item>
          <el-descriptions-item label="亲属联系电话">{{ detailRow.emergencyPhone || '-' }}</el-descriptions-item>
          <el-descriptions-item label="求助时间">{{ formatTime(detailRow.createdAt) }}</el-descriptions-item>
          <el-descriptions-item label="位置">{{ detailRow.location || '-' }}</el-descriptions-item>
          <el-descriptions-item label="经纬度">
            {{ detailRow.latitude ? detailRow.latitude + ', ' + detailRow.longitude : '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="描述">{{ detailRow.description || '-' }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag v-if="detailRow.status === 'PENDING'" type="danger" size="small">待处理</el-tag>
            <el-tag v-else-if="detailRow.status === 'PROCESSING'" type="warning" size="small">处理中</el-tag>
            <el-tag v-else type="success" size="small">已解决</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="响应时间">{{ detailRow.respondedAt ? formatTime(detailRow.respondedAt) : '-' }}</el-descriptions-item>
          <el-descriptions-item label="解决时间">{{ detailRow.resolvedAt ? formatTime(detailRow.resolvedAt) : '-' }}</el-descriptions-item>
          <el-descriptions-item label="处理结果">{{ detailRow.resultDesc || '-' }}</el-descriptions-item>
          <el-descriptions-item v-if="detailRow.anomalyFlag === 1" label="异常说明">
            <span style="color:#f56c6c">{{ detailRow.anomalyDesc || '已标记异常' }}</span>
          </el-descriptions-item>
        </el-descriptions>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const list = ref([])
const loading = ref(false)
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)

const filter = reactive({
  elderName: '',
  status: '',
  dateRange: null,
})

function formatTime(t) {
  if (!t) return '-'
  return new Date(t).toLocaleString('zh-CN', { hour12: false })
}

async function fetchList() {
  loading.value = true
  try {
    const params = { page: page.value, pageSize: pageSize.value }
    if (filter.elderName) params.elderName = filter.elderName
    if (filter.status) params.status = filter.status
    if (filter.dateRange) {
      params.startDate = filter.dateRange[0]
      params.endDate = filter.dateRange[1]
    }
    const res = await request.get('/api/community/sos/list', { params })
    list.value = res.data?.records ?? []
    total.value = res.data?.total ?? 0
  } catch {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function handleSearch() { page.value = 1; fetchList() }
function resetFilter() {
  filter.elderName = ''
  filter.status = ''
  filter.dateRange = null
  page.value = 1
  fetchList()
}

// 处理中（待处理 → 处理中）
async function doProcess(row) {
  try {
    await request.put(`/api/community/sos/${row.id}/process`)
    ElMessage.success('已标记为处理中')
    fetchList()
  } catch (e) {
    ElMessage.error(e?.message || '操作失败')
  }
}

// 完成处理（处理中 → 已解决）
const resolveVisible = ref(false)
const resolveRow = ref(null)
const resolveResult = ref('')
const resolveLoading = ref(false)

function openResolve(row) {
  resolveRow.value = row
  resolveResult.value = ''
  resolveVisible.value = true
}

async function doResolve() {
  if (!resolveResult.value.trim()) {
    ElMessage.warning('请填写处理结果')
    return
  }
  resolveLoading.value = true
  try {
    await request.put(`/api/community/sos/${resolveRow.value.id}/resolve`, {
      resultDesc: resolveResult.value,
    })
    ElMessage.success('处理完成')
    resolveVisible.value = false
    fetchList()
  } catch (e) {
    ElMessage.error(e?.message || '操作失败')
  } finally {
    resolveLoading.value = false
  }
}

// 异常上报
const anomalyVisible = ref(false)
const anomalyRow = ref(null)
const anomalyDesc = ref('')
const anomalyLoading = ref(false)

function openAnomaly(row) {
  anomalyRow.value = row
  anomalyDesc.value = ''
  anomalyVisible.value = true
}

async function doAnomaly() {
  if (!anomalyDesc.value.trim()) {
    ElMessage.warning('请填写异常描述')
    return
  }
  anomalyLoading.value = true
  try {
    await request.put(`/api/community/sos/${anomalyRow.value.id}/anomaly`, { desc: anomalyDesc.value })
    ElMessage.success('异常已上报')
    anomalyVisible.value = false
    fetchList()
  } catch (e) {
    ElMessage.error(e?.message || '操作失败')
  } finally {
    anomalyLoading.value = false
  }
}

const detailVisible = ref(false)
const detailRow = ref(null)

function viewDetail(row) {
  detailRow.value = row
  detailVisible.value = true
}

onMounted(fetchList)
</script>

<style scoped>
.sos-list-container {
  padding: 20px;
}
.page-title {
  margin-bottom: 16px;
  font-size: 22px;
  font-weight: 600;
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
