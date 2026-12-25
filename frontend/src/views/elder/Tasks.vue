<template>
  <div class="tasks-container">
    <el-row justify="space-between" align="middle" class="header-row">
      <el-col :span="12">
        <h1 class="page-title">服务任务</h1>
      </el-col>
      <el-col :span="12" class="text-right">
        <el-button type="primary" @click="showCreateDialog = true">
          <el-icon><Plus /></el-icon>
          发布需求
        </el-button>
      </el-col>
    </el-row>

    <el-tabs v-model="activeTab" class="task-tabs">
      <el-tab-pane label="我的服务" name="mine">
        <div v-if="loading" v-loading="loading" class="loading-wrapper" />
        <div v-else-if="myTasks.length === 0" class="empty-state">
          <el-empty description="暂无服务任务" />
        </div>
        <div v-else class="task-list">
          <el-row :gutter="20">
            <el-col
              v-for="task in myTasks"
              :key="task.id"
              :xs="24"
              :sm="12"
              :lg="8"
            >
              <el-card class="task-card" shadow="hover">
                <div class="task-header">
                  <h3 class="task-title">{{ task.title }}</h3>
                  <el-badge
                    :value="statusLabel(task.status)"
                    :type="statusType(task.status)"
                  />
                </div>
                <div class="task-body">
                  <p class="task-desc">{{ task.description }}</p>
                  <div class="task-info">
                    <div class="task-info-item">
                      <span class="info-label">类型</span>
                      <span class="info-value">{{ typeLabel(task.serviceType) }}</span>
                    </div>
                    <div class="task-info-item" v-if="task.taskType === 'PAID'">
                      <span class="info-label">费用</span>
                      <span class="info-value" style="color:#f56c6c">¥{{ task.fee ?? 0 }}</span>
                    </div>
                    <div class="task-info-item">
                      <span class="info-label">发布时间</span>
                      <span class="info-value">{{ formatDateTime(task.createdAt) }}</span>
                    </div>
                    <div class="task-info-item" v-if="task.status !== 'PENDING'">
                      <span class="info-label">志愿者</span>
                      <span class="info-value">{{ task.volunteerName || '-' }}</span>
                    </div>
                    <div class="task-info-item" v-if="task.status !== 'PENDING' && task.volunteerPhone">
                      <span class="info-label">联系电话</span>
                      <span class="info-value">{{ task.volunteerPhone }}</span>
                    </div>
                    <div class="task-info-item" v-if="task.location">
                      <span class="info-label">服务地点</span>
                      <span class="info-value">{{ task.location }}</span>
                    </div>
                  </div>
                </div>
                <div class="task-card-footer" v-if="task.status==='COMPLETED'" @click.stop>
                  <div v-if="task.evalRating" @click="viewEval(task)" style="cursor:pointer;display:flex;align-items:center;gap:6px">
                    <el-rate :model-value="task.evalRating" disabled size="small" />
                    <span style="color:#21ADB3;font-size:12px">查看评价</span>
                  </div>
                  <el-button v-else type="warning" size="small" plain @click="openEval(task)">评价</el-button>
                </div>
                <div class="task-card-footer" v-if="task.status==='WAIT_CONFIRM' || task.status==='WAIT_PAY' || task.status==='WAIT_SETTLE'" @click.stop>
                  <el-button v-if="task.status==='WAIT_CONFIRM'" type="success" size="small" plain @click="confirmComplete(task)">确认完成</el-button>
                  <el-button v-if="task.status==='WAIT_PAY' || task.status==='WAIT_SETTLE'" type="warning" size="small" plain @click="openPay(task)">收款码/付款</el-button>
                </div>
              </el-card>
            </el-col>
          </el-row>
        </div>
        <div v-if="myTotal > 0" class="pagination-wrap">
          <el-pagination
            v-model:current-page="myPage"
            :page-size="myPageSize"
            :page-sizes="[10, 20, 50]"
            :total="myTotal"
            layout="total, sizes, prev, pager, next, jumper"
            @current-change="fetchMyTasks"
            @size-change="fetchMyTasks"
          />
        </div>
      </el-tab-pane>

      <!-- 发布需求 Tab -->
      <el-tab-pane label="发布需求" name="publish">
        <div v-if="loading" v-loading="loading" class="loading-wrapper" />
        <div v-else-if="publishedTasks.length === 0" class="empty-state">
          <el-empty description="暂无已发布的需求" />
        </div>
        <div v-else class="task-list">
          <el-row :gutter="20">
            <el-col
              v-for="task in publishedTasks"
              :key="task.id"
              :xs="24"
              :sm="12"
              :lg="8"
            >
              <el-card class="task-card" shadow="hover">
                <div class="task-header">
                  <h3 class="task-title">{{ task.title }}</h3>
                  <el-badge
                    :value="statusLabel(task.status)"
                    :type="statusType(task.status)"
                  />
                </div>
                <div class="task-body">
                  <p class="task-desc">{{ task.description }}</p>
                  <div class="task-info">
                    <div class="task-info-item">
                      <span class="info-label">类型</span>
                      <span class="info-value">{{ typeLabel(task.serviceType) }}</span>
                    </div>
                    <div class="task-info-item" v-if="task.taskType === 'PAID'">
                      <span class="info-label">费用</span>
                      <span class="info-value" style="color:#f56c6c">¥{{ task.fee ?? 0 }}</span>
                    </div>
                    <div class="task-info-item">
                      <span class="info-label">发布时间</span>
                      <span class="info-value">{{ formatDateTime(task.createdAt) }}</span>
                    </div>
                    <div class="task-info-item">
                      <span class="info-label">服务时间</span>
                      <span class="info-value">{{ formatDateTime(task.requiredStart) }}</span>
                    </div>
                    <div class="task-info-item" v-if="task.location">
                      <span class="info-label">服务地点</span>
                      <span class="info-value">{{ task.location }}</span>
                    </div>
                    <div class="task-info-item">
                      <span class="info-label">时长/人数</span>
                      <span class="info-value">{{ task.estimatedHours || 1 }}h / {{ task.volunteerNum || 1 }}人</span>
                    </div>
                    <div class="task-info-item">
                      <span class="info-label">紧急程度</span>
                      <span class="info-value">{{ {NORMAL:'普通',URGENT:'紧急',EMERGENCY:'危急'}[task.emergencyLevel] || '-' }}</span>
                    </div>
                  </div>
                </div>
                <div class="task-card-footer" v-if="task.status==='PENDING'" @click.stop>
                  <el-button type="danger" size="small" plain @click="handleCancel(task)">取消需求</el-button>
                </div>
              </el-card>
            </el-col>
          </el-row>
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 创建任务 Dialog -->
    <el-dialog
      v-model="showCreateDialog"
      title="发布需求"
      width="620px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-form ref="createFormRef" :model="createForm" :rules="createRules" label-width="100px">
        <el-form-item label="任务名称" prop="title">
          <el-input v-model="createForm.title" placeholder="请输入任务名称" />
        </el-form-item>
        <el-form-item label="任务类型" prop="taskType">
          <el-radio-group v-model="createForm.taskType">
            <el-radio value="PUBLIC_WELFARE">公益</el-radio>
            <el-radio value="PAID">有偿</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="服务类型" prop="type">
          <el-select v-model="createForm.type" placeholder="请选择" style="width:100%">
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
          <el-input v-model="createForm.description" type="textarea" :rows="3" placeholder="请详细描述您的需求" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="开始时间" prop="expectedTime">
              <el-date-picker v-model="createForm.expectedTime" type="datetime" placeholder="选择开始时间" style="width:100%" value-format="YYYY-MM-DD HH:mm:ss" popper-placement="top" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束时间" prop="requiredEnd">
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
    <el-dialog v-model="evalVisible" title="评价服务" width="460px" align-center :close-on-click-modal="false">
      <div v-if="evalTask" class="eval-dialog">
        <div class="eval-task-info">
          <el-icon :size="20" color="#21ADB3"><List /></el-icon>
          <span class="eval-task-title">{{ evalTask.title }}</span>
        </div>
        <el-divider style="margin:12px 0" />
        <div class="eval-section">
          <span class="eval-label">服务评分</span>
          <el-rate v-model="evalForm.rating" :colors="['#F56C6C','#E6A23C','#67C23A']" :texts="['非常差','较差','一般','满意','非常满意']" show-text size="large" />
        </div>
        <div class="eval-section">
          <span class="eval-label">评价内容</span>
          <el-input v-model="evalForm.content" type="textarea" :rows="4" placeholder="分享您的服务体验，帮助我们做得更好..." />
        </div>
        <div class="eval-section">
          <span class="eval-label">上传图片</span>
          <el-upload
            :auto-upload="false"
            :show-file-list="true"
            accept="image/*"
            :limit="3"
            list-type="picture-card"
            @change="onEvalImageChange"
          >
            <el-icon><Plus /></el-icon>
          </el-upload>
          <span class="eval-tip">可上传服务相关图片（选填，最多3张）</span>
        </div>
      </div>
      <template #footer>
        <el-button @click="evalVisible=false">取消</el-button>
        <el-button type="primary" :loading="evalSubmitting" @click="submitEval">提交评价</el-button>
      </template>
    </el-dialog>

    <!-- 查看评价 Dialog -->
    <el-dialog v-model="viewEvalVisible" title="评价详情" width="460px" align-center>
      <div v-if="viewEvalTask" class="eval-dialog">
        <div class="eval-task-info">
          <span class="eval-task-title">{{ viewEvalTask.title }}</span>
        </div>
        <el-divider style="margin:12px 0" />
        <div class="eval-section">
          <span class="eval-label">服务评分</span>
          <el-rate :model-value="viewEvalTask.evalRating" disabled size="large" show-text :texts="['非常差','较差','一般','满意','非常满意']" />
        </div>
        <div class="eval-section" v-if="viewEvalTask.evalContent">
          <span class="eval-label">评价内容</span>
          <p style="color:#606266;font-size:14px;line-height:1.6">{{ viewEvalTask.evalContent }}</p>
        </div>
        <div class="eval-section" v-if="viewEvalTask.evalImages">
          <span class="eval-label">评价图片</span>
          <div style="display:flex;gap:8px;flex-wrap:wrap">
            <el-image v-for="(img,i) in parseEvalImages(viewEvalTask.evalImages)" :key="i" :src="img" fit="cover" style="width:80px;height:80px;border-radius:6px;cursor:pointer" :preview-src-list="parseEvalImages(viewEvalTask.evalImages)" />
          </div>
        </div>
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
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { getUser } from '@/utils/auth'

