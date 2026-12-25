<template>
  <div class="my-tasks-container volunteer-page">
    <el-row justify="space-between" align="middle" class="page-header">
      <el-col :span="12">
        <h1 class="page-title">我的任务</h1>
      </el-col>
      <el-col :span="12" class="text-right">
        <el-button type="primary" @click="$router.push('/volunteer/task-hall')">任务大厅</el-button>
      </el-col>
    </el-row>
    <el-tabs v-model="activeTab" class="task-tabs" @tab-change="resetTasks">
      <el-tab-pane label="进行中" name="IN_PROGRESS" />
      <el-tab-pane label="待结算" name="SETTLEMENT" />
      <el-tab-pane label="已完成" name="COMPLETED" />
    </el-tabs>
    <div v-if="loading" v-loading="loading" class="loading-wrapper" />
    <div v-else-if="tasks.length === 0" class="empty-state">
      <el-empty :description="emptyText" />
    </div>
    <div v-else class="task-list">
      <el-row :gutter="20">
        <el-col v-for="task in tasks" :key="task.id" :xs="24" :sm="12" :lg="8">
          <el-tooltip content="点击查看任务进度" placement="top">
            <VolunteerTaskCard :task="task" @click="showProgress(task)">
              <template #tags>
                <div class="task-header-tags">
                  <el-tag v-if="task.anomalyFlag" type="danger" size="small" effect="dark">异常</el-tag>
                  <StatusTag :status="task.status" size="small" />
                </div>
              </template>
              <template #footer>
                <div class="task-time-info" v-if="task.actualStartTime">
                  <span class="time-label">开始时间</span>
                  <span class="time-value">{{ formatDateTime(task.actualStartTime) }}</span>
                </div>
                <div class="task-actions" @click.stop>
                  <el-button
                    v-if="task.status === 'IN_PROGRESS' && !task.hasCheckin"
                    type="primary"
                    @click="openSignDialog(task, 'checkin')"
                  >
                    开始签到
                  </el-button>
                  <el-button
                    v-if="task.hasCheckin && !task.hasCheckout"
                    type="success"
                    @click="openSignDialog(task, 'checkout')"
                  >
                    结束签到
                  </el-button>
                  <el-button
                    v-if="task.status === 'WAIT_SETTLE'"
                    type="success"
                    @click="handleConfirmSettled(task)"
                  >
                    确认到账
                  </el-button>
                  <el-button
                    v-if="task.hasCheckin && !task.hasCheckout && !task.anomalyFlag"
                    type="danger"
                    plain
                    size="small"
                    @click="openAnomalyReport(task)"
                  >
                    上报异常
                  </el-button>
                  <el-button
                    v-if="task.status === 'IN_PROGRESS' && !task.hasCheckin"
                    type="danger"
                    plain
                    size="small"
                    @click="handleCancel(task)"
                  >
                    退出接单
                  </el-button>
                </div>
              </template>
            </VolunteerTaskCard>
          </el-tooltip>
        </el-col>
      </el-row>
    </div>
    <el-dialog
      v-model="signVisible"
      @closed="clearSignPhoto"
      :title="signType === 'checkin' ? '开始签到' : '结束签到'"
      width="min(420px, calc(100vw - 32px))"
      :close-on-click-modal="false"
    >
      <el-upload
        :auto-upload="false"
        :key="signUploadKey"
        :file-list="signPhotoList"
        :on-remove="clearSignPhoto"
        :on-exceed="() => ElMessage.warning('每次最多选择一张照片，请先移除已选照片')"
        accept="image/*"
        :limit="1"
        @change="onSignPhotoChange"
      >
        <el-button type="primary">选择签到照片</el-button>
        <template #tip>
          <div class="upload-tip">可选上传一张现场图片，大小不超过10MB</div>
        </template>
      </el-upload>
      <div v-if="signPhotoPreview" class="sign-photo-preview">
        <img :src="signPhotoPreview" alt="现场照片预览" />
      </div>
      <template #footer>
        <el-button @click="signVisible = false">取消</el-button>
        <el-button type="primary" :loading="signLoading" @click="submitSign">
          {{ signType === 'checkin' ? '确认签到' : '确认签退' }}
        </el-button>
      </template>
    </el-dialog>
    <el-dialog v-model="anomalyVisible" title="上报异常" width="min(420px, calc(100vw - 32px))" :close-on-click-modal="false">
      <el-input
        v-model="anomalyDesc"
        type="textarea"
        :rows="4"
        maxlength="1000"
        show-word-limit
        placeholder="请描述异常情况..."
      />
      <template #footer>
        <el-button @click="anomalyVisible = false">取消</el-button>
        <el-button type="danger" :loading="anomalyLoading" @click="submitAnomalyReport">确认上报</el-button>
      </template>
    </el-dialog>
    <el-dialog v-model="progressVisible" title="任务进度" width="min(520px, calc(100vw - 32px))" align-center>
      <div v-if="progressTask" class="progress-dialog">
        <h4 class="progress-title">{{ progressTask.title }}</h4>
        <p class="progress-desc">{{ progressTask.description }}</p>
        <el-steps :active="progressActive" direction="vertical" align-center class="progress-steps">
          <el-step title="任务发布" :description="formatDateTime(progressTask.createdAt) || '-'" />
          <el-step title="已接单" :description="progressTask.assignType === 'ADMIN' ? '管理员指派' : '志愿者抢单'" />
          <el-step v-if="progressTask.status === 'CANCELLED'" title="已取消" description="任务已取消" />
          <template v-else>
            <el-step title="签到">
              <template #description>
                <div>{{ formatDateTime(progressTask.checkinTime) || '未签到' }}</div>
                <el-image
                  v-if="progressTask.checkinPhoto"
                  :src="progressTask.checkinPhoto"
                  fit="cover"
                  class="attendance-photo"
                  :preview-src-list="[progressTask.checkinPhoto]"
                />
              </template>
            </el-step>
            <el-step title="签退">
              <template #description>
                <div>{{ formatDateTime(progressTask.checkoutTime) || '未签退' }}</div>
                <el-image
                  v-if="progressTask.checkoutPhoto"
                  :src="progressTask.checkoutPhoto"
                  fit="cover"
                  class="attendance-photo"
                  :preview-src-list="[progressTask.checkoutPhoto]"
                />
              </template>
            </el-step>
            <el-step
              title="已完成"
              :description="progressTask.status === 'COMPLETED' ? formatDateTime(progressTask.checkoutTime) || '-' : '进行中'"
            />
            <el-step
              v-if="progressTask.anomalyFlag"
              title="异常"
              :description="progressTask.anomalyDesc || ''"
              status="error"
            />
          </template>
          <div v-if="progressTask.evalRating" class="task-evaluation">
            <div class="evaluation-rating">
              <span class="evaluation-label">任务评价</span>
              <el-rate :model-value="progressTask.evalRating" disabled size="small" />
            </div>
            <div v-if="progressTask.evalContent" class="evaluation-content">
              {{ progressTask.evalContent }}
            </div>
            <div v-if="progressTask.evalImages" class="evaluation-images">
              <el-image
                v-for="(img,i) in parseEvalImages(progressTask.evalImages)"
                :key="i"
                :src="img"
                fit="cover"
                class="evaluation-photo"
                :preview-src-list="parseEvalImages(progressTask.evalImages)"
              />
            </div>
          </div>
        </el-steps>
      </div>
    </el-dialog>
    <div v-if="total > 0" class="pagination-wrapper">
      <el-pagination
        v-model:current-page="pagination.page"
        v-model:page-size="pagination.pageSize"
        :total="total"
        layout="total, sizes, prev, pager, next"
        @current-change="fetchTasks"
        @size-change="resetTasks"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import StatusTag from '@/components/StatusTag.vue'
