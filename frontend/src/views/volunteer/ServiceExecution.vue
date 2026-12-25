<template>
  <div class="service-execution-container volunteer-page" v-loading="pageLoading">
    <div class="page-header">
      <h1 class="page-title">服务执行</h1>
      <el-button @click="goBack">返回我的任务</el-button>
    </div>
    <el-empty v-if="!pageLoading && !assignment" description="任务不存在或无权查看" />
    <template v-if="assignment">
      <el-card class="section">
        <h2>{{ assignment.title }}</h2>
        <el-descriptions :column="1" border>
          <el-descriptions-item label="服务类型">
            {{ serviceTypeLabel(assignment.serviceType) }}
          </el-descriptions-item>
          <el-descriptions-item label="服务地点">{{ assignment.location || '未填写' }}</el-descriptions-item>
          <el-descriptions-item label="计划时间">
            {{ formatDateTime(assignment.requiredStart) }}
          </el-descriptions-item>
          <el-descriptions-item label="服务内容">{{ assignment.description || '未填写' }}</el-descriptions-item>
        </el-descriptions>
      </el-card>
      <el-steps :active="stepIndex" align-center class="section">
        <el-step title="签到" />
        <el-step title="服务" />
        <el-step title="签退" />
      </el-steps>
      <el-card v-if="assignment.hasCheckout" class="section">
        <el-result
          icon="success"
          title="已签退"
          :sub-title="assignment.taskType === 'PAID' ? '请在我的任务中跟进确认与结算' : '本次服务已完成'"
        />
        <p>签到时间：{{ formatDateTime(assignment.checkinTime) }}</p>
        <p>签退时间：{{ formatDateTime(assignment.checkoutTime) }}</p>
        <p>服务时长：{{ assignment.serviceDuration || 0 }} 分钟</p>
      </el-card>
      <el-alert
        v-else-if="assignment.assignmentStatus !== 'IN_PROGRESS'"
        title="当前任务状态不允许签到或签退，请返回我的任务查看进度。"
        type="info"
        :closable="false"
      />
      <template v-else>
        <el-card v-if="currentStep === 'checkin'" class="section">
          <template #header>服务签到</template>
          <p>到达服务地点后确认签到，可选上传一张现场照片。</p>
          <el-upload
            :auto-upload="false"
            :file-list="checkinFiles"
            :limit="1"
            accept="image/*"
            :on-change="selectCheckinPhoto"
            :on-remove="clearCheckinPhoto"
            :on-exceed="photoLimit"
          >
            <el-button>选择签到照片</el-button>
          </el-upload>
          <el-button class="submit" type="primary" :loading="submitting" @click="handleCheckin">
            确认签到
          </el-button>
        </el-card>
        <el-card v-if="currentStep === 'service'" class="section">
          <template #header>服务进行中</template>
          <p>签到时间：{{ formatDateTime(assignment.checkinTime) }}</p>
          <p class="timer">{{ formattedElapsed }}</p>
          <p>服务时长以签到、签退记录为准。</p>
          <el-alert
            v-if="assignment.anomalyFlag"
            :title="assignment.anomalyDesc || '已上报异常'"
            type="warning"
            :closable="false"
          />
          <div class="actions">
            <el-button type="danger" plain @click="openAnomalyReport">上报异常</el-button>
            <el-button type="primary" @click="preparingCheckout = true">下一步：签退</el-button>
          </div>
        </el-card>
        <el-card v-if="currentStep === 'checkout'" class="section">
          <template #header>服务签退</template>
          <p>当前服务时长：{{ formattedElapsed }}</p>
          <p>服务结束后确认签退，可选上传一张现场照片。</p>
          <el-upload
            :auto-upload="false"
            :file-list="checkoutFiles"
            :limit="1"
            accept="image/*"
            :on-change="selectCheckoutPhoto"
            :on-remove="clearCheckoutPhoto"
            :on-exceed="photoLimit"
          >
            <el-button>选择签退照片</el-button>
          </el-upload>
          <div class="actions">
            <el-button @click="preparingCheckout = false">上一步</el-button>
            <el-button type="success" :loading="submitting" @click="handleCheckout">确认签退</el-button>
          </div>
        </el-card>
      </template>
    </template>
    <el-dialog v-model="anomalyVisible" title="上报异常" width="min(420px, calc(100vw - 32px))" :close-on-click-modal="false">
      <el-input
        v-model="anomalyDesc"
        type="textarea"
        :rows="4"
        maxlength="1000"
        show-word-limit
        placeholder="请描述异常情况"
      />
      <template #footer>
        <el-button @click="anomalyVisible = false">取消</el-button>
        <el-button type="danger" :loading="submitting" @click="submitAnomaly">确认上报</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { serviceTypeLabel } from '@/utils/serviceType'
