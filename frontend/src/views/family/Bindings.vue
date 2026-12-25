<template>
  <div class="bindings-container">
    <el-row justify="space-between" align="middle" class="header-row">
      <el-col :span="12">
        <h1 class="page-title">绑定管理</h1>
      </el-col>
      <el-col :span="12" class="text-right">
        <el-button type="primary" @click="showApplyDialog = true">
          <el-icon><Link /></el-icon>
          申请绑定
        </el-button>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="summary-row">
      <el-col :xs="8" :sm="6" v-for="stat in bindingStats" :key="stat.label">
        <el-card shadow="never" class="stat-card">
          <div class="stat-value" :style="{ color: stat.color }">{{ stat.value }}</div>
          <div class="stat-label">{{ stat.label }}</div>
        </el-card>
      </el-col>
    </el-row>

    <div v-if="loading" v-loading="loading" class="loading-wrapper" />

    <div v-else-if="bindings.length === 0" class="empty-state">
      <el-empty description="暂无绑定记录" :image-size="100">
        <el-button type="primary" @click="showApplyDialog = true">
          申请绑定老人
        </el-button>
      </el-empty>
    </div>

    <!-- 绑定列表 -->
    <div v-else class="bindings-list">
      <el-card
        v-for="binding in bindings"
        :key="binding.id"
        class="binding-card"
        shadow="hover"
      >
        <el-row :gutter="20" align="middle">
          <el-col :xs="6" :sm="3" class="binding-avatar-col">
            <el-avatar :size="56" :src="binding.elderAvatar">
              {{ binding.elderName?.charAt(0) }}
            </el-avatar>
          </el-col>
          <el-col :xs="18" :sm="10">
            <div class="binding-info">
              <div class="binding-name-row">
                <h3 class="binding-elder-name">{{ binding.elderName }}</h3>
                <el-tag
                  v-if="binding.relation"
                  type="warning"
                  size="small"
                >
                  {{ binding.relation }}
                </el-tag>
              </div>
              <p class="binding-detail">
                <span>{{ binding.elderAge || '--' }}岁</span>
                <el-divider direction="vertical" />
                <span>{{ binding.elderGender === 'MALE' ? '男' : binding.elderGender === 'FEMALE' ? '女' : '--' }}</span>
              </p>
              <p class="binding-detail" v-if="binding.elderCommunity">
                <el-icon><Location /></el-icon>
                {{ binding.elderCommunity }}
              </p>
            </div>
          </el-col>
          <el-col :xs="24" :sm="5" class="binding-status-col">
            <el-tag :type="bindingStatusType(binding.status)" size="default">{{ bindingStatusLabel(binding.status) }}</el-tag>
            <p v-if="binding.appliedAt" class="binding-date">
              申请于 {{ formatDate(binding.appliedAt) }}
            </p>
          </el-col>
          <el-col :xs="24" :sm="6" class="binding-actions-col">
            <el-button v-if="binding.status === 'PENDING'" type="warning" size="small" plain @click="handleCancelApply(binding)">
              取消申请
            </el-button>
            <el-button
              v-if="['REJECTED', 'UNBIND_REQUESTED', 'UNBOUND', 'CANCELLED'].includes(binding.status)"
              type="primary"
              size="small"
              @click="handleReapply(binding)"
            >
              重新申请
            </el-button>
            <el-button
              v-if="binding.status === 'APPROVED' || binding.status === 'ACTIVE'"
              type="danger"
              size="small"
              plain
              @click="handleUnbind(binding)"
            >
              解绑
            </el-button>
          </el-col>
        </el-row>
      </el-card>
    </div>

    <!-- 申请绑定 Dialog -->
    <el-dialog
      v-model="showApplyDialog"
      title="申请绑定老人"
      width="520px"
      :close-on-click-modal="false"
      @closed="resetApplyForm"
    >
      <el-steps :active="applyStep" simple class="apply-steps">
        <el-step title="搜索老人" />
        <el-step title="确认信息" />
      </el-steps>

      <!-- 第一步搜索 -->
      <div v-if="applyStep === 0" class="apply-step-content">
        <el-input
          v-model="searchKeyword"
          placeholder="输入老人姓名或身份证号搜索"
          size="large"
          clearable
          @input="debounceSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>

        <div v-if="searchResults.length > 0" class="search-results">
          <div
            v-for="elder in searchResults"
            :key="elder.id"
            class="search-result-item"
            :class="{ 'selected': selectedElder?.id === elder.id }"
            @click="selectElder(elder)"
          >
            <el-avatar :size="40" :src="elder.avatar">
              {{ elder.name?.charAt(0) }}
            </el-avatar>
            <div class="search-result-info">
              <span class="search-result-name">{{ elder.name }}</span>
              <span class="search-result-meta">
                {{ elder.age }}岁 · {{ elder.gender === 'MALE' ? '男' : '女' }}
              </span>
              <span class="search-result-community" v-if="elder.community">
                {{ elder.community }}
              </span>
            </div>
          </div>
        </div>
        <div v-else-if="searched && searchKeyword.length > 0" class="no-results">
          <el-empty description="未找到匹配的老人" :image-size="60" />
        </div>
        <div v-else class="search-hint">
          <el-icon><InfoFilled /></el-icon>
          <span>请输入老人姓名/身份证号进行搜索，系统将显示可绑定的老人信息</span>
        </div>
      </div>

      <!-- 第二步确认信息 -->
      <div v-if="applyStep === 1 && selectedElder" class="apply-step-content">
        <el-form
          ref="applyFormRef"
          :model="applyForm"
          :rules="applyRules"
          label-width="100px"
        >
          <el-card class="selected-elder-card" shadow="never">
            <el-row :gutter="16" align="middle">
              <el-col :span="6">
                <el-avatar :size="56" :src="selectedElder.avatar">
                  {{ selectedElder.name?.charAt(0) }}
                </el-avatar>
              </el-col>
              <el-col :span="18">
                <h3 class="selected-elder-name">{{ selectedElder.name }}</h3>
                <p class="selected-elder-meta">
                  {{ selectedElder.age }}岁 · {{ selectedElder.gender === 'MALE' ? '男' : '女' }}
                  <span v-if="selectedElder.community"> | {{ selectedElder.community }}</span>
                </p>
              </el-col>
            </el-row>
          </el-card>

          <el-form-item label="与老人关系" prop="relation">
            <el-select v-model="applyForm.relation" placeholder="请选择关系" style="width:100%">
              <el-option label="子女" value="子女" />
              <el-option label="配偶" value="配偶" />
              <el-option label="父母" value="父母" />
              <el-option label="兄弟姐妹" value="兄弟姐妹" />
              <el-option label="其他亲属" value="其他亲属" />
              <el-option label="邻居" value="邻居" />
              <el-option label="其他" value="其他" />
            </el-select>
          </el-form-item>
          <el-form-item label="联系电话" prop="contactPhone">
            <el-input v-model="applyForm.contactPhone" placeholder="请输入您的联系电话" />
          </el-form-item>
          <el-form-item label="申请说明" prop="remark">
            <el-input
              v-model="applyForm.remark"
              type="textarea"
              :rows="3"
              placeholder="可选，简要说明申请原因"
            />
          </el-form-item>
        </el-form>
      </div>

      <template #footer>
        <div class="dialog-footer-steps">
          <el-button v-if="applyStep === 1" @click="applyStep = 0">
            上一步
          </el-button>
          <el-button @click="showApplyDialog = false">取消</el-button>
          <el-button
            v-if="applyStep === 0"
            type="primary"
            :disabled="!selectedElder"
            @click="applyStep = 1"
          >
            下一步
          </el-button>
          <el-button
            v-if="applyStep === 1"
            type="primary"
            :loading="applySubmitting"
            @click="submitApply"
          >
            提交申请
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const bindings = ref([])
const loading = ref(false)

