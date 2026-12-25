<template>
  <div class="family-tasks-container">
    <el-row justify="space-between" align="middle" class="header-row">
      <el-col :span="12">
        <h1 class="page-title">服务任务</h1>
      </el-col>
      <el-col :span="12" class="text-right">
        <el-button
          v-if="elders.length > 0"
          type="primary"
          @click="showCreateDialog = true"
        >
          <el-icon><Plus /></el-icon>
          代发任务
        </el-button>
      </el-col>
    </el-row>

    <!-- Filters -->
    <el-card class="filter-card" shadow="never">
      <el-row :gutter="16" align="middle">
        <el-col :xs="24" :sm="8">
          <div class="filter-item">
            <span class="filter-label">老人</span>
            <el-select
              v-model="filterElderId"
              placeholder="全部老人"
              clearable
              style="width: 100%"
            >
              <el-option
                v-for="elder in elders"
                :key="elder.id"
                :label="elder.name"
                :value="elder.id"
              />
            </el-select>
          </div>
        </el-col>
        <el-col :xs="24" :sm="8">
          <div class="filter-item">
            <span class="filter-label">状态</span>
            <el-select
              v-model="filterStatus"
              placeholder="全部状态"
              clearable
              style="width: 100%"
            >
              <el-option label="待接单" value="PENDING" />
              <el-option label="进行中" value="IN_PROGRESS" />
              <el-option label="待确认完成" value="WAIT_CONFIRM" />
              <el-option label="待付款" value="WAIT_PAY" />
              <el-option label="待确认到账" value="WAIT_SETTLE" />
              <el-option label="已完成" value="COMPLETED" />
              <el-option label="已取消" value="CANCELLED" />
            </el-select>
          </div>
        </el-col>
        <el-col :xs="6" :sm="3">
          <el-button type="primary" @click="fetchTasks">搜索</el-button>
          <el-button @click="resetFilter">重置</el-button>
        </el-col>
      </el-row>
    </el-card>

    <div v-if="loading" v-loading="loading" class="loading-wrapper" />

    <div v-else-if="tasks.length === 0" class="empty-state">
      <el-empty description="暂无服务任务" :image-size="100">
        <el-button type="primary" @click="showCreateDialog = true">
          代发任务
        </el-button>
      </el-empty>
    </div>

    <!-- 任务列表 -->
    <div v-else class="task-list">
      <el-row :gutter="20">
        <el-col
          v-for="task in tasks"
          :key="task.id"
          :xs="24"
          :sm="12"
          :lg="8"
        >
          <el-card class="task-card" shadow="hover" :id="'task-' + task.id" :class="{ 'task-highlight': highlightId === task.id }">
            <div class="task-card-header">
              <div class="task-elder-info">
                <el-avatar :size="28" :src="task.elderAvatar" class="task-elder-avatar">
                  {{ task.elderName?.charAt(0) }}
                </el-avatar>
                <span class="task-elder-name">{{ task.elderName }}</span>
              </div>
              <el-tag :type="taskStatusType(task.status)" size="small">{{ taskStatusLabel(task.status) }}</el-tag>
            </div>

            <div class="task-card-body">
              <h3 class="task-service-title">{{ serviceTypeLabel(task.serviceType) }}</h3>
              <el-tag size="small" :type="task.taskType === 'PAID' ? 'warning' : 'success'" style="margin-left:8px">{{ task.taskType === 'PAID' ? '有偿' : '公益' }}</el-tag>
              <p class="task-description">{{ task.description }}</p>
              <div class="task-meta">
                <div class="task-meta-item" v-if="task.volunteerName">
                  <span class="meta-label">志愿者</span>
                  <span class="meta-value">{{ task.volunteerName }}</span>
                </div>
                <div class="task-meta-item">
                  <span class="meta-label">时间</span>
                  <span class="meta-value">{{ formatDateTime(task.scheduledTime || task.createdAt) }}</span>
                </div>
                <div class="task-meta-item" v-if="task.createdAt">
                  <span class="meta-label">发布</span>
                  <span class="meta-value">{{ formatDate(task.createdAt) }}</span>
                </div>
                <div class="task-meta-item" v-if="task.taskType === 'PAID'">
                  <span class="meta-label">费用</span>
                  <span class="meta-value" style="color:#f56c6c">¥{{ task.fee ?? 0 }}</span>
                </div>
              </div>
            </div>

            <div class="task-card-footer">
              <el-button
                v-if="task.status === 'COMPLETED' && !task.evaluated"
                type="success"
                size="small"
                plain
                @click="openEvaluation(task)"
              >
                评价服务
              </el-button>
              <el-tag
                v-else-if="task.evaluated"
                type="success"
                size="small"
                effect="plain"
              >
                已评价
              </el-tag>
              <el-button
                v-if="task.status === 'WAIT_CONFIRM'"
                type="success"
                size="small"
                plain
                @click="confirmComplete(task)"
              >
                确认完成
              </el-button>
              <el-button
                v-if="task.status === 'WAIT_PAY' || task.status === 'WAIT_SETTLE'"
                type="warning"
                size="small"
                plain
                @click="openPay(task)"
              >
                收款码/付款
              </el-button>
              <el-button
                v-if="task.status === 'PENDING'"
                type="danger"
                size="small"
                plain
                @click="handleCancelTask(task)"
              >
                取消任务
              </el-button>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </div>
    <div v-if="total > pageSize" class="pagination-wrapper">
      <el-pagination
        v-model:current-page="currentPage"
        :page-size="pageSize"
          :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next"
        background
        @current-change="fetchTasks"
          @size-change="(v)=>{pageSize=v;fetchTasks()}"
      />
    </div>

    <!-- 创建代发任务 Dialog -->
    <el-dialog
      v-model="showCreateDialog"
      title="代发任务"
      width="620px"
      :close-on-click-modal="false"
    >
      <el-form ref="createFormRef" :model="createForm" :rules="createRules" label-width="100px">
        <el-form-item label="选择老人" prop="elderId">
          <el-select v-model="createForm.elderId" placeholder="请选择老人" style="width:100%">
            <el-option v-for="elder in elders" :key="elder.id" :label="elder.name" :value="elder.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="任务名称" prop="title">
          <el-input v-model="createForm.title" placeholder="请输入任务名称" />
        </el-form-item>
        <el-form-item label="任务类型" prop="taskType">
          <el-radio-group v-model="createForm.taskType">
            <el-radio value="PUBLIC_WELFARE">公益</el-radio>
            <el-radio value="PAID">有偿</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="服务类型" prop="serviceType">
          <el-select v-model="createForm.serviceType" placeholder="请选择" style="width:100%">
            <el-option label="上门探访" value="VISIT" />
            <el-option label="精神陪伴" value="COMPANION" />
            <el-option label="卫生打扫" value="CLEAN" />
            <el-option label="代买代办" value="ERRAND" />
            <el-option label="陪同就医" value="ACCOMPANY" />
            <el-option label="维修" value="REPAIR" />
            <el-option label="其他" value="OTHER" />
          </el-select>
        </el-form-item>
        <el-form-item label="任务描述" prop="description">
          <el-input v-model="createForm.description" type="textarea" :rows="3" placeholder="请详细描述服务需求" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="开始时间" prop="requiredStart">
              <el-date-picker v-model="createForm.requiredStart" type="datetime" placeholder="选择开始时间" style="width:100%" value-format="YYYY-MM-DD HH:mm:ss" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束时间">
              <el-date-picker v-model="createForm.requiredEnd" type="datetime" placeholder="选择结束时间" style="width:100%" value-format="YYYY-MM-DD HH:mm:ss" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="预估时长(h)">
              <el-input v-model="createForm.estimatedHours" type="number" step="0.1" min="0.5" max="24" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="需要人数">
              <el-input v-model="createForm.volunteerNum" type="number" step="1" min="1" max="20" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="紧急程度">
              <el-select v-model="createForm.emergencyLevel" style="width:100%">
                <el-option label="普通" value="NORMAL" />
                <el-option label="紧急" value="URGENT" />
                <el-option label="危急" value="EMERGENCY" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="服务地址" prop="address">
          <el-input v-model="createForm.address" placeholder="服务地址" />
        </el-form-item>
        <el-row :gutter="16" v-if="createForm.taskType === 'PAID'">
          <el-col :span="12">
            <el-form-item label="费用(元)">
              <el-input-number v-model="createForm.fee" :min="0" :step="10" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="支付方式">
              <el-select v-model="createForm.paymentMethod" style="width:100%">
                <el-option label="现金" value="CASH" />
                <el-option label="支付宝" value="ALIPAY" />
                <el-option label="微信" value="WECHAT" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="cancelCreate">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleCreate">发布</el-button>
      </template>
    </el-dialog>

    <!-- 评价 Dialog -->
    <el-dialog
      v-model="showEvalDialog"
      title="评价服务"
      width="480px"
      :close-on-click-modal="false"
    >
      <div class="eval-content">
        <div class="eval-task-info" v-if="evaluatingTask">
          <p class="eval-task-title">{{ evaluatingTask.serviceType }}</p>
          <p class="eval-task-desc">{{ evaluatingTask.description }}</p>
          <p class="eval-task-volunteer">
            志愿者: {{ evaluatingTask.volunteerName || '未知' }}
          </p>
        </div>

        <el-form
          ref="evalFormRef"
          :model="evalForm"
          :rules="evalRules"
          label-width="0"
        >
          <el-form-item class="eval-rating-item">
            <span class="eval-label">评分</span>
            <el-rate
              v-model="evalForm.rating"
              :colors="['#F56C6C', '#E6A23C', '#67C23A']"
              :texts="['非常差', '较差', '一般', '满意', '非常满意']"
              show-text
              size="large"
            />
          </el-form-item>
          <el-form-item prop="comment">
            <span class="eval-label">评价内容</span>
            <el-input
              v-model="evalForm.comment"
              type="textarea"
              :rows="4"
              placeholder="请分享您的服务体验..."
            />
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="showEvalDialog = false">取消</el-button>
        <el-button type="primary" :loading="evalSubmitting" @click="submitEvaluation">
          提交评价
        </el-button>
      </template>
    </el-dialog>

    <!-- 扫码付款 Dialog -->
    <el-dialog v-model="payVisible" title="扫码付款" width="360px" align-center :close-on-click-modal="false">
      <div v-if="payTask" class="pay-dialog">
        <p class="pay-task-title">{{ payTask.title || serviceTypeLabel(payTask.serviceType) }}</p>
        <p class="pay-fee">应付金额：<b class="pay-fee-num">¥{{ payTask.fee ?? 0 }}</b></p>
        <div class="pay-qrcode">
          <el-image v-if="payTask.paymentQrcode" :src="payTask.paymentQrcode" fit="contain" style="width:220px;height:220px" :preview-src-list="[payTask.paymentQrcode]" />
          <el-empty v-else description="志愿者未上传收款码" :image-size="80" />
        </div>
        <el-button v-if="payTask.status === 'WAIT_PAY'" type="danger" style="width:100%;margin-top:16px" @click="markPaid">我已付款</el-button>
        <el-tag v-else-if="payTask.status === 'WAIT_SETTLE'" type="primary" style="margin-top:8px">已付款，等待志愿者确认到账</el-tag>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, watch, onMounted, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import request from '@/utils/request'

