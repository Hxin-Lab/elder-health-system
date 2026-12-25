<template>
  <div class="medication-container">
    <el-row justify="space-between" align="middle" class="header-row">
      <el-col :span="12">
        <h1 class="page-title">用药管理</h1>
      </el-col>
      <el-col :span="12" class="text-right">
        <el-button type="primary" @click="openAdd">
          <el-icon><Plus /></el-icon>
          添加药品
        </el-button>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="stats-row">
      <el-col :xs="12" :sm="6" v-for="stat in complianceStats" :key="stat.label">
        <el-card shadow="never" class="stat-card">
          <div class="stat-value" :style="{ color: stat.color }">{{ stat.value }}</div>
          <div class="stat-label">{{ stat.label }}</div>
        </el-card>
      </el-col>
    </el-row>

    <div v-if="medications.length === 0" class="empty-state">
      <el-empty description="暂无用药记录" />
    </div>
    <div v-else class="medication-grid">
      <el-row :gutter="20">
        <el-col
          v-for="med in medications"
          :key="med.id"
          :xs="24"
          :sm="12"
          :lg="8"
        >
          <el-card class="med-card" shadow="hover" :class="{ 'med-disabled': med.status === 0 }">
            <div class="med-header">
              <span class="med-name">{{ med.medicationName }}</span>
              <div style="display:flex;gap:6px;align-items:center">
                <el-tag v-if="med.status === 0" type="info" size="small">已停用</el-tag>
                <el-tag v-else type="success" size="small">启用</el-tag>
                <el-tag v-if="med.status === 1 && med.dailyLimit < 999"
                  :type="med.todayPunchCount >= med.dailyLimit ? 'success' : 'warning'"
                  size="small"
                >
                  {{ med.todayPunchCount }}/{{ med.dailyLimit }}次
                </el-tag>
              </div>
            </div>
            <div class="med-body">
              <div class="med-info">
                <span class="info-label">剂量</span>
                <span class="info-value">{{ med.dosage }}</span>
              </div>
              <div class="med-info">
                <span class="info-label">频率</span>
                <span class="info-value">{{ med.frequency }}</span>
              </div>
              <div class="med-info">
                <span class="info-label">服用时间</span>
                <span class="info-value">{{ med.timeSlot || '--' }}</span>
              </div>
              <div class="med-info" v-if="med.status === 1 && med.todayPunchTimes && med.todayPunchTimes.length > 0">
                <span class="info-label">本次用药</span>
                <span class="info-value">
                  <template v-for="(t, idx) in med.todayPunchTimes" :key="idx">
                    <span v-if="idx > 0">、</span>{{ formatTime(t) }}
                  </template>
                </span>
              </div>
            </div>
            <div class="med-footer">
              <el-button
                v-if="med.status === 1 && med.todayPunchCount < med.dailyLimit"
                type="primary"
                size="small"
                @click="handlePunch(med)"
              >
                打卡
              </el-button>
              <el-tag v-else-if="med.status === 1 && med.dailyLimit < 999 && med.todayPunchCount >= med.dailyLimit" type="success" size="small" effect="plain" style="cursor:default">
                今日已用完
              </el-tag>
              <el-button
                v-if="med.status === 1"
                type="primary"
                size="small"
                plain
                @click="openEdit(med)"
              >
                编辑
              </el-button>
              <el-button
                :type="med.status === 1 ? 'warning' : 'success'"
                size="small"
                plain
                @click="toggleStatus(med)"
              >
                {{ med.status === 1 ? '停用' : '启用' }}
              </el-button>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </div>

    <!-- 新增/编辑用药 Dialog -->
    <el-dialog
      v-model="showFormDialog"
      :title="isEditing ? '编辑药品' : '添加药品'"
      width="480px"
      :close-on-click-modal="false"
    >
      <el-form
        ref="addFormRef"
        :model="addForm"
        :rules="addRules"
        label-width="80px"
      >
        <el-form-item label="药品名称" prop="name">
          <el-input v-model="addForm.name" placeholder="请输入药品名称" />
        </el-form-item>
        <el-form-item label="剂量" prop="dosage">
          <el-input v-model="addForm.dosage" placeholder="如：2片" />
        </el-form-item>
        <el-form-item label="频率" prop="frequency">
          <el-select v-model="addForm.frequency" placeholder="选择频率" style="width:100%">
            <el-option label="每日一次" value="每日一次" />
            <el-option label="每日两次" value="每日两次" />
            <el-option label="每日三次" value="每日三次" />
            <el-option label="每周一次" value="每周一次" />
            <el-option label="按需" value="按需" />
          </el-select>
        </el-form-item>
        <el-form-item label="服用时间" prop="timeSlots">
          <el-select
            v-model="addForm.timeSlots"
            multiple
            placeholder="选择服用时间"
            style="width:100%"
          >
            <el-option label="餐前" value="餐前" />
            <el-option label="餐后" value="餐后" />
            <el-option label="睡前" value="睡前" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始日期">
          <el-date-picker v-model="addForm.startDate" type="date" placeholder="选择开始日期" value-format="YYYY-MM-DD" style="width:100%" />
        </el-form-item>
        <el-form-item label="结束日期">
          <el-date-picker v-model="addForm.endDate" type="date" placeholder="选择结束日期" value-format="YYYY-MM-DD" style="width:100%" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="addForm.remark" type="textarea" :rows="2" placeholder="备注信息（可选）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showFormDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSave">
          {{ isEditing ? '保存' : '确定' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { getUser } from '@/utils/auth'

const medications = ref([])
const complianceStats = reactive([
  { label: '总药品数', value: 0, color: '#303133' },
  { label: '今日应服', value: 0, color: '#E6A23C' },
  { label: '已服用', value: 0, color: '#67C23A' },
  { label: '漏服', value: 0, color: '#F56C6C' }
])
const showFormDialog = ref(false)
const isEditing = ref(false)
const editingId = ref(null)

function formatTime(t) {
  if (!t) return '-'
  const d = new Date(t)
  return d.getHours().toString().padStart(2, '0') + ':' + d.getMinutes().toString().padStart(2, '0')
}
const submitting = ref(false)
const addFormRef = ref(null)
const addForm = reactive({
  name: '',
  dosage: '',
  frequency: '',
  timeSlots: [],
  startDate: null,
  endDate: null,
  remark: '',
})
const addRules = {
  name: [{ required: true, message: '请输入药品名称', trigger: 'blur' }],
  dosage: [{ required: true, message: '请输入剂量', trigger: 'blur' }],
  frequency: [{ required: true, message: '请选择频率', trigger: 'change' }]
}

async function fetchCompliance() {
  try {
    const res = await request.get('/api/elder/medication/compliance')
    if (res.code === 200 && res.data) {
      complianceStats[0].value = res.data.total || 0
      complianceStats[1].value = res.data.todayDue || 0
      complianceStats[2].value = res.data.todayTaken || 0
      complianceStats[3].value = res.data.todayMissed || 0
    }
  } catch {}
}

async function fetchMedications() {
  try {
    const res = await request.get('/api/elder/medication/list')
    if (res.code === 200) {
      medications.value = res.data || []
    }
  } catch {
    ElMessage.error('获取用药列表失败')
  }
}

async function handlePunch(med) {
  try {
    const res = await request.post(`/api/elder/medication/${med.id}/punch`)
    if (res.code === 200) {
      ElMessage.success('打卡成功')
      med.todayPunchCount = (med.todayPunchCount || 0) + 1
      if (med.todayPunchTimes) {
        med.todayPunchTimes.push(new Date().toISOString())
      }
      await fetchCompliance()
    } else {
      ElMessage.error(res.msg || '打卡失败')
    }
  } catch (e) {
    ElMessage.error(e?.response?.data?.msg || '打卡失败')
  }
}

async function toggleStatus(med) {
  try {
    const newStatus = med.status === 1 ? 0 : 1
    const res = await request.put(`/api/elder/medication/${med.id}/status`, { status: newStatus })
    if (res.code === 200) {
      ElMessage.success(newStatus === 1 ? '已启用' : '已停用')
      med.status = newStatus
    } else {
      ElMessage.error(res.msg || '操作失败')
    }
  } catch {
    ElMessage.error('操作失败')
  }
}

function openAdd() {
  isEditing.value = false
  editingId.value = null
  addForm.name = ''
  addForm.dosage = ''
  addForm.frequency = ''
  addForm.timeSlots = []
  addForm.startDate = null
  addForm.endDate = null
  addForm.remark = ''
  showFormDialog.value = true
}

function openEdit(med) {
  isEditing.value = true
  editingId.value = med.id
  addForm.name = med.medicationName || ''
  addForm.dosage = med.dosage || ''
  addForm.frequency = med.frequency || ''
  addForm.timeSlots = med.timeSlot ? med.timeSlot.split('、') : []
  addForm.startDate = med.startDate || null
  addForm.endDate = med.endDate || null
  addForm.remark = med.remark || ''
  showFormDialog.value = true
}

async function handleSave() {
  const valid = await addFormRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const payload = {
      medicationName: addForm.name,
      dosage: addForm.dosage,
      frequency: addForm.frequency,
      timeSlot: addForm.timeSlots.join('、'),
      startDate: addForm.startDate,
      endDate: addForm.endDate,
      remark: addForm.remark,
    }
    if (isEditing.value) {
      await request.put(`/api/elder/medication/${editingId.value}`, payload)
      ElMessage.success('修改成功')
    } else {
      await request.post('/api/elder/medication', payload)
      ElMessage.success('添加成功')
    }
    showFormDialog.value = false
    addFormRef.value.resetFields()
    addForm.name = ''
    addForm.dosage = ''
    addForm.frequency = ''
    addForm.timeSlots = []
    addForm.startDate = null
    addForm.endDate = null
    addForm.remark = ''
    await fetchMedications()
    await fetchCompliance()
  } catch {
    ElMessage.error(isEditing.value ? '修改失败' : '添加失败')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  fetchMedications()
  fetchCompliance()
})
</script>

<style scoped>
.medication-container {
  padding: 24px;
}
.header-row {
  margin-bottom: 24px;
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
.stats-row {
  margin-bottom: 24px;
}
.stat-card {
  text-align: center;
  border-radius: 12px;
}
.stat-value {
  font-size: 32px;
  font-weight: 700;
  line-height: 1.4;
}
.stat-label {
  font-size: 14px;
  color: #909399;
  margin-top: 4px;
}
.empty-state {
  margin-top: 60px;
}
.medication-grid {
  margin-top: 8px;
}
.med-card {
  margin-bottom: 20px;
  border-radius: 12px;
}
.med-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}
.med-name {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}
.med-disabled {
  opacity: 0.65;
}
.med-disabled .med-name {
  color: #909399;
}
.med-body {
  margin-bottom: 16px;
}
.med-info {
  display: flex;
  justify-content: space-between;
  padding: 6px 0;
  border-bottom: 1px solid #f0f0f0;
}
.info-label {
  font-size: 14px;
  color: #909399;
}
.info-value {
  font-size: 14px;
  color: #303133;
  font-weight: 500;
}
.med-footer {
  display: flex;
  justify-content: flex-end;
}
</style>
