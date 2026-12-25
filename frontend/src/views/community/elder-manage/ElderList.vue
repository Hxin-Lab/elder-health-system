<template>
  <div class="elder-list-container">
    <h2 class="page-title">长者管理</h2>

    <!-- 搜索栏 -->
    <el-card shadow="never" class="search-card">
      <el-form :model="searchForm" inline>
        <el-form-item label="姓名">
          <el-input v-model="searchForm.name" placeholder="姓名" clearable style="width: 150px" />
        </el-form-item>
        <el-form-item label="电话">
          <el-input v-model="searchForm.phone" placeholder="电话" clearable style="width: 160px" />
        </el-form-item>
        <el-form-item label="住址">
          <el-input v-model="searchForm.address" placeholder="住址" clearable style="width: 200px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="resetSearch">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 操作区 -->
    <div class="action-bar">
      <el-button type="primary" @click="showAddDialog">
        <el-icon><Plus /></el-icon> 新增长者
      </el-button>
      <el-button :loading="exportLoading" @click="handleExport">
        <el-icon><Download /></el-icon> 导出
      </el-button>
    </div>

    <el-card shadow="never">
      <el-table :data="list" v-loading="loading" stripe style="width: 100%">
        <el-table-column type="index" label="#" width="60" />
        <el-table-column prop="name" label="姓名" min-width="120" />
        <el-table-column prop="phone" label="电话" width="140" />
        <el-table-column prop="address" label="住址" min-width="180" show-overflow-tooltip />
        <el-table-column prop="communityStatus" label="社区状态" width="120">
          <template #default="{ row }">
            <StatusTag :status="row.communityStatus" />
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">{{ row.status === 1 ? '启用' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="viewDetail(row)">详情</el-button>
            <el-button type="warning" link size="small" @click="editElder(row)">编辑</el-button>
            <el-button :type="row.status === 1 ? 'warning' : 'success'" link size="small" @click="toggleStatus(row)">
              {{ row.status === 1 ? '禁用' : '启用' }}
            </el-button>
            <el-button type="danger" link size="small" @click="deleteElder(row)">删除</el-button>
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
    </el-card>

    <!-- 新增/修改长者窗口 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEditing ? '编辑长者' : '新增长者'"
      width="560px"
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="姓名" prop="name">
          <el-input v-model="form.name" placeholder="请输入姓名" />
        </el-form-item>
        <el-form-item label="性别">
          <el-radio-group v-model="form.gender">
            <el-radio :value="1">男</el-radio>
            <el-radio :value="2">女</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="电话" prop="phone">
          <el-input v-model="form.phone" placeholder="请输入电话" maxlength="11" />
        </el-form-item>
        <el-form-item label="住址" prop="address">
          <el-input v-model="form.address" placeholder="请输入住址" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="出生日期">
          <el-date-picker v-model="form.birthDate" type="date" placeholder="选择日期" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="所属社区" prop="communityId">
          <el-select v-model="form.communityId" placeholder="请选择社区" clearable filterable style="width:100%">
            <el-option v-for="c in communities" :key="c.id" :label="c.communityName" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="紧急联系人">
          <el-input v-model="form.emergencyContact" placeholder="联系人姓名" style="width: 48%" />
          <el-input v-model="form.emergencyPhone" placeholder="联系人电话" style="width: 48%; margin-left: 4%" />
        </el-form-item>
        <el-form-item label="病史">
          <el-input
            v-model="form.diseaseTags"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            placeholder="非必填，如：高血压史10年，糖尿病史5年"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import StatusTag from '@/components/StatusTag.vue'
import request from '@/utils/request'
import { getToken } from '@/utils/auth'

const router = useRouter()

const list = ref([])
const loading = ref(false)
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)

const searchForm = reactive({
  name: '',
  phone: '',
  address: '',
})

const dialogVisible = ref(false)
const isEditing = ref(false)
const submitting = ref(false)
const formRef = ref(null)
const editingId = ref(null)

const communities = ref([])

async function loadCommunities() {
  try {
    const res = await request.get('/api/common/region/community/all')
    if (res.code === 200) communities.value = res.data || []
  } catch {}
}

