<template>
  <div class="admin-manage">
    <div class="page-header">
      <h2>管理员管理</h2>
      <el-button type="primary" @click="showAdd = true"><el-icon><Plus /></el-icon> 添加管理员</el-button>
    </div>
    <el-card shadow="never">
      <el-table :data="list" v-loading="loading" stripe style="width:100%">
        <el-table-column prop="realName" label="姓名" width="120" />
        <el-table-column prop="phone" label="电话" width="140" />
        <el-table-column prop="communityName" label="管理社区" min-width="200" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'active' ? 'success' : 'info'" size="small">{{ row.status === 'active' ? '已启用' : '已停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button type="warning" link size="small" @click="resetPwd(row)">重置密码</el-button>
            <el-button :type="row.status === 'active' ? 'warning' : 'success'" link size="small" @click="toggleStatus(row)">
              {{ row.status === 'active' ? '停用' : '启用' }}
            </el-button>
            <el-button type="danger" link size="small" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="showAdd" title="添加管理员" width="450px" align-center :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="form.realName" placeholder="真实姓名" />
        </el-form-item>
        <el-form-item label="电话" prop="phone">
          <el-input v-model="form.phone" placeholder="手机号" maxlength="11" />
        </el-form-item>
        <el-form-item label="所属社区" prop="communityId">
          <el-select v-model="form.communityId" placeholder="选择社区" filterable style="width:100%">
            <el-option v-for="c in communities" :key="c.id" :label="c.communityName" :value="c.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAdd=false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">添加</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import StatusTag from '@/components/StatusTag.vue'
import request from '@/utils/request'

const loading = ref(false)
const list = ref([])
const showAdd = ref(false)
const submitting = ref(false)
const formRef = ref(null)
const communities = ref([])

const form = ref({ realName: '', phone: '', communityId: null })
const rules = {
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [{ required: true, message: '请输入手机号', trigger: 'blur' }],
  communityId: [{ required: true, message: '请选择社区', trigger: 'change' }],
}

async function fetchList() {
  loading.value = true
  try {
    const res = await request.get('/api/community/admins')
    list.value = res.data ?? []
  } catch { list.value = [] }
  finally { loading.value = false }
}

async function submitForm() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    await request.post('/api/community/admins', form.value)
    ElMessage.success('管理员已添加，默认密码 123456')
    showAdd.value = false
    form.value = { realName: '', phone: '', communityId: null }
    fetchList()
  } catch (e) { ElMessage.error(e?.msg || e?.message || '添加失败') }
  finally { submitting.value = false }
}

async function resetPwd(row) {
  try {
    await ElMessageBox.confirm(`确认重置 ${row.realName} 的密码为 123456？`, '确认')
    await request.put(`/api/community/admins/${row.id}/reset-password`)
    ElMessage.success('密码已重置为 123456')
  } catch {}
}

async function toggleStatus(row) {
  const action = row.status === 'active' ? '停用' : '启用'
  try {
    await ElMessageBox.confirm(`确认${action}管理员 ${row.realName}？`, '确认')
    const newStatus = row.status === 'active' ? 'disabled' : 'active'
    await request.put(`/api/community/admins/${row.id}/status`, { status: newStatus })
    ElMessage.success(`${action}成功`)
    fetchList()
  } catch (e) {
    ElMessage.error(e?.message || '操作失败')
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确认删除管理员 ${row.realName}？`, '确认', { type: 'warning' })
    const res = await request.delete(`/api/community/admins/${row.id}`)
    if (res.code === 200) {
      ElMessage.success('已禁用')
      fetchList()
    }
  } catch (e) {
    ElMessage.error(e?.message || '操作失败')
  }
}

onMounted(async () => {
  const commRes = await request.get('/api/common/region/community/all')
  if (commRes.code === 200) communities.value = commRes.data || []
  fetchList()
})
</script>

<style scoped>
.admin-manage { padding:20px; }
.page-header { display:flex; justify-content:space-between; align-items:center; margin-bottom:16px; }
.page-header h2 { margin:0; font-size:20px; }
</style>