import request from '@/utils/request'
import VolunteerTaskCard from '@/components/VolunteerTaskCard.vue'
import { useTaskList } from '@/composables/useTaskList'
import { createVolunteerService, validateServicePhoto } from '@/utils/volunteerService'
import { formatDateTime } from '@/utils/date'

const service = createVolunteerService(request)
const activeTab = ref('IN_PROGRESS')
const anomalyVisible = ref(false)
const anomalyDesc = ref('')
const anomalyLoading = ref(false)
const anomalyTask = ref(null)
const progressVisible = ref(false)
const progressTask = ref(null)
const progressActive = ref(0)
const signVisible = ref(false)
const signType = ref('checkin')
const signTask = ref(null)
const signLoading = ref(false)
const signPhotoFile = ref(null)
const signPhotoList = ref([])
const signUploadKey = ref(0)
const signPhotoPreview = ref('')

const { loading, tasks, total, pagination, fetchTasks, resetTasks } = useTaskList(
  page => request.get('/api/volunteer/task-hall/my-tasks', { params: { ...page, ...(activeTab.value === 'SETTLEMENT' ? { phase: 'SETTLEMENT' } : { status: activeTab.value }) } }),
  error => ElMessage.error(error.message || '获取任务列表失败')
)

const emptyText = computed(() => {
  const map = {
    IN_PROGRESS: '暂无进行中的任务',
    SETTLEMENT: '暂无待结算的任务',
    COMPLETED: '暂无已完成的任务'
  }
  return map[activeTab.value] || '暂无任务'
})

function parseEvalImages(s) {
  try {
    const images = JSON.parse(s)
    return Array.isArray(images) ? images : []
  } catch {
    return []
  }
}

function openAnomalyReport(task) {
  anomalyTask.value = task
  anomalyDesc.value = ''
  anomalyVisible.value = true
}