const bindingStats = reactive([
  { label: '已绑定', value: 0, color: '#67C23A' },
  { label: '待审核', value: 0, color: '#E6A23C' },
  { label: '已拒绝', value: 0, color: '#F56C6C' }
])

const showApplyDialog = ref(false)
const applyStep = ref(0)
const applySubmitting = ref(false)
const applyFormRef = ref(null)

const searchKeyword = ref('')
const searched = ref(false)
const searchResults = ref([])
const selectedElder = ref(null)
let searchTimer = null

const applyForm = reactive({
  relation: '',
  contactPhone: '',
  remark: ''
})
const applyRules = {
  relation: [{ required: true, message: '请选择与老人关系', trigger: 'change' }],
  contactPhone: [
    { required: true, message: '请输入联系电话', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '请输入正确的手机号', trigger: 'blur' }
  ]
}


function bindingStatusLabel(s) {
  return { PENDING:'待审核', APPROVED:'已绑定', ACTIVE:'已绑定', REJECTED:'已拒绝', UNBIND_REQUESTED:'已解绑', UNBOUND:'已解绑', CANCELLED:'已取消' }[s] || s
}
function bindingStatusType(s) {
  return { PENDING:'warning', APPROVED:'success', ACTIVE:'success', REJECTED:'danger', UNBIND_REQUESTED:'info', UNBOUND:'info' }[s] || 'info'
}

