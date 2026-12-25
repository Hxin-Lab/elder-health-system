<template>
  <div class="volunteer-list-container">
    <h2 class="page-title">志愿者管理</h2>

    <el-card shadow="never" class="filter-card">
      <el-form :model="filter" inline>
        <el-form-item label="认证状态">
          <el-select v-model="filter.authStatus" placeholder="全部" clearable style="width: 160px">
            <el-option label="未认证" value="UNVERIFIED" />
            <el-option label="待审核" value="PENDING" />
            <el-option label="已通过" value="APPROVED" />
            <el-option label="已驳回" value="REJECTED" />
          </el-select>
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="filter.name" placeholder="姓名" clearable style="width: 150px" />
        </el-form-item>
        <el-form-item label="电话">
          <el-input v-model="filter.phone" placeholder="电话" clearable style="width: 160px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="resetFilter">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" style="width: 100%">
      <el-table :data="list" v-loading="loading" stripe style="width: 100%">
        <el-table-column label="姓名" >
          <template #default="{ row }">{{ row.realName || row.real_name || '-' }}</template>
        </el-table-column>
        <el-table-column label="电话" width="150">
          <template #default="{ row }">{{ row.phone || '-' }}</template>
        </el-table-column>
        <el-table-column prop="authStatus" label="认证状态" width="120">
          <template #default="{ row }">
            <StatusTag :status="row.authStatus" />
          </template>
        </el-table-column>
        <el-table-column prop="totalHours" label="服务时长(h)" width="120">
          <template #default="{ row }">
            <span>{{ (row.totalHours ?? 0).toFixed(1) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="完成任务" width="100">
          <template #default="{ row }">{{ row.totalTasks ?? 0 }}</template>
        </el-table-column>
        <el-table-column prop="rating" label="评分" width="110">
          <template #default="{ row }">
            <el-rate v-if="row.rating" :model-value="Number(row.rating) * 5" disabled size="small" />
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="idCard" label="身份证号" width="200">
          <template #default="{ row }">{{ row.idCard ? maskIdCard(row.idCard) : '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.authStatus === 'PENDING'" type="primary" link size="small" @click="openReview(row)">处理</el-button>
            <el-button v-else type="primary" link size="small" @click="viewDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" title="志愿者信息" width="420px" align-center>
      <div v-if="detailRow">
        <el-descriptions :column="1" border size="small">
          <el-descriptions-item label="姓名">{{ detailRow.realName }}</el-descriptions-item>
          <el-descriptions-item label="电话">{{ detailRow.phone || '-' }}</el-descriptions-item>
          <el-descriptions-item label="身份证号">{{ detailRow.idCard || '-' }}</el-descriptions-item>
          <el-descriptions-item label="性别">{{ detailRow.gender === 1 ? '男' : detailRow.gender === 2 ? '女' : '-' }}</el-descriptions-item>
          <el-descriptions-item label="出生日期">{{ detailRow.birthday || '-' }}</el-descriptions-item>
          <el-descriptions-item label="认证状态"><StatusTag :status="detailRow.authStatus" /></el-descriptions-item>
          <el-descriptions-item label="服务时长">{{ detailRow.totalHours ?? 0 }}h</el-descriptions-item>
          <el-descriptions-item label="完成任务">{{ detailRow.totalTasks ?? 0 }}</el-descriptions-item>
          <el-descriptions-item label="紧急联系人">{{ detailRow.emergencyContact || '-' }}</el-descriptions-item>
          <el-descriptions-item label="联系人电话">{{ detailRow.emergencyPhone || '-' }}</el-descriptions-item>
          <el-descriptions-item label="技能标签">{{ detailRow.skillTags || '-' }}</el-descriptions-item>
        </el-descriptions>
      </div>
    </el-dialog>

    <!-- 审核弹窗 -->
    <el-dialog v-model="reviewVisible" title="志愿者实名认证审核" width="420px" align-center :close-on-click-modal="false">
      <div v-if="reviewRow" class="review-info">
        <el-descriptions :column="1" border size="small">
          <el-descriptions-item label="姓名">{{ reviewRow.realName }}</el-descriptions-item>
          <el-descriptions-item label="身份证号">{{ reviewRow.idCard || '-' }}</el-descriptions-item>
          <el-descriptions-item label="性别">{{ reviewRow.gender === 1 ? '男' : reviewRow.gender === 2 ? '女' : '-' }}</el-descriptions-item>
          <el-descriptions-item label="出生日期">{{ reviewRow.birthday || '-' }}</el-descriptions-item>
          <el-descriptions-item label="紧急联系人">{{ reviewRow.emergencyContact || '-' }}</el-descriptions-item>
          <el-descriptions-item label="联系人电话">{{ reviewRow.emergencyPhone || '-' }}</el-descriptions-item>
          <el-descriptions-item label="技能标签">{{ reviewRow.skillTags || '-' }}</el-descriptions-item>
        </el-descriptions>
      </div>
      <template #footer>
        <el-input v-model="reviewReason" placeholder="驳回时填写原因（可选）" style="margin-bottom:12px" />
        <div style="display:flex;justify-content:center;gap:12px">
          <el-button @click="reviewVisible=false">取消</el-button>
          <el-button type="danger" :loading="reviewLoading" @click="doReject">驳回</el-button>
          <el-button type="success" :loading="reviewLoading" @click="doApprove">通过</el-button>
        </div>
      </template>
    </el-dialog>

      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @current-change="fetchList"
          @size-change="fetchList"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import StatusTag from '@/components/StatusTag.vue'
import request from '@/utils/request'

const list = ref([])
const loading = ref(false)
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)

const filter = reactive({
  authStatus: '',
  name: '',
  phone: '',
})

function maskIdCard(val) {
  if (!val || val.length < 10) return val
  return val.substring(0, 4) + '**********' + val.substring(val.length - 4)
}

async function fetchList() {
  loading.value = true
  try {
    const params = {page:page.value,pageSize: pageSize.value}
    if (filter.authStatus) params.authStatus = filter.authStatus
    if (filter.name) params.name = filter.name
    if (filter.phone) params.phone = filter.phone
    const res = await request.get('/api/community/volunteers/list', { params })
    list.value = res.data.records ?? []
    total.value = res.data.total ?? 0
  } catch {
    list.value = []
  } finally {
    loading.value = false
  }
}

function handleSearch() { page.value = 1; fetchList() }
function resetFilter() {
  filter.authStatus = ''
  filter.name = ''
  filter.phone = ''
  page.value = 1
  fetchList()
}

const detailVisible = ref(false)
const detailRow = ref(null)

function viewDetail(row) {
  detailRow.value = row
  detailVisible.value = true
}

const reviewVisible = ref(false)
const reviewRow = ref(null)
const reviewReason = ref('')
const reviewLoading = ref(false)

function openReview(row) {
  reviewRow.value = row
  reviewReason.value = ''
  reviewVisible.value = true
}

async function doApprove() {
  reviewLoading.value = true
  try {
    await request.put(`/api/community/volunteers/${reviewRow.value.id}/review`, { action: 'approve' })
    ElMessage.success('已审核通过')
    reviewVisible.value = false
    fetchList()
  } catch (e) { ElMessage.error(e?.message || '操作失败') }
  finally { reviewLoading.value = false }
}

async function doReject() {
  reviewLoading.value = true
  try {
    await request.put(`/api/community/volunteers/${reviewRow.value.id}/review`, { action: 'reject', reason: reviewReason.value })
    ElMessage.success('已驳回')
    reviewVisible.value = false
    fetchList()
  } catch (e) { ElMessage.error(e?.message || '操作失败') }
  finally { reviewLoading.value = false }
}

onMounted(fetchList)
</script>

<style scoped>
.volunteer-list-container {
  padding: 20px;
  flex: 1;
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