const elders = ref([])
const tasks = ref([])
const loading = ref(false)
const currentPage = ref(1)
const pageSize = ref(20)
const total = ref(0)
const route = useRoute()
const highlightId = ref(null)

const filterElderId = ref(null)
const filterStatus = ref(null)

const showCreateDialog = ref(false)
const submitting = ref(false)

// 自动计算结束时间
function autoFillEndTime() {
  if (createForm.requiredStart && createForm.estimatedHours) {
    const start = new Date(createForm.requiredStart)
    const end = new Date(start.getTime() + Number(createForm.estimatedHours) * 3600000)
    const pad = n => String(n).padStart(2, '0')
    createForm.requiredEnd = `${end.getFullYear()}-${pad(end.getMonth()+1)}-${pad(end.getDate())} ${pad(end.getHours())}:${pad(end.getMinutes())}:${pad(end.getSeconds())}`
  }
}
const createFormRef = ref(null)
const createForm = reactive({
  elderId: '',
  title: '',
  taskType: 'PUBLIC_WELFARE',
  serviceType: '',
  description: '',
  requiredStart: '',
  requiredEnd: '',
  address: '',
  estimatedHours: 1,
  volunteerNum: 1,
  emergencyLevel: 'NORMAL',
  fee: 0,
  paymentMethod: 'CASH'
})
watch(() => createForm.requiredStart, autoFillEndTime)
watch(() => createForm.estimatedHours, autoFillEndTime)
const createRules = {
  elderId: [{ required: true, message: '请选择老人', trigger: 'change' }],
  title: [{ required: true, message: '请输入任务名称', trigger: 'blur' }],
  serviceType: [{ required: true, message: '请选择服务类型', trigger: 'change' }],
  requiredStart: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  address: [{ required: true, message: '请输入服务地址', trigger: 'blur' }]
}