const form = reactive({
  name: '',
  gender: 1,
  phone: '',
  address: '',
  birthDate: null,
  communityId: null,
  emergencyContact: '',
  emergencyPhone: '',
  diseaseTags: '',
})

const rules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [{ required: true, message: '请输入电话', trigger: 'blur' }],
  address: [{ required: true, message: '请输入住址', trigger: 'blur' }],
  communityId: [{ required: true, message: '请选择所属社区', trigger: 'change' }],
}

async function fetchList() {
  loading.value = true
  try {
    const params = { page: page.value, pageSize: pageSize.value }
    if (searchForm.name) params.name = searchForm.name
    if (searchForm.phone) params.phone = searchForm.phone
    if (searchForm.address) params.address = searchForm.address
    const res = await request.get('/api/community/elder/list', { params })
    list.value = res.data?.records ?? []
    total.value = res.data?.total ?? 0
  } catch {
    list.value = []
  } finally {
    loading.value = false
  }
}

function handleSearch() { page.value = 1; fetchList() }
function resetSearch() {
  Object.assign(searchForm, { name: '', phone: '', address: '' })
  page.value = 1
  fetchList()
}

function viewDetail(row) {
  router.push(`/community/elders/${row.id}`)
}

function editElder(row) {
  isEditing.value = true
  editingId.value = row.id
  Object.assign(form, {
    name: row.name || '',
    gender: row.gender || 0,
    phone: row.phone || '',
    address: row.address || '',
    birthDate: row.birthDate || null,
    communityId: row.communityId || null,
    emergencyContact: row.emergencyContact || '',
    emergencyPhone: row.emergencyPhone || '',
    diseaseTags: row.diseaseTags || '',
  })
  dialogVisible.value = true
}

function showAddDialog() {
  isEditing.value = false
  editingId.value = null
  Object.assign(form, { name: '', gender: 1, phone: '', address: '', birthDate: null, communityId: null, emergencyContact: '', emergencyPhone: '', diseaseTags: '' })
  dialogVisible.value = true
}

async function submitForm() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    if (isEditing.value) {
      await request.put(`/api/community/elder/${editingId.value}`, form)
      ElMessage.success('更新成功')
    } else {
      await request.post('/api/community/elder', form)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    fetchList()
  } catch (e) {
    ElMessage.error(e?.message || '操作失败')
  } finally {
    submitting.value = false
  }
}

function deleteElder(row) {
  ElMessageBox.confirm('确定删除该长者信息吗？', '确认', { type: 'warning' }).then(async () => {
    try {
      await request.delete(`/api/community/elder/${row.id}`)
      ElMessage.success('已删除')
      fetchList()
    } catch {
      ElMessage.error('删除失败')
    }
  }).catch(() => {})
}

async function toggleStatus(row) {
  const action = row.status === 1 ? '禁用' : '启用'
  try {
    await ElMessageBox.confirm(`确认${action}账号 ${row.name}？`, '确认')
    const newStatus = row.status === 1 ? 0 : 1
    await request.put(`/api/community/elder/${row.id}/status`, { status: newStatus })
    ElMessage.success(`${action}成功`)
    fetchList()
  } catch (e) {
    if (e === 'cancel' || e?.message === 'cancel') {
      ElMessage.info(`已取消${action}`)
    } else {
      ElMessage.error(e?.message || '操作失败')
    }
  }
}

const exportLoading = ref(false)

async function handleExport() {
  exportLoading.value = true
  try {
    const token = getToken()
    const res = await fetch('/api/community/elder/export', { headers: { Authorization: 'Bearer ' + token } })
    const blob = await res.blob()
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url; a.download = '长者数据导出.xlsx'; a.click()
    URL.revokeObjectURL(url)
    ElMessage.success('导出成功')
  } catch { ElMessage.error('导出失败') }
  finally { exportLoading.value = false }
}

onMounted(() => {
  loadCommunities()
  fetchList()
})
</script>

<style scoped>
.elder-list-container {
  padding: 20px;
}
.page-title {
  margin-bottom: 16px;
  font-size: 22px;
  font-weight: 600;
}
.search-card {
  margin-bottom: 16px;
  border-radius: 8px;
}
.action-bar {
  margin-bottom: 16px;
  display: flex;
  gap: 12px;
}
.pagination-wrap {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>