const activeTab = ref('mine')
const loading = ref(false)
const myTasks = ref([])
const myPage = ref(1)
const myPageSize = ref(10)
const myTotal = ref(0)
const publishedTasks = ref([])
const showCreateDialog = ref(false)
const submitting = ref(false)
const createFormRef = ref(null)

// 评价
const evalVisible = ref(false)
const evalTask = ref(null)
const evalSubmitting = ref(false)
const evalForm = reactive({ rating: 0, content: '' })
const evalImages = ref([])
const viewEvalVisible = ref(false)
const viewEvalTask = ref(null)

function viewEval(task) {
  viewEvalTask.value = task
  viewEvalVisible.value = true
}

function parseEvalImages(s) {
  try { return JSON.parse(s) || [] } catch { return [] }
}

function onEvalImageChange(file) {
  evalImages.value.push(file.raw)
}

async function uploadEvalImages() {
  const urls = []
  for (const f of evalImages.value) {
    const fd = new FormData()
    fd.append('file', f)
    fd.append('dir', 'evaluation')
    const r = await request.post('/api/common/file/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
    if (r.code === 200 && r.data?.url) urls.push(r.data.url)
  }
  return JSON.stringify(urls)
}

function openEval(task) {
  evalTask.value = task
  evalForm.rating = 3
  evalForm.content = ''
  evalImages.value = []
  evalVisible.value = true
}

async function submitEval() {
  if (!evalForm.rating) { ElMessage.warning('请评分'); return }
  evalSubmitting.value = true
  try {
    const images = await uploadEvalImages()
    const res = await request.post(`/api/elder/tasks/${evalTask.value.id}/evaluate`, {
      rating: evalForm.rating,
      content: evalForm.content,
      images: images || ''
    })
    if (res.code === 200) {
      ElMessage.success('评价成功')
      evalVisible.value = false
      evalTask.value.evalRating = evalForm.rating
      evalTask.value.evalContent = evalForm.content
      fetchMyTasks()
    } else { ElMessage.error(res.msg || '评价失败') }
  } catch { ElMessage.error('评价失败') }
  finally { evalSubmitting.value = false }
}

const createForm = reactive({
  title: '',
  taskType: 'PUBLIC_WELFARE',
  type: '',
  description: '',
  expectedTime: '',
  requiredEnd: '',
  address: '',
  estimatedHours: 1,
  volunteerNum: 1,
  emergencyLevel: 'NORMAL',
  fee: 0,
  paymentMethod: 'CASH',
})
const createRules = {
  title: [{ required: true, message: '请输入任务名称', trigger: 'blur' }],
  type: [{ required: true, message: '请选择服务类型', trigger: 'change' }],
  expectedTime: [
    { required: true, message: '请选择开始时间', trigger: 'change' },
    { validator: (r, v, cb) => { if (v && new Date(v) < new Date()) return cb(new Error('开始时间不能早于当前时间')); cb() }, trigger: 'change' }
  ],
  requiredEnd: [
    { validator: (r, v, cb) => { if (v && createForm.expectedTime && new Date(v) <= new Date(createForm.expectedTime)) return cb(new Error('结束时间必须大于开始时间')); cb() }, trigger: 'change' }
  ],
  address: [{ required: true, message: '请输入服务地址', trigger: 'blur' }]
}

// 选择开始时间后自动计算结束时间
function autoFillEndTime() {
  if (createForm.expectedTime && createForm.estimatedHours) {
    const start = new Date(createForm.expectedTime)
    const end = new Date(start.getTime() + Number(createForm.estimatedHours) * 3600000)
    const pad = n => String(n).padStart(2, '0')
    createForm.requiredEnd = `${end.getFullYear()}-${pad(end.getMonth()+1)}-${pad(end.getDate())} ${pad(end.getHours())}:${pad(end.getMinutes())}:${pad(end.getSeconds())}`
  }
}
watch(() => createForm.expectedTime, autoFillEndTime)
watch(() => createForm.estimatedHours, autoFillEndTime)

function typeLabel(t) {
  const map = { VISIT:'上门探访', ESCORT:'陪同就医', ACCOMPANY:'陪同就医', SHOPPING:'代买代办', ERRAND:'代买代办', CLEAN:'卫生打扫', CLEANING:'卫生打扫', COMPANION:'精神陪伴', BATHING:'助浴', CARE:'陪护', REHAB:'康复理疗', REPAIR:'维修', OTHER:'其他' }
  return map[t] || t || '-'
}

function statusLabel(s) {
  const map = { PENDING:'待接单', ASSIGNED:'已指派', IN_PROGRESS:'进行中', WAIT_CONFIRM:'待确认完成', WAIT_PAY:'待付款', WAIT_SETTLE:'待确认到账', COMPLETED:'已完成', CANCELLED:'已取消' }
  return map[s] || s
}
function statusType(s) {
  const map = { PENDING:'danger', IN_PROGRESS:'warning', WAIT_CONFIRM:'warning', WAIT_PAY:'danger', WAIT_SETTLE:'primary', COMPLETED:'success', CANCELLED:'info' }
  return map[s] || 'info'
}

function formatDateTime(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  const hour = String(d.getHours()).padStart(2, '0')
  const minute = String(d.getMinutes()).padStart(2, '0')
  return `${year}-${month}-${day} ${hour}:${minute}`
}

async function fetchMyTasks() {
  loading.value = true
  try {
    const res = await request.get('/api/elder/tasks/list', {
      params: { type: 'mine', page: myPage.value, pageSize: myPageSize.value }
    })
    if (res.code === 200) {
      const d = res.data ?? res
      myTasks.value = d.list ?? d.records ?? []
      myTotal.value = d.total ?? myTasks.value.length
    }
  } catch {
    ElMessage.error('获取任务列表失败')
  } finally {
    loading.value = false
  }
}

async function fetchPublishedTasks() {
  loading.value = true
  try {
    const res = await request.get('/api/elder/tasks/list', {
      params: { type: 'published' }
    })
    if (res.code === 200) {
      publishedTasks.value = res.data || []
    }
  } catch {
    ElMessage.error('获取发布任务列表失败')
  } finally {
    loading.value = false
  }
}

function cancelCreate() {
  showCreateDialog.value = false
  createFormRef.value?.resetFields()
  Object.assign(createForm, {
    title: '', taskType: 'PUBLIC_WELFARE', type: '', description: '', expectedTime: '', requiredEnd: '', address: '',
    estimatedHours: 1, volunteerNum: 1, emergencyLevel: 'NORMAL'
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
      title: createForm.title,
      taskType: createForm.taskType,
      serviceType: createForm.type,
      description: createForm.description,
      requiredStart: createForm.expectedTime || null,
      requiredEnd: createForm.requiredEnd || null,
      location: createForm.address,
      estimatedHours: Number(createForm.estimatedHours) || 1,
      volunteerNum: Number(createForm.volunteerNum) || 1,
      emergencyLevel: createForm.emergencyLevel
    }
    // 有偿任务增加金额和支付字段
    if(createForm.taskType == "PAID"){
      payload.fee = createForm.fee
      payload.paymentMethod = createForm.paymentMethod
    }
    const res = await request.post('/api/elder/tasks', payload)
    if (res.code === 200) {
      ElMessage.success('发布成功')
      cancelCreate()
      await fetchPublishedTasks()
    } else {
      ElMessage.error(res.msg || '发布失败')
    }
  } catch(err) {
    ElMessage.error(err.message || '发布失败')
  } finally {
    submitting.value = false
  }
}

async function handleCancel(task) {
  try {
    const msg = `<div style="margin-bottom:8px"><b>任务：</b>${task.title || '-'}</div><div style="margin-bottom:12px"><b>服务类型：</b>${typeLabel(task.serviceType)}</div><div>请输入取消原因：</div>`
    const { value } = await ElMessageBox.prompt(
      msg,
      '取消需求',
      {
        confirmButtonText: '确认取消',
        cancelButtonText: '再想想',
        type: 'warning',
        dangerouslyUseHTMLString: true,
        inputPlaceholder: '选填，如不填直接确认即可'
      }
    )
    const res = await request.post(`/api/elder/tasks/${task.id}/cancel`, null, {
      params: { reason: value || '' }
    })
    if (res.code === 200) {
      ElMessage.success('已取消')
      task.status = 'CANCELLED'
    } else {
      ElMessage.error(res.msg || '取消失败')
    }
  } catch {}
}

watch(activeTab, (val) => {
  if (val === 'mine') {
    fetchMyTasks()
  } else {
    fetchPublishedTasks()
  }
})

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
      `确认志愿者已完成任务「${task.title}」？确认后将进入付款环节。`,
      '确认完成',
      { confirmButtonText: '确认完成', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await request.post(`/api/elder/tasks/${task.id}/confirm-complete`)
    ElMessage.success('已确认完成')
    fetchMyTasks()
  } catch (e) {
    ElMessage.error(e?.message || '操作失败')
  }
}

