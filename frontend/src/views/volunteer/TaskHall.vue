<template>
  <div class="task-hall-container volunteer-page">
    <el-row justify="space-between" align="middle" class="page-header">
      <el-col :span="12">
        <h1 class="page-title">任务大厅</h1>
      </el-col>
      <el-col :span="12" class="text-right">
        <el-button type="primary" @click="$router.push('/volunteer/my-tasks')">我的任务</el-button>
      </el-col>
    </el-row>
    <el-tabs v-model="activeTab" class="hall-tabs" @tab-change="resetTasks">
      <el-tab-pane label="全部任务" name="public" />
      <el-tab-pane label="定向指派" name="assigned" />
    </el-tabs>
    <div v-if="loading" v-loading="loading" class="loading-wrapper" />
    <div v-else-if="tasks.length === 0" class="empty-state">
      <el-empty description="暂无可用任务" />
    </div>
    <div v-else class="task-grid">
      <el-row :gutter="20">
        <el-col v-for="task in tasks" :key="task.id" :xs="24" :sm="12" :lg="8">
          <VolunteerTaskCard :task="task">
            <template #tags>
              <el-tag
                :type="activeTab === 'assigned' ? 'warning' : (task.taskType === 'PAID' ? 'warning' : 'primary')"
                size="small"
              >
                {{ activeTab === 'assigned' ? '定向指派' : (task.taskType === 'PAID' ? '有偿' : '公益') }}
              </el-tag>
            </template>
            <template #footer>
              <div class="task-reward" v-if="task.estimatedHours">
                <span class="reward-label">预估时长</span>
                <span class="reward-value">{{ task.estimatedHours }}小时</span>
              </div>
              <el-button
                v-if="activeTab === 'public'"
                type="primary"
                :loading="grabbingId === task.id"
                :disabled="task.grabbed"
                @click="handleGrab(task)"
              >
                {{ task.grabbed ? '已被抢' : '抢单' }}
              </el-button>
              <div v-if="activeTab === 'assigned'" class="assign-actions">
                <el-button
                  type="danger"
                  plain
                  size="small"
                  :loading="rejectingId === task.id"
                  @click="handleReject(task)"
                >
                  拒绝
                </el-button>
                <el-button
                  type="primary"
                  size="small"
                  :loading="acceptingId === task.id"
                  @click="handleAccept(task)"
                >
                  接受
                </el-button>
              </div>
            </template>
          </VolunteerTaskCard>
        </el-col>
      </el-row>
    </div>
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
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import VolunteerTaskCard from '@/components/VolunteerTaskCard.vue'
import { useTaskList } from '@/composables/useTaskList'

const activeTab = ref('public')
const { loading, tasks, total, pagination, fetchTasks, resetTasks } = useTaskList(
  page => request.get('/api/volunteer/task-hall/list', { params: { ...page, type: activeTab.value === 'public' ? 'PUBLIC' : 'DIRECT' } }),
  error => ElMessage.error(error.message || '获取任务列表失败')
)

const grabbingId = ref(null)
const acceptingId = ref(null)
const rejectingId = ref(null)

async function handleGrab(task) {
  try {
    await ElMessageBox.confirm(
      `确认要抢单「${task.title}」？`,
      '抢单确认',
      {
        confirmButtonText: '确认抢单',
        cancelButtonText: '取消',
        type: 'info'
      }
    )
    grabbingId.value = task.id
    await request.post(`/api/volunteer/task-hall/${task.id}/grab`)
    ElMessage.success('抢单成功，请尽快开始服务')
    await fetchTasks()
  } catch (e) {
    if (e === 'cancel' || e === 'close') return
    ElMessage.error(e.message || '抢单失败，请稍后重试')
  } finally {
    grabbingId.value = null
  }
}

async function handleAccept(task) {
  acceptingId.value = task.id
  try {
    await request.post(`/api/volunteer/task-hall/${task.id}/accept`)
    ElMessage.success('已接受任务')
    await fetchTasks()
  } catch (error) {
    ElMessage.error(error.message || '操作失败')
  } finally {
    acceptingId.value = null
  }
}

async function handleReject(task) {
  try {
    const { value } = await ElMessageBox.prompt(
      '请输入拒绝原因',
      '拒绝任务',
      {
        confirmButtonText: '确定拒绝',
        cancelButtonText: '再想想',
        type: 'warning',
        inputPlaceholder: '选填，如不填直接确认即可'
      }
    )
    rejectingId.value = task.id
    await request.post(`/api/volunteer/task-hall/${task.id}/reject`, null, {
      params: { reason: value || '' }
    })
    ElMessage.success('已拒绝')
    await fetchTasks()
  } catch (e) {
    if (e === 'cancel' || e === 'close') return
    ElMessage.error(e.message || '拒绝任务失败，请稍后重试')
  } finally {
    rejectingId.value = null
  }
}

onMounted(fetchTasks)
</script>

<style scoped src="../../styles/volunteer-page.css"></style>

<style scoped>
.hall-tabs {
  margin-top: 8px;
}

.task-reward {
  display: flex;
  flex-direction: column;
}

.reward-label {
  font-size: 12px;
  color: var(--text-muted);
}

.reward-value {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-warning);
}

.assign-actions {
  display: flex;
  gap: 10px;
  margin-left: auto;
}
</style>
