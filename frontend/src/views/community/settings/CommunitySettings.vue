<template>
  <div class="settings-container">
    <h2 class="page-title">社区设置</h2>

    <!--社区信息(普通管理员可见) -->
    <el-card v-if="!isSuperAdmin" shadow="never" class="settings-card">
      <template #header>
        <div class="card-header">
          <span>社区信息</span>
          <el-button type="primary" link :icon="editingInfo ? Select : Edit" @click="toggleInfoEdit">
            {{ editingInfo ? '保存' : '编辑' }}
          </el-button>
        </div>
      </template>
      <el-form :model="communityInfo" label-width="120px" :disabled="!editingInfo">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="社区名称">
              <el-input v-model="communityInfo.name" placeholder="社区名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="社区编码">
              <el-input v-model="communityInfo.code" placeholder="社区编码" disabled />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="详细地址">
          <el-input v-model="communityInfo.address" placeholder="详细地址" />
        </el-form-item>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="联系电话">
              <el-input v-model="communityInfo.phone" placeholder="联系电话" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </el-card>

    <!-- 管理员管理 (仅超级管理员可见) -->
    <el-card v-if="isSuperAdmin" shadow="never" class="settings-card">
      <template #header>
        <span>管理员管理</span>
      </template>
      <el-empty description="管理员管理功能开发中" />
    </el-card>


    <!-- 新增管理员窗口 (仅超级管理员) -->
    <el-dialog v-if="isSuperAdmin" v-model="addAdminVisible" title="添加管理员" width="480px" :close-on-click-modal="false">
      <el-form ref="adminFormRef" :model="adminForm" :rules="adminRules" label-width="90px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="adminForm.username" placeholder="登录用户名" />
        </el-form-item>
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="adminForm.realName" placeholder="真实姓名" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="adminForm.password" type="password" placeholder="密码" show-password />
        </el-form-item>
        <el-form-item label="电话" prop="phone">
          <el-input v-model="adminForm.phone" placeholder="电话" />
        </el-form-item>
        <el-form-item label="角色" prop="role">
          <el-select v-model="adminForm.role" style="width: 100%">
            <el-option label="超级管理员" value="super_admin" />
            <el-option label="管理员" value="admin" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addAdminVisible = false">取消</el-button>
        <el-button type="primary" :loading="submittingAdmin" @click="submitAdmin">添加</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getUser } from '@/utils/auth'
import request from '@/utils/request'

const user = getUser()
const isSuperAdmin = computed(() => (user?.roles || []).includes('SUPER_ADMIN'))

const editingInfo = ref(false)
const communityInfo = reactive({
  name: '',
  code: '',
  address: '',
  phone: '',
})

function toggleInfoEdit() {
  if (editingInfo.value) {
    saveCommunityInfo()
  } else {
    editingInfo.value = true
  }
}

async function saveCommunityInfo() {
  try {
    await request.put('/api/community/settings', {
      name: communityInfo.name,
      address: communityInfo.address,
      phone: communityInfo.phone
    })
    ElMessage.success('社区信息已更新')
    editingInfo.value = false
  } catch {
    ElMessage.error('保存失败')
  }
}

const admins = ref([])
const adminsLoading = ref(false)
const addAdminVisible = ref(false)
const submittingAdmin = ref(false)
const adminFormRef = ref(null)

const adminForm = reactive({
  username: '',
  realName: '',
  password: '',
  phone: '',
  role: 'admin',
})

const adminRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }, { min: 6, message: '至少6位', trigger: 'blur' }],
  phone: [{ required: true, message: '请输入电话', trigger: 'blur' }],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }],
}

async function fetchAdmins() {
  adminsLoading.value = true
  try {
    const res = await request.get('/api/community/admins')
    admins.value = res.data ?? res ?? []
  } catch {
    admins.value = []
  } finally {
    adminsLoading.value = false
  }
}

function showAddAdminDialog() {
  Object.assign(adminForm, { username: '', realName: '', password: '', phone: '', role: 'admin' })
  addAdminVisible.value = true
}

async function submitAdmin() {
  const valid = await adminFormRef.value.validate().catch(() => false)
  if (!valid) return
  submittingAdmin.value = true
  try {
    await request.post('/api/community/admins', adminForm)
    ElMessage.success('管理员已添加')
    addAdminVisible.value = false
    fetchAdmins()
  } catch {
    ElMessage.error('添加失败')
  } finally {
    submittingAdmin.value = false
  }
}

async function toggleAdminStatus(row) {
  const action = row.status === 'active' ? '禁用' : '启用'
  try {
    await ElMessageBox.confirm(`确认${action}管理员 ${row.realName}？`, '确认')
    const newStatus = row.status === 'active' ? 'disabled' : 'active'
    await request.put(`/api/community/admins/${row.id}/status`, { status: newStatus })
    ElMessage.success(`${action}成功`)
    fetchAdmins()
  } catch {
    // cancelled
  }
}

function deleteAdmin(row) {
  ElMessageBox.confirm(`确认删除管理员 ${row.realName}？`, '确认', { type: 'warning' }).then(async () => {
    try {
      await request.delete(`/api/community/admins/${row.id}`)
      ElMessage.success('已删除')
      fetchAdmins()
    } catch {
      ElMessage.error('删除失败')
    }
  }).catch(() => {})
}

async function fetchSettings() {
  try {
    const res = await request.get('/api/community/settings')
    const d = res.data
    if (d) {
      Object.assign(communityInfo, {
        name: d.name || '',
        code: d.regionId ? String(d.regionId) : '',
        address: d.address || '',
        phone: d.phone || '',
      })
    }
  } catch {}
}

onMounted(() => {
  fetchSettings()
  if (isSuperAdmin.value) fetchAdmins()
})
</script>

<style scoped>
.settings-container {
  padding: 20px;
}
.page-title {
  margin-bottom: 16px;
  font-size: 22px;
  font-weight: 600;
}
.settings-card {
  margin-bottom: 20px;
  border-radius: 8px;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.tip-text {
  font-size: 12px;
  color: #909399;
  margin-left: 8px;
}
</style>