function formatDate(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

async function fetchBindings() {
  loading.value = true
  try {
    const res = await request.get('/api/family/bindings/list')
    if (res.code === 200) {
      const data = res.data || []
      bindings.value = data

      // Compute stats
      let active = 0, pending = 0, rejected = 0
      data.forEach(b => {
        if (b.status === 'APPROVED' || b.status === 'ACTIVE') active++
        else if (b.status === 'PENDING') pending++
        else if (b.status === 'REJECTED' || b.status === 'UNBIND_REQUESTED') rejected++
      })
      bindingStats[0].value = active
      bindingStats[1].value = pending
      bindingStats[2].value = rejected
    }
  } catch {
    ElMessage.error('获取绑定列表失败')
  } finally {
    loading.value = false
  }
}

function debounceSearch() {
  if (searchTimer) clearTimeout(searchTimer)
  if (!searchKeyword.value.trim()) {
    searchResults.value = []
    searched.value = false
    return
  }
  searchTimer = setTimeout(doSearch, 400)
}

async function doSearch() {
  const keyword = searchKeyword.value.trim()
  if (!keyword) return
  searched.value = true
  try {
    const res = await request.post('/api/family/bindings/search', { keyword })
    if (res.code === 200) {
      searchResults.value = res.data || []
    }
  } catch {
    ElMessage.error('搜索失败')
  }
}

function selectElder(elder) {
  selectedElder.value = elder
}

function resetApplyForm() {
  applyStep.value = 0
  selectedElder.value = null
  searchKeyword.value = ''
  searched.value = false
  searchResults.value = []
  applyForm.relation = ''
  applyForm.contactPhone = ''
  applyForm.remark = ''
  applyFormRef.value?.resetFields()
}

async function submitApply() {
  const valid = await applyFormRef.value.validate().catch(() => false)
  if (!valid) return
  applySubmitting.value = true
  try {
    const payload = {
      elderId: selectedElder.value.id,
      relation: applyForm.relation,
      contactPhone: applyForm.contactPhone,
      remark: applyForm.remark
    }
    const res = await request.post('/api/family/bindings/apply', payload)
    if (res.code === 200) {
      ElMessage.success('绑定申请已提交，请等待审核')
      showApplyDialog.value = false
      await fetchBindings()
    } else {
      ElMessage.error(res.msg || '申请提交失败')
    }
  } catch (e) {
    ElMessage.error(e?.message || '申请提交失败')
  } finally {
    applySubmitting.value = false
  }
}

async function handleUnbind(binding) {
  try {
    const { value } = await ElMessageBox.prompt(
      '请输入解绑原因',
      `解除与「${binding.elderName}」的绑定`,
      {
        confirmButtonText: '确定解绑',
        cancelButtonText: '取消',
        type: 'warning',
        inputPlaceholder: '选填，如不填直接确认即可'
      }
    )
    const res = await request.post(`/api/family/bindings/${binding.id}/unbind`, { reason: value || '' })
    if (res.code === 200) {
      ElMessage.success('已解除绑定')
      await fetchBindings()
    } else {
      ElMessage.error(res.msg || '解绑失败')
    }
  } catch (e) {
    if (e !== 'cancel' && e?.message !== 'cancel') ElMessage.error(e?.message || '操作失败')
  }
}

async function handleReapply(binding) {
  try {
    const res = await request.post('/api/family/bindings/apply', { elderId: binding.elderId, relation: binding.relation })
    if (res.code === 200) { ElMessage.success('已重新提交申请'); await fetchBindings() }
    else ElMessage.error(res.msg || '操作失败')
  } catch (e) { ElMessage.error(e?.message || '操作失败') }
}

async function handleCancelApply(binding) {
  try {
    await ElMessageBox.confirm(
      `确定要取消对「${binding.elderName}」的绑定申请吗？`,
      '取消申请',
      {
        confirmButtonText: '确定取消',
        cancelButtonText: '再想想',
        type: 'info'
      }
    )
    const res = await request.put(`/api/family/bindings/${binding.id}/cancel`)
    if (res.code === 200) {
      ElMessage.success('已取消申请')
      await fetchBindings()
    } else {
      ElMessage.error(res.msg || '取消失败')
    }
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.message || '取消申请失败')
  }
}

