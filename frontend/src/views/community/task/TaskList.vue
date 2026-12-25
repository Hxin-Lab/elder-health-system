<template>
  <div class="task-list-container">
    <div class="header-bar">
      <h2 class="page-title">任务管理</h2>
      <el-button type="primary" @click="showPublishDialog">
        <el-icon><Plus /></el-icon> 发布任务
      </el-button>
    </div>

    <el-card shadow="never" class="filter-card">
      <el-form :model="filter" inline>
        <el-form-item label="状态">
          <el-select v-model="filter.status" placeholder="全部" clearable style="width: 140px">
            <el-option label="待接单" value="PENDING" />
            <el-option label="已指派" value="ASSIGNED" />
            <el-option label="进行中" value="IN_PROGRESS" />
            <el-option label="待确认完成" value="WAIT_CONFIRM" />
            <el-option label="待付款" value="WAIT_PAY" />
            <el-option label="待确认到账" value="WAIT_SETTLE" />
            <el-option label="已完成" value="COMPLETED" />
            <el-option label="已取消" value="CANCELLED" />
          </el-select>
        </el-form-item>
        <el-form-item label="服务类型">
          <el-select v-model="filter.serviceType" placeholder="全部" clearable style="width: 140px">
            <el-option label="探访" value="VISIT" />
            <el-option label="陪伴" value="COMPANION" />
            <el-option label="清洁" value="CLEAN" />
            <el-option label="代买" value="ERRAND" />
            <el-option label="陪诊" value="ACCOMPANY" />
            <el-option label="维修" value="REPAIR" />
          </el-select>
        </el-form-item>
        <el-form-item label="日期">
          <el-date-picker
            v-model="filter.dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始"
            end-placeholder="结束"
            value-format="YYYY-MM-DD"
            style="width: 220px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="resetFilter">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <el-tooltip content="点击对应行可查看任务进度" placement="top">
      <el-table :data="list" v-loading="loading" stripe style="width: 100%" highlight-current-row @row-click="showTaskProgress">
        <el-table-column prop="title" label="任务名称" min-width="160" show-overflow-tooltip />
        <el-table-column label="服务类型" width="110">
          <template #default="{ row }">
            <el-tag size="small">{{ serviceLabel(row.serviceType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="elderName" label="长者" width="100" />
        <el-table-column prop="volunteerName" label="志愿者" width="100">
          <template #default="{ row }">{{ row.volunteerName || '-' }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
            <el-tag v-if="row.anomalyFlag" type="danger" size="small" style="margin-left:4px">异常</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="scheduledTime" label="计划时间" width="160">
          <template #default="{ row }">{{ formatTime(row.scheduledTime) }}</template>
        </el-table-column>
        <el-table-column prop="completedTime" label="完成时间" width="160">
          <template #default="{ row }">{{ row.completedTime ? formatTime(row.completedTime) : '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <div @click.stop>
            <el-button type="primary" link size="small" @click="viewTask(row)">详情</el-button>
            <el-button v-if="canEdit(row)" type="primary" link size="small" @click="editTask(row)">编辑</el-button>
            <el-button v-if="row.status==='PENDING' && (row.volunteerNum || 1) === 1" type="success" link size="small" @click="openAssign(row)">指派</el-button>
            <el-button v-if="row.status==='PENDING'" type="danger" link size="small" @click="deleteTask(row)">取消</el-button>
            <el-button v-if="row.status==='WAIT_CONFIRM'" type="success" link size="small" @click="confirmComplete(row)">确认完成</el-button>
            <el-button v-if="row.status==='WAIT_PAY' || row.status==='WAIT_SETTLE'" type="warning" link size="small" @click="openPay(row)">收款码/付款</el-button>
            </div>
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
          @size-change="fetchList"
        />
      </div>
      </el-tooltip>
    </el-card>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" title="任务详情" width="520px" align-center>
      <div v-if="detailRow">
        <el-descriptions :column="1" border size="small">
          <el-descriptions-item label="任务名称">{{ detailRow.title }}</el-descriptions-item>
          <el-descriptions-item label="服务类型">{{ serviceLabel(detailRow.serviceType) }}</el-descriptions-item>
          <el-descriptions-item label="任务类型">{{ detailRow.taskType === 'PAID' ? '有偿' : '公益' }}</el-descriptions-item>
          <el-descriptions-item label="服务长者">{{ detailRow.elderName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="任务来源">{{ detailRow.taskSource === 'PUBLIC' ? '公开发布' : detailRow.taskSource === 'ASSIGNED' ? '管理员指派' : '-' }}</el-descriptions-item>
          <el-descriptions-item label="志愿者">{{ detailRow.volunteerName || '-' }}</el-descriptions-item>
          <el-descriptions-item v-if="detailRow.assignType" label="指派方式">{{ detailRow.assignType === 'ADMIN' ? '管理员指派' : detailRow.assignType === 'VOLUNTEER' ? '志愿者抢单' : detailRow.assignType }}</el-descriptions-item>
          <el-descriptions-item v-if="detailRow.rejectReason" label="拒绝原因">{{ detailRow.rejectReason }}</el-descriptions-item>
          <el-descriptions-item label="计划时间">{{ formatTime(detailRow.requiredStart || detailRow.scheduledTime) }}</el-descriptions-item>
          <el-descriptions-item label="完成时间">{{ formatTime(detailRow.completedTime) || '-' }}</el-descriptions-item>
          <el-descriptions-item label="服务地址">{{ detailRow.location || '-' }}</el-descriptions-item>
          <el-descriptions-item label="预估时长">{{ detailRow.estimatedHours ?? '-' }}小时</el-descriptions-item>
          <el-descriptions-item label="实际时长">{{ detailRow.actualHours ?? '-' }}小时</el-descriptions-item>
          <el-descriptions-item label="志愿者人数">{{ detailRow.volunteerNum ?? 1 }}人</el-descriptions-item>
          <el-descriptions-item label="紧急程度">{{ {NORMAL:'普通',URGENT:'紧急',EMERGENCY:'危急'}[detailRow.emergencyLevel] || detailRow.emergencyLevel || '-' }}</el-descriptions-item>
          <el-descriptions-item v-if="detailRow.taskType === 'PAID'" label="费用">{{ detailRow.fee ?? 0 }}元</el-descriptions-item>
          <el-descriptions-item v-if="detailRow.taskType === 'PAID'" label="支付方式">{{ {CASH:'现金',ALIPAY:'支付宝',WECHAT:'微信'}[detailRow.paymentMethod] || '-' }}</el-descriptions-item>
          <el-descriptions-item label="任务描述">{{ detailRow.description || '-' }}</el-descriptions-item>
          <el-descriptions-item label="取消原因">{{ detailRow.cancelReason || '-' }}</el-descriptions-item>
          <el-descriptions-item v-if="detailRow.anomalyFlag" label="异常标记">
            <el-tag type="danger" size="small">异常</el-tag>
            <span style="margin-left:8px">{{ detailRow.anomalyDesc || '' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="状态"><StatusTag :status="detailRow.status" /></el-descriptions-item>
        </el-descriptions>
      </div>
    </el-dialog>

    <!-- 发布任务 Dialog -->
    <el-dialog v-model="publishVisible" :title="editingId ? '编辑任务' : '发布任务'" width="620px" :close-on-click-modal="false">
      <el-form ref="publishFormRef" :model="publishForm" :rules="publishRules" label-width="100px">
        <el-form-item label="任务名称" prop="title">
          <el-input v-model="publishForm.title" placeholder="请输入任务名称" />
        </el-form-item>
        <el-form-item label="任务类型" prop="taskType">
          <el-radio-group v-model="publishForm.taskType">
            <el-radio value="PUBLIC_WELFARE">公益</el-radio>
            <el-radio value="PAID">有偿</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="服务类型" prop="serviceType">
          <el-select v-model="publishForm.serviceType" placeholder="请选择" style="width: 100%">
            <el-option label="上门探访" value="VISIT" />
            <el-option label="精神陪伴" value="COMPANION" />
            <el-option label="卫生打扫" value="CLEAN" />
            <el-option label="代买代办" value="ERRAND" />
            <el-option label="陪同就医" value="ACCOMPANY" />
            <el-option label="维修" value="REPAIR" />
            <el-option label="其他" value="OTHER" />
          </el-select>
        </el-form-item>
        <el-form-item label="服务长者" prop="elderId">
          <el-select v-model="publishForm.elderId" placeholder="请选择长者" filterable style="width: 100%">
            <el-option
              v-for="e in elderOptions"
              :key="e.id"
              :label="e.name + ' (' + e.phone + ')'"
              :value="e.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="任务描述" prop="description">
          <el-input v-model="publishForm.description" type="textarea" :rows="3" placeholder="任务描述" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="开始时间" prop="requiredStart">
              <el-date-picker v-model="publishForm.requiredStart" type="datetime" placeholder="选择开始时间" style="width:100%" value-format="YYYY-MM-DD HH:mm:ss" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束时间" prop="requiredEnd">
              <el-date-picker v-model="publishForm.requiredEnd" type="datetime" placeholder="选择结束时间" style="width:100%" value-format="YYYY-MM-DD HH:mm:ss" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="预估时长(h)">
              <el-input v-model="publishForm.estimatedHours" type="number" step="0.1" min="0.5" max="24" placeholder="小时" @input="onHoursInput" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="需要人数">
              <el-input v-model="publishForm.volunteerNum" type="number" step="1" min="1" max="20" placeholder="人" @input="val => publishForm.volunteerNum = parseInt(val) || 1" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="紧急程度">
              <el-select v-model="publishForm.emergencyLevel" style="width:100%">
                <el-option label="普通" value="NORMAL" />
                <el-option label="紧急" value="URGENT" />
                <el-option label="危急" value="EMERGENCY" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="服务地址" prop="location">
          <el-input v-model="publishForm.location" placeholder="服务地址" />
        </el-form-item>
        <el-row :gutter="16" v-if="publishForm.taskType === 'PAID'">
          <el-col :span="12">
            <el-form-item label="费用(元)">
              <el-input-number v-model="publishForm.fee" :min="0" :step="10" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="支付方式">
              <el-select v-model="publishForm.paymentMethod" style="width:100%">
                <el-option label="现金" value="CASH" />
                <el-option label="支付宝" value="ALIPAY" />
                <el-option label="微信" value="WECHAT" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="publishVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitPublish">{{ editingId ? '保存' : '发布' }}</el-button>
      </template>
    </el-dialog>

    <!-- 指派志愿者 Dialog -->
    <el-dialog v-model="assignVisible" title="指派志愿者" width="620px" align-center :close-on-click-modal="false">
      <el-form :model="assignForm" label-width="100px">
        <el-form-item label="任务名称">
          <span class="assign-task-title">{{ assignTaskRow?.title }}</span>
        </el-form-item>
        <el-form-item label="服务类型">
          <el-tag size="small" type="info">{{ serviceLabel(assignTaskRow?.serviceType) }}</el-tag>
        </el-form-item>
        <el-form-item label="选择志愿者" required>
          <el-select v-model="assignForm.volunteerId" placeholder="请选择志愿者" filterable style="width:100%">
            <el-option
              v-for="v in volunteerOptions"
              :key="v.id"
              :label="v.realName + '  ' + v.phone"
              :value="v.id"
            >
              <span class="volunteer-option">{{ v.realName }}<span class="vol-phone">{{ v.phone }}</span></span>
            </el-option>
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="assignVisible = false">取消</el-button>
        <el-button type="primary" :loading="assigning" @click="submitAssign">确认指派</el-button>
      </template>
    </el-dialog>

    <!-- 任务进度 Dialog -->
    <el-dialog v-model="taskProgressVisible" title="任务进度" width="520px" align-center>
      <div v-if="taskProgressRow">
        <h4 style="margin:0 0 4px">{{ taskProgressRow.title }}</h4>
        <p style="margin:0 0 16px;color:#909399;font-size:13px">{{ taskProgressRow.description || '' }}</p>
        <el-steps :active="taskProgressActive" direction="vertical" align-center>
          <el-step title="任务发布" :description="formatTime(taskProgressRow.createdAt) || '-'" />
          <el-step title="已接单" :description="taskProgressRow.volunteerName || '待接单'" />
          <template v-if="taskProgressRow.status === 'CANCELLED'">
            <el-step title="已取消" description="任务已取消" />
          </template>
          <template v-else>
            <el-step title="签到" :description="formatTime(taskProgressRow.checkinTime) || '未签到'">
              <template #description>
                <div>{{ formatTime(taskProgressRow.checkinTime) || '未签到' }}</div>
                <el-image v-if="taskProgressRow.checkinPhoto" :src="taskProgressRow.checkinPhoto" fit="cover" style="width:60px;height:60px;border-radius:6px;cursor:pointer;margin-top:6px" :preview-src-list="[taskProgressRow.checkinPhoto]" />
              </template>
            </el-step>
            <el-step title="签退" :description="formatTime(taskProgressRow.checkoutTime) || '未签退'">
              <template #description>
                <div>{{ formatTime(taskProgressRow.checkoutTime) || '未签退' }}</div>
                <el-image v-if="taskProgressRow.checkoutPhoto" :src="taskProgressRow.checkoutPhoto" fit="cover" style="width:60px;height:60px;border-radius:6px;cursor:pointer;margin-top:6px" :preview-src-list="[taskProgressRow.checkoutPhoto]" />
              </template>
            </el-step>
            <el-step title="已完成" :description="taskProgressRow.status === 'COMPLETED' ? formatTime(taskProgressRow.checkoutTime) || '-' : '进行中'" />
            <el-step v-if="taskProgressRow.anomalyFlag" title="异常" :description="taskProgressRow.anomalyDesc || ''" status="error" />
          </template>
          <div v-if="taskProgressRow.evalRating" style="margin-top:16px;padding:12px;background:#f5f7fa;border-radius:8px">
            <div style="display:flex;align-items:center;gap:8px;margin-bottom:4px">
              <span style="font-weight:600">任务评价</span>
              <el-rate :model-value="taskProgressRow.evalRating" disabled size="small" />
            </div>
            <div v-if="taskProgressRow.evalContent" style="color:#606266;font-size:13px;margin-bottom:6px">{{ taskProgressRow.evalContent }}</div>
            <div v-if="taskProgressRow.evalImages" style="display:flex;gap:6px;flex-wrap:wrap">
              <el-image v-for="(img,i) in parseEvalImages(taskProgressRow.evalImages)" :key="i" :src="img" fit="cover" style="width:64px;height:64px;border-radius:6px;cursor:pointer" :preview-src-list="parseEvalImages(taskProgressRow.evalImages)" />
            </div>
          </div>
        </el-steps>
      </div>
    </el-dialog>

    <!-- 扫码付款 Dialog -->
    <el-dialog v-model="payVisible" title="扫码付款" width="360px" align-center :close-on-click-modal="false">
      <div v-if="payTask" class="pay-dialog">
        <p class="pay-task-title">{{ payTask.title }}</p>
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
import { ref, reactive, watch, onMounted } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import StatusTag from '@/components/StatusTag.vue'
import request from '@/utils/request'

const list = ref([])
const loading = ref(false)
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)

const filter = reactive({
  status: '',
  serviceType: '',
  dateRange: null,
})

const publishVisible = ref(false)
const submitting = ref(false)
const publishFormRef = ref(null)
const elderOptions = ref([])
const volunteerOptions = ref([])
const assignVisible = ref(false)
const assignTaskRow = ref(null)
const assigning = ref(false)
const assignForm = reactive({ volunteerId: null })

// 任务进度
const taskProgressVisible = ref(false)
const taskProgressRow = ref(null)
const taskProgressActive = ref(0)

function showTaskProgress(row) {
  taskProgressRow.value = row
  if (row.status === 'CANCELLED') {
    taskProgressActive.value = 2
  } else if (row.anomalyFlag) {
    taskProgressActive.value = 6
  } else if (row.checkinTime && row.checkoutTime || row.status === 'COMPLETED') {
    taskProgressActive.value = 5
  } else if (row.checkinTime) {
    taskProgressActive.value = 4
  } else if (row.volunteerName) {
    taskProgressActive.value = 2
  } else {
    taskProgressActive.value = 1
  }
  taskProgressVisible.value = true
}

const publishForm = reactive({
  title: '',
  taskType: 'PUBLIC_WELFARE',
  serviceType: '',
  elderId: null,
  description: '',
  requiredStart: '',
  requiredEnd: '',
  estimatedHours: 1,
  volunteerNum: 1,
  emergencyLevel: 'NORMAL',
  location: '',
  fee: 0,
  paymentMethod: 'CASH',
})

// 确保数字类型
publishForm.estimatedHours = Number(publishForm.estimatedHours)
publishForm.volunteerNum = Number(publishForm.volunteerNum)

const publishRules = {
  title: [{ required: true, message: '请输入任务名称', trigger: 'blur' }],
  serviceType: [{ required: true, message: '请选择服务类型', trigger: 'change' }],
  elderId: [{ required: true, message: '请选择长者', trigger: 'change' }],
  requiredStart: [
    { required: true, message: '请选择开始时间', trigger: 'change' },
    { validator: (r, v, cb) => { if (v && new Date(v) < new Date()) return cb(new Error('开始时间不能早于当前时间')); cb() }, trigger: 'change' }
  ],
  requiredEnd: [
    { validator: (r, v, cb) => { if (v && publishForm.requiredStart && new Date(v) <= new Date(publishForm.requiredStart)) return cb(new Error('结束时间必须大于开始时间')); cb() }, trigger: 'change' }
  ],
  location: [{ required: true, message: '请输入服务地址', trigger: 'blur' }],
}

// 选择开始时间后自动计算结束时间
function autoFillEndTime() {
  if (publishForm.requiredStart && publishForm.estimatedHours) {
    const start = new Date(publishForm.requiredStart)
    const end = new Date(start.getTime() + Number(publishForm.estimatedHours) * 3600000)
    const pad = n => String(n).padStart(2, '0')
    publishForm.requiredEnd = `${end.getFullYear()}-${pad(end.getMonth()+1)}-${pad(end.getDate())} ${pad(end.getHours())}:${pad(end.getMinutes())}:${pad(end.getSeconds())}`
  }
}
watch(() => publishForm.requiredStart, autoFillEndTime)
watch(() => publishForm.estimatedHours, autoFillEndTime)

function statusLabel(s) {
  const map = { PENDING: '待接单', ASSIGNED: '已指派', IN_PROGRESS: '进行中', SERVING: '进行中', WAIT_CONFIRM: '待确认完成', WAIT_PAY: '待付款', WAIT_SETTLE: '待确认到账', COMPLETED: '已完成', CANCELLED: '已取消' }
  return map[s] || s || '-'
}
function statusType(s) {
  const map = { PENDING: 'info', ASSIGNED: '', IN_PROGRESS: 'warning', SERVING: 'warning', WAIT_CONFIRM: 'warning', WAIT_PAY: 'danger', WAIT_SETTLE: 'primary', COMPLETED: 'success', CANCELLED: 'info' }
  return map[s] || 'info'
}
function serviceLabel(t) {
  const map = { VISIT:'上门探访', ESCORT:'陪同就医', ACCOMPANY:'陪同就医', SHOPPING:'代买代办', ERRAND:'代买代办', CLEAN:'卫生打扫', CLEANING:'卫生打扫', COMPANION:'精神陪伴', BATHING:'助浴', CARE:'陪护', REHAB:'康复理疗', REPAIR:'维修', OTHER:'其他' }
  return map[t] || t || '-'
}
function parseEvalImages(s) {
  try { return JSON.parse(s) || [] } catch { return [] }
}
function formatTime(t) {
  if (!t) return '-'
  return new Date(t).toLocaleString('zh-CN', { hour12: false })
}

async function fetchList() {
  loading.value = true
  try {
    const params = { page: page.value, pageSize: pageSize.value }
    if (filter.status) params.status = filter.status
    if (filter.serviceType) params.serviceType = filter.serviceType
    if (filter.dateRange) {
      params.startDate = filter.dateRange[0]
      params.endDate = filter.dateRange[1]
    }
    const res = await request.get('/api/community/tasks/list', { params })
    const d = res.data ?? res
    list.value = d.records ?? d.list ?? d.items ?? d ?? []
    total.value = d.total ?? list.value.length
  } catch {
    list.value = []
  } finally {
    loading.value = false
  }
}

function handleSearch() { page.value = 1; fetchList() }
function resetFilter() {
  filter.status = ''
  filter.serviceType = ''
  filter.dateRange = null
  page.value = 1
  fetchList()
}

const detailVisible = ref(false)
const detailRow = ref(null)

function canEdit(row) {
  return row.status === 'PENDING'
}

function viewTask(row) {
  detailRow.value = row
  detailVisible.value = true
}

function editTask(row) {
  Object.assign(publishForm, {
    title: row.title || '',
    taskType: row.taskType || 'PUBLIC_WELFARE',
    serviceType: row.serviceType || '',
    elderId: row.elderId || null,
    description: row.description || '',
    requiredStart: row.requiredStart || '',
    requiredEnd: row.requiredEnd || '',
    estimatedHours: row.estimatedHours ?? 1,
    volunteerNum: row.volunteerNum ?? 1,
    emergencyLevel: row.emergencyLevel || 'NORMAL',
    location: row.location || '',
    fee: row.fee ?? 0,
    paymentMethod: row.paymentMethod || 'CASH',
  })
  editingId.value = row.id
  fetchElderOptions()
  publishVisible.value = true
}

const editingId = ref(null)

function onHoursInput(val) {
  if (val !== undefined && val !== null && val !== '') {
    publishForm.estimatedHours = Math.round(parseFloat(val) * 10) / 10
  }
}

function deleteTask(row) {
  if (row.status !== 'PENDING') {
    ElMessage.warning('任务已被接单，无法取消')
    return
  }
  const msg = `<div style="margin-bottom:8px"><b>任务：</b>${row.title}</div><div style="margin-bottom:12px"><b>服务类型：</b>${serviceLabel(row.serviceType)}</div><div>请输入取消原因：</div>`
  ElMessageBox.prompt(msg, '取消任务', {
    confirmButtonText: '确认取消',
    cancelButtonText: '再想想',
    type: 'warning',
    dangerouslyUseHTMLString: true,
    inputPlaceholder: '选填，如不填直接确认即可'
  }).then(async ({ value }) => {
    try {
      await request.post(`/api/community/tasks/${row.id}/cancel`, null, {
        params: { reason: value || '' }
      })
      ElMessage.success('已取消')
      fetchList()
    } catch {
      ElMessage.error('取消失败')
    }
  }).catch(() => {})
}

async function openAssign(row) {
  assignTaskRow.value = row
  assignForm.volunteerId = null
  assignVisible.value = true
  // 加载志愿者列表
  try {
    const res = await request.get('/api/community/volunteers/list')
    volunteerOptions.value = res.data ?? []
  } catch {
    volunteerOptions.value = []
  }
}

async function submitAssign() {
  if (!assignForm.volunteerId) {
    ElMessage.warning('请选择志愿者')
    return
  }
  assigning.value = true
  try {
    const res = await request.post(`/api/community/tasks/${assignTaskRow.value.id}/assign`, null, {
      params: { volunteerId: assignForm.volunteerId }
    })
    if (res.code === 200) {
      ElMessage.success('指派成功')
      assignVisible.value = false
      fetchList()
    } else {
      ElMessage.error(res.msg || '指派失败')
    }
  } catch(err) {
    ElMessage.error(err.message || '指派失败')
  } finally {
    assigning.value = false
  }
}

async function fetchElderOptions() {
  try {
    const res = await request.get('/api/community/elder/list', { params: { page: 1, pageSize: 999 } })
    elderOptions.value = res.data?.records ?? []
  } catch {
    elderOptions.value = []
  }
}

function showPublishDialog() {
  editingId.value = null
  Object.assign(publishForm, {
    title: '', taskType: 'PUBLIC_WELFARE', serviceType: '', elderId: null,
    description: '', requiredStart: '', requiredEnd: '', estimatedHours: 1,
    volunteerNum: 1, emergencyLevel: 'NORMAL', location: '', fee: 0, paymentMethod: 'CASH'
  })
  fetchElderOptions()
  publishVisible.value = true
}

async function submitPublish() {
  const valid = await publishFormRef.value.validate().catch(() => false)
  if (!valid) return
  if (publishForm.taskType === 'PAID' && (!publishForm.fee || Number(publishForm.fee) <= 0)) {
    ElMessage.warning('有偿任务金额必须大于0元')
    return
  }
  submitting.value = true
  try {
    if (editingId.value) {
      await request.put(`/api/community/tasks/${editingId.value}`, publishForm)
      ElMessage.success('任务已更新')
    } else {
      await request.post('/api/community/tasks', publishForm)
      editingId.value ? ElMessage.success('任务已更新') : ElMessage.success('任务已发布')
    }
    publishVisible.value = false
    editingId.value = null
    fetchList()
  } catch(err) {
    ElMessage.error(err.message || '操作失败')
  } finally {
    submitting.value = false
  }
}

// 确认完成 / 扫码付款
const payVisible = ref(false)
const payTask = ref(null)

function openPay(row) {
  payTask.value = row
  payVisible.value = true
}

async function confirmComplete(row) {
  try {
    await ElMessageBox.confirm(
      `确认志愿者已完成任务「${row.title}」？确认后将进入付款环节。`,
      '确认完成',
      { confirmButtonText: '确认完成', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await request.post(`/api/community/tasks/${row.id}/confirm-complete`)
    ElMessage.success('已确认完成')
    fetchList()
  } catch (e) {
    ElMessage.error(e?.message || '操作失败')
  }
}

async function markPaid() {
  try {
    await request.post(`/api/community/tasks/${payTask.value.id}/mark-paid`)
    ElMessage.success('已标记付款，等待志愿者确认到账')
    payVisible.value = false
    fetchList()
  } catch (e) {
    ElMessage.error(e?.message || '操作失败')
  }
}

onMounted(fetchList)
</script>

<style scoped>
.task-list-container {
  padding: 20px;
}
.header-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}
.page-title {
  font-size: 22px;
  font-weight: 600;
  margin: 0;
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
.assign-task-title { font-weight:600; color:#303133; }
.volunteer-option { display:flex; align-items:center; gap:12px; }
.vol-phone { color:#909399; font-size:12px; }
:deep(.el-table__row) { cursor:pointer; }
.pay-dialog { text-align:center; }
.pay-task-title { margin:0 0 8px; font-size:15px; font-weight:600; color:#303133; }
.pay-fee { margin:0 0 12px; font-size:14px; color:#606266; }
.pay-fee-num { color:#f56c6c; font-size:20px; }
.pay-qrcode { display:flex; justify-content:center; }
</style>