import { formatDateTime, formatElapsedTime } from '@/utils/date'
import { createVolunteerService, validateServicePhoto } from '@/utils/volunteerService'

const service = createVolunteerService(request)

const route = useRoute()
const router = useRouter()
const assignmentId = computed(() => route.params.assignmentId)
const assignment = ref(null)
const pageLoading = ref(false)
const submitting = ref(false)
const preparingCheckout = ref(false)
const checkinFile = ref(null)
const checkoutFile = ref(null)
const checkinFiles = ref([])
const checkoutFiles = ref([])
const anomalyVisible = ref(false)
const anomalyDesc = ref('')
const now = ref(Date.now())
let timer = null
let loadVersion = 0

const currentStep = computed(() => {
  if (!assignment.value?.hasCheckin) return 'checkin'
  return preparingCheckout.value ? 'checkout' : 'service'
})
const stepIndex = computed(() => {
  if (assignment.value?.hasCheckout) return 3
  return { checkin: 0, service: 1, checkout: 2 }[currentStep.value]
})
const formattedElapsed = computed(() => formatElapsedTime(
  assignment.value?.checkinTime,
  assignment.value?.checkoutTime || now.value
))

async function fetchAssignment() {
  const version = ++loadVersion
  pageLoading.value = true
  assignment.value = null
  preparingCheckout.value = false
  clearCheckinPhoto()
  clearCheckoutPhoto()
  anomalyVisible.value = false
  anomalyDesc.value = ''
  try {
    const result = await request.get('/api/volunteer/task-hall/my-tasks/' + assignmentId.value)
    if (version === loadVersion) assignment.value = result.data
  } catch (error) {
    if (version === loadVersion) ElMessage.error(error.message || '获取任务失败')
  } finally {
    if (version === loadVersion) pageLoading.value = false
  }
}

function selectCheckinPhoto(file) {
  selectPhoto(file, checkinFile, checkinFiles)
}

function selectCheckoutPhoto(file) {
  selectPhoto(file, checkoutFile, checkoutFiles)
}

function selectPhoto(file, selected, files) {
  selected.value = null
  files.value = []
  try {
    selected.value = validateServicePhoto(file)
    files.value = [file]
  } catch (error) {
    ElMessage.warning(error.message)
  }
}

function clearCheckinPhoto() {
  checkinFile.value = null
  checkinFiles.value = []
}

function clearCheckoutPhoto() {
  checkoutFile.value = null
  checkoutFiles.value = []
}

function photoLimit() {
  ElMessage.warning('每次最多选择一张照片，请先移除已选照片')
}

async function submitAttendance(action, file) {
  if (submitting.value) return
  submitting.value = true
  try {
    await service.submitAttendance(assignmentId.value, action, file)
    ElMessage.success(action === 'checkin' ? '签到成功' : '签退成功')
    await fetchAssignment()
  } catch (error) {
    ElMessage.error(error.message || '操作失败')
  } finally {
    submitting.value = false
  }
}

function handleCheckin() {
  return submitAttendance('checkin', checkinFile.value)
}

function handleCheckout() {
  return submitAttendance('checkout', checkoutFile.value)
}

async function submitAnomaly() {
  if (submitting.value) return
  const description = anomalyDesc.value.trim()
  if (!description) return ElMessage.warning('请填写异常情况')
  submitting.value = true
  try {
    await service.reportAnomaly(assignmentId.value, description)
    anomalyVisible.value = false
    anomalyDesc.value = ''
    ElMessage.success('异常已上报')
    await fetchAssignment()
  } catch (error) {
    ElMessage.error(error.message || '上报失败')
  } finally {
    submitting.value = false
  }
}

function openAnomalyReport() {
  anomalyDesc.value = ''
  anomalyVisible.value = true
}

function goBack() {
  router.push('/volunteer/my-tasks')
}

watch(assignmentId, fetchAssignment)
onMounted(() => {
  fetchAssignment()
  timer = setInterval(() => { now.value = Date.now() }, 1000)
})
onBeforeUnmount(() => {
  loadVersion++
  clearInterval(timer)
})
</script>

<style scoped src="../../styles/volunteer-page.css"></style>

<style scoped>
.service-execution-container {
  max-width: 800px;
  margin: auto;
}

h2 {
  margin-top: 0;
}

.section {
  margin-bottom: 24px;
}

.actions {
  display: flex;
  gap: 12px;
  margin-top: 20px;
}

.submit {
  margin-top: 20px;
}

.timer {
  font-size: 32px;
  font-weight: bold;
  color: var(--color-primary);
}
</style>