async function submitAnomalyReport() {
  if (anomalyLoading.value) return
  anomalyLoading.value = true
  try {
    const aid = anomalyTask.value.assignmentId || anomalyTask.value.id
    await service.reportAnomaly(aid, anomalyDesc.value)
    ElMessage.success('异常已上报')
    anomalyVisible.value = false
    await fetchTasks()
  } catch (error) {
    ElMessage.error(error.message || '上报失败')
  } finally {
    anomalyLoading.value = false
  }
}

function showProgress(task) {
  progressTask.value = task
  if (task.status === 'CANCELLED') {
    progressActive.value = 2
  } else if (task.anomalyFlag) {
    progressActive.value = 6
  } else if (task.hasCheckout || task.status === 'COMPLETED') {
    progressActive.value = 5
  } else if (task.hasCheckin) {
    progressActive.value = 4
  } else if (task.status === 'IN_PROGRESS') {
    progressActive.value = 2
  } else {
    progressActive.value = 1
  }
  progressVisible.value = true
}

function openSignDialog(task, type) {
  signTask.value = task
  signType.value = type
  clearSignPhoto()
  signUploadKey.value++
  signVisible.value = true
}

function clearSignPhoto() {
  if (signPhotoPreview.value) URL.revokeObjectURL(signPhotoPreview.value)
  signPhotoPreview.value = ''
  signPhotoFile.value = null
  signPhotoList.value = []
}

function onSignPhotoChange(file) {
  clearSignPhoto()
  try {
    signPhotoFile.value = validateServicePhoto(file)
    signPhotoList.value = [file]
    signPhotoPreview.value = URL.createObjectURL(signPhotoFile.value)
  } catch (error) {
    ElMessage.warning(error.message)
  }
}

async function submitSign() {
  if (signLoading.value) return
  const aid = signTask.value.assignmentId || signTask.value.id
  const action = signType.value
  signLoading.value = true
  try {
    await service.submitAttendance(aid, action, signPhotoFile.value)
    ElMessage.success(action === 'checkin' ? '签到成功' : '签退成功')
    signVisible.value = false
    await fetchTasks()
  } catch (error) {
    ElMessage.error(error.message || '操作失败')
  } finally {
    signLoading.value = false
  }
}

async function handleCancel(task) {
  try {
    await ElMessageBox.confirm(
      `确认退出任务「${task.title}」？退出后任务将返回大厅。`,
      '退出接单',
      {
        confirmButtonText: '确认退出',
        cancelButtonText: '继续服务',
        type: 'warning'
      }
    )
    await request.post(`/api/volunteer/task-hall/${task.id}/cancel`)
    ElMessage.success('已退出，任务已返回大厅')
    await fetchTasks()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.message || '退出接单失败')
  }
}

async function handleConfirmSettled(task) {
  try {
    await ElMessageBox.confirm(
      '请核对已实际收到款项后再确认到账，确认后订单完成。',
      '确认到账',
      { confirmButtonText: '确认到账', cancelButtonText: '再等等', type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await request.post(`/api/volunteer/task-hall/${task.taskId || task.id}/confirm-settled`)
    ElMessage.success('已确认到账，任务完成')
    fetchTasks()
  } catch (e) {
    ElMessage.error(e?.message || '操作失败')
  }
}

onMounted(fetchTasks)
onBeforeUnmount(clearSignPhoto)
</script>

<style scoped src="../../styles/volunteer-page.css"></style>

<style scoped>
.progress-steps {
  margin-top: 20px;
}

.attendance-photo {
  width: 60px;
  height: 60px;
  border-radius: 6px;
  cursor: pointer;
  margin-top: 6px;
}

.task-evaluation {
  margin-top: 16px;
  padding: 12px;
  background: var(--color-neutral-faint);
  border-radius: 8px;
}

.evaluation-rating {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}

.evaluation-label {
  font-weight: 600;
}

.evaluation-content {
  color: var(--text-secondary);
  font-size: 13px;
  margin-bottom: 6px;
}

.evaluation-images {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.evaluation-photo {
  width: 64px;
  height: 64px;
  border-radius: 6px;
  cursor: pointer;
}

.task-tabs {
  margin-top: 8px;
}

.task-time-info {
  display: flex;
  flex-direction: column;
  font-size: 12px;
}

.time-label {
  color: var(--text-muted);
}

.time-value {
  color: var(--text-secondary);
  font-weight: 500;
}

.task-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-left: auto;
}

.upload-tip {
  color: var(--text-muted);
  font-size: 12px;
  margin-top: 4px;
}

.sign-photo-preview {
  margin-top: 12px;
}

.sign-photo-preview img {
  max-width: 100%;
  max-height: 200px;
  border-radius: 8px;
}

.progress-title {
  margin: 0 0 4px;
  font-size: 16px;
}

.progress-desc {
  margin: 0;
  color: var(--text-muted);
  font-size: 13px;
}

.task-header-tags {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-shrink: 0;
}
</style>