const showEvalDialog = ref(false)
const evaluatingTask = ref(null)
const evalSubmitting = ref(false)
const evalFormRef = ref(null)
const evalForm = reactive({
  rating: 0,
  comment: ''
})
const evalRules = {
  rating: [{ required: true, message: '请评分', trigger: 'change' }],
  comment: [{ required: true, message: '请输入评价内容', trigger: 'blur' }]
}


function taskStatusLabel(s) {
  return { PENDING:'待接单', ASSIGNED:'已指派', IN_PROGRESS:'进行中', WAIT_CONFIRM:'待确认完成', WAIT_PAY:'待付款', WAIT_SETTLE:'待确认到账', COMPLETED:'已完成', CANCELLED:'已取消' }[s] || s
}
function taskStatusType(s) {
  return { PENDING:'info', ASSIGNED:'', IN_PROGRESS:'warning', WAIT_CONFIRM:'warning', WAIT_PAY:'danger', WAIT_SETTLE:'primary', COMPLETED:'success', CANCELLED:'info' }[s] || 'info'
}
function serviceTypeLabel(t) {
  const map = { VISIT:'上门探访', COMPANION:'精神陪伴', CLEAN:'卫生打扫', ERRAND:'代买代办', ACCOMPANY:'陪同就医', REPAIR:'维修', OTHER:'其他' }
  return map[t] || t || '-'
}