onMounted(() => {
  fetchBindings()
})
</script>

<style scoped>
.bindings-container {
  padding: 24px;
}
.header-row {
  margin-bottom: 20px;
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
.summary-row {
  margin-bottom: 24px;
}
.stat-card {
  text-align: center;
  border-radius: 12px;
}
.stat-value {
  font-size: 28px;
  font-weight: 700;
  line-height: 1.4;
}
.stat-label {
  font-size: 14px;
  color: #909399;
  margin-top: 4px;
}
.loading-wrapper {
  min-height: 300px;
}
.empty-state {
  margin-top: 60px;
}
.bindings-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.binding-card {
  border-radius: 12px;
}
.binding-avatar-col {
  display: flex;
  justify-content: center;
  align-items: center;
}
.binding-info {
  padding: 4px 0;
}
.binding-name-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}
.binding-elder-name {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
  margin: 0;
}
.binding-detail {
  font-size: 14px;
  color: #606266;
  margin: 2px 0;
  display: flex;
  align-items: center;
  gap: 4px;
}
.binding-status-col {
  text-align: center;
}
.binding-status-tag {
  margin-bottom: 4px;
}
.binding-date {
  font-size: 12px;
  color: #C0C4CC;
  margin: 4px 0 0;
}
.binding-actions-col {
  text-align: right;
}
.apply-steps {
  margin-bottom: 24px;
}
.apply-step-content {
  min-height: 200px;
}
.search-results {
  margin-top: 16px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.search-result-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}
.search-result-item:hover {
  border-color: #21ADB3;
  background-color: #E9F7F7;
}
.search-result-item.selected {
  border-color: #21ADB3;
  background-color: #E9F7F7;
}
.search-result-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.search-result-name {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}
.search-result-meta {
  font-size: 13px;
  color: #606266;
}
.search-result-community {
  font-size: 12px;
  color: #909399;
}
.no-results {
  margin-top: 24px;
}
.search-hint {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #909399;
  font-size: 14px;
  margin-top: 24px;
  padding: 24px;
  background: #f5f7fa;
  border-radius: 8px;
}
.selected-elder-card {
  margin-bottom: 20px;
  border-radius: 8px;
  background: #f5f7fa;
}
.selected-elder-name {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 4px;
}
.selected-elder-meta {
  font-size: 14px;
  color: #606266;
  margin: 0;
}
.dialog-footer-steps {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