async function markPaid() {
  try {
    await request.post(`/api/elder/tasks/${payTask.value.id}/mark-paid`)
    ElMessage.success('已标记付款，等待志愿者确认到账')
    payVisible.value = false
    fetchMyTasks()
  } catch (e) {
    ElMessage.error(e?.message || '操作失败')
  }
}

onMounted(() => {
  fetchMyTasks()
})
</script>

<style scoped>
.tasks-container {
  padding: 24px;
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
.task-tabs {
  margin-top: 8px;
}
.loading-wrapper {
  min-height: 200px;
}
.empty-state {
  margin-top: 60px;
}
.task-list {
  margin-top: 8px;
}
.task-card {
  margin-bottom: 20px;
  border-radius: 12px;
}
.task-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}
.task-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
  margin-right: 8px;
}
.task-body {
  margin-bottom: 4px;
}
.task-desc {
  font-size: 14px;
  color: #606266;
  margin: 0 0 12px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.task-info {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.task-info-item {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
}
.info-label {
  color: #909399;
}
.info-value {
  color: #303133;
  font-weight: 500;
}
.task-card-footer {
  display: flex;
  justify-content: flex-end;
  padding-top: 8px;
  margin-top: 8px;
  border-top: 1px solid #f0f0f0;
}
.pagination-wrap { display:flex; justify-content:flex-end; margin-top:20px; }
.eval-dialog { padding:4px 0; }
.eval-task-info { display:flex; align-items:center; gap:8px; }
.eval-task-title { font-size:15px; font-weight:600; color:#303133; }
.eval-section { margin-top:16px; }
.eval-label { display:block; font-size:14px; font-weight:500; color:#303133; margin-bottom:8px; }
.eval-tip { display:block; color:#909399; font-size:12px; margin-top:4px; }
.pay-dialog { text-align:center; }
.pay-task-title { margin:0 0 8px; font-size:15px; font-weight:600; color:#303133; }
.pay-fee { margin:0 0 12px; font-size:14px; color:#606266; }
.pay-fee-num { color:#f56c6c; font-size:20px; }
.pay-qrcode { display:flex; justify-content:center; }
</style>