function formatDateTime(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

function formatDate(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

async function fetchElders() {
  try {
    const res = await request.get('/api/family/dashboard/elders')
    if (res.code === 200) {
      elders.value = res.data || []
    }
  } catch {}
}

async function fetchTasks() {
  loading.value = true
  try {
    const params = {
      page: currentPage.value,
      pageSize: pageSize.value
    }
    if (filterElderId.value) params.elderId = filterElderId.value
    if (filterStatus.value) params.status = filterStatus.value

    const res = await request.get('/api/family/tasks/list', { params })
    if (res.code === 200) {
      const data = res.data
      if (data) {
        tasks.value = data.records || []
        total.value = data.total || data.totalElements || 0
      } else {
        tasks.value = []
        total.value = 0
      }
    }
  } catch {
    ElMessage.error('获取任务列表失败')
  } finally {
    loading.value = false
  }
}

function resetFilter() {
  filterElderId.value = null
  filterStatus.value = null
  currentPage.value = 1
  fetchTasks()
}

function cancelCreate() {
  showCreateDialog.value = false
  createFormRef.value?.resetFields()
  Object.assign(createForm, {
    elderId: '', title: '', taskType: 'PUBLIC_WELFARE', serviceType: '', description: '',
    requiredStart: '', requiredEnd: '', address: '', estimatedHours: 1, volunteerNum: 1,
    emergencyLevel: 'NORMAL', fee: 0, paymentMethod: 'CASH'
  })
}

async function handleCreate() {
  const valid = await createFormRef.value.validate().catch(() => false)
  if (!valid) return
  if (createForm.taskType === 'PAID' && (!createForm.fee || Number(createForm.fee) <= 0)) {
    ElMessage.warning('有偿任务金额必须大于0元')
    return
  }
  submitting.value = true
  try {
    const payload = {
      elderId: createForm.elderId,
      title: createForm.title,
      taskType: createForm.taskType,
      serviceType: createForm.serviceType,
      description: createForm.description,
      requiredStart: createForm.requiredStart || null,
      requiredEnd: createForm.requiredEnd || null,
      location: createForm.address,
      estimatedHours: Number(createForm.estimatedHours) || 1,
      volunteerNum: Number(createForm.volunteerNum) || 1,
      emergencyLevel: createForm.emergencyLevel,
      fee: createForm.taskType === 'PAID' ? createForm.fee : 0,
      paymentMethod: createForm.paymentMethod
    }
    const res = await request.post('/api/family/tasks', payload)
    if (res.code === 200) {
      ElMessage.success('任务发布成功')
      cancelCreate()
      await fetchTasks()
    } 
  } catch(err) {
    ElMessage.error(err.message || '发布失败')
  } finally {
    submitting.value = false
  }
}

function openEvaluation(task) {
  evaluatingTask.value = task
  evalForm.rating = 0
  evalForm.comment = ''
  showEvalDialog.value = true
}

async function submitEvaluation() {
  const valid = await evalFormRef.value.validate().catch(() => false)
  if (!valid) return
  evalSubmitting.value = true
  try {
    const res = await request.post(`/api/family/tasks/${evaluatingTask.value.id}/evaluate`, {
      rating: evalForm.rating,
      content: evalForm.comment
    })
    if (res.code === 200) {
      ElMessage.success('评价提交成功')
      showEvalDialog.value = false
      evaluatingTask.value.evaluated = true
    } else {
      ElMessage.error(res.msg || '评价提交失败')
    }
  } catch {
    ElMessage.error('评价提交失败')
  } finally {
    evalSubmitting.value = false
  }
}

async function handleCancelTask(task) {
  try {
    const labelMap = { VISIT: '上门探访', COMPANION: '精神陪伴', CLEAN: '卫生打扫', ERRAND: '代买代办', ACCOMPANY: '陪同就医', REPAIR: '维修', OTHER: '其他' }
    const msg = `<div style="margin-bottom:8px"><b>任务：</b>${task.title || task.serviceType || '-'}</div><div style="margin-bottom:12px"><b>服务类型：</b>${labelMap[task.serviceType] || task.serviceType || '-'}</div><div>请输入取消原因：</div>`
    const { value } = await ElMessageBox.prompt(
      msg,
      '取消任务',
      {
        confirmButtonText: '确认取消',
        cancelButtonText: '再想想',
        type: 'warning',
        dangerouslyUseHTMLString: true,
        inputPlaceholder: '选填，如不填直接确认即可'
      }
    )
    const res = await request.post(`/api/family/tasks/${task.id}/cancel`, null, {
      params: { reason: value || '' }
    })
    if (res.code === 200) {
      ElMessage.success('任务已取消')
      task.status = 'CANCELLED'
    } else {
      ElMessage.error(res.msg || '取消失败')
    }
  } catch {}
}

// 确认完成 / 扫码付款
const payVisible = ref(false)
const payTask = ref(null)

function openPay(task) {
  payTask.value = task
  payVisible.value = true
}

async function confirmComplete(task) {
  try {
    await ElMessageBox.confirm(
      `确认志愿者已完成任务「${task.title || serviceTypeLabel(task.serviceType)}」？确认后将进入付款环节。`,
      '确认完成',
      { confirmButtonText: '确认完成', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await request.post(`/api/family/tasks/${task.id}/confirm-complete`)
    ElMessage.success('已确认完成')
    fetchTasks()
  } catch (e) {
    ElMessage.error(e?.message || '操作失败')
  }
}

async function markPaid() {
  try {
    await request.post(`/api/family/tasks/${payTask.value.id}/mark-paid`)
    ElMessage.success('已标记付款，等待志愿者确认到账')
    payVisible.value = false
    fetchTasks()
  } catch (e) {
    ElMessage.error(e?.message || '操作失败')
  }
}

onMounted(async () => {
  await fetchElders()
  await fetchTasks()
  const tid = route.query.taskId
  if (tid) {
    highlightId.value = Number(tid)
    await nextTick()
    document.getElementById('task-' + tid)?.scrollIntoView({ behavior: 'smooth', block: 'center' })
  }
})
</script>

<style scoped>
.family-tasks-container {
  padding: 24px;
  padding-bottom: 80px;
}
.header-row {
  margin-bottom: 16px;
}
.page-title {
  font-size: 24px;
  font-weight: 600;
  color: #303133;
  margin: 0;
}
.text-right {
  text-align: right;
}
.filter-card {
  margin-bottom: 20px;
  border-radius: 12px;
}
.filter-item {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}
.filter-label {
  font-size: 14px;
  color: #606266;
  white-space: nowrap;
}
.loading-wrapper {
  min-height: 300px;
}
.empty-state {
  margin-top: 40px;
}
.task-list {
  margin-top: 8px;
}
.task-card {
  margin-bottom: 20px;
  border-radius: 12px;
}
.task-highlight {
  border: 2px solid #21ADB3;
  box-shadow: 0 0 0 4px rgba(33, 173, 179, 0.15);
}
.task-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}
.task-elder-info {
  display: flex;
  align-items: center;
  gap: 8px;
}
.task-elder-avatar {
  flex-shrink: 0;
}
.task-elder-name {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
}
.task-card-body {
  margin-bottom: 12px;
}
.task-service-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 8px;
}
.task-description {
  font-size: 14px;
  color: #606266;
  margin: 0 0 12px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.task-meta {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.task-meta-item {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
}
.meta-label {
  color: #909399;
}
.meta-value {
  color: #303133;
  font-weight: 500;
}
.task-card-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  padding-top: 8px;
  border-top: 1px solid #f0f0f0;
}
.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 24px;
}
.eval-content {
  padding: 8px 0;
}
.eval-task-info {
  background: #f5f7fa;
  border-radius: 8px;
  padding: 12px 16px;
  margin-bottom: 20px;
}
.eval-task-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 4px;
}
.eval-task-desc {
  font-size: 14px;
  color: #606266;
  margin: 0 0 4px;
}
.eval-task-volunteer {
  font-size: 13px;
  color: #909399;
  margin: 0;
}
.eval-rating-item {
  margin-bottom: 20px;
}
.eval-label {
  display: block;
  font-size: 14px;
  font-weight: 500;
  color: #303133;
  margin-bottom: 8px;
}
.pay-dialog { text-align:center; }
.pay-task-title { margin:0 0 8px; font-size:15px; font-weight:600; color:#303133; }
.pay-fee { margin:0 0 12px; font-size:14px; color:#606266; }
.pay-fee-num { color:#f56c6c; font-size:20px; }
.pay-qrcode { display:flex; justify-content:center; }
</style>
