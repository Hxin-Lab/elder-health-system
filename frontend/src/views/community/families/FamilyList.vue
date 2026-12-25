<template>
  <div class="family-list-container">
    <h2 class="page-title">家属列表</h2>

    <el-card shadow="never">
      <el-table :data="familyList" v-loading="loading" stripe style="width:100%">
        <el-table-column type="index" label="#" width="60" />
        <el-table-column prop="realName" label="姓名" min-width="100" />
        <el-table-column label="性别" width="60">
          <template #default="{row}">{{ row.gender === 1 ? '男' : row.gender === 2 ? '女' : '-' }}</template>
        </el-table-column>
        <el-table-column prop="phone" label="电话" width="130" />
        <el-table-column prop="communityName" label="社区" min-width="120" />
        <el-table-column label="绑定长者" width="100" align="center">
          <template #default="{row}">
            <el-tag type="primary" size="small">{{ row.bindingCount || 0 }}人</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="80">
          <template #default="{row}">
            <el-tag :type="row.status === '启用' ? 'success' : 'danger'" size="small">{{ row.status || '-' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180">
          <template #default="{row}">
            <el-button type="primary" link size="small" @click="viewDetail(row)">详情</el-button>
            <el-button type="primary" link size="small" @click="editFamily(row)">编辑</el-button>
            <el-button v-if="row.status==='启用'" type="danger" link size="small" @click="toggleStatus(row,'disable')">禁用</el-button>
            <el-button v-else type="success" link size="small" @click="toggleStatus(row,'enable')">启用</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && !familyList.length" description="暂无家属记录" />
      <div v-if="total > 0" class="pagination-wrap">
        <el-pagination v-model:current-page="page" :page-size="pageSize" :page-sizes="[10,20,50]" :total="total" layout="total,sizes,prev,pager,next" @current-change="fetchData" @size-change="(v)=>{pageSize=v;fetchData()}" />
      </div>
    </el-card>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" title="家属详情" width="520px" align-center>
      <div v-if="detailRow">
        <el-descriptions :column="1" border size="small">
          <el-descriptions-item label="姓名">{{ detailRow.realName }}</el-descriptions-item>
          <el-descriptions-item label="电话">{{ detailRow.phone || '-' }}</el-descriptions-item>
          <el-descriptions-item label="绑定长者数">{{ detailRow.bindingCount }}人</el-descriptions-item>
        </el-descriptions>
        <el-divider content-position="left">绑定的长者</el-divider>
        <el-table :data="detailRow.boundElders" size="small" stripe>
          <el-table-column prop="elderName" label="姓名" min-width="100" />
          <el-table-column label="性别" width="60">
            <template #default="{row}">{{ row.gender === 1 ? '男' : row.gender === 2 ? '女' : '-' }}</template>
          </el-table-column>
          <el-table-column prop="elderPhone" label="电话" width="130" />
          <el-table-column prop="relation" label="关系" width="80" />
          <el-table-column label="状态" width="90">
            <template #default="{row}">
              <el-tag :type="row.auditStatus === 'APPROVED' ? 'success' : row.auditStatus === 'PENDING' ? 'warning' : 'danger'" size="small">
                {{ row.auditStatus === 'APPROVED' ? '已通过' : row.auditStatus === 'PENDING' ? '待审核' : '已驳回' }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-dialog>

    <!-- 编辑弹窗 -->
    <el-dialog v-model="editVisible" title="编辑家属信息" width="420px" align-center>
      <el-form :model="editForm" label-width="80px">
        <el-form-item label="姓名"><el-input v-model="editForm.realName" /></el-form-item>
        <el-form-item label="电话"><el-input v-model="editForm.phone" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="editVisible=false">取消</el-button><el-button type="primary" :loading="editSaving" @click="saveEdit">保存</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const familyList = ref([])
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const detailVisible = ref(false)
const detailRow = ref(null)
const editVisible = ref(false)
const editSaving = ref(false)
const editForm = reactive({ familyUserId: null, realName: '', phone: '' })

function viewDetail(row) {
  detailRow.value = row
  detailVisible.value = true
}

function editFamily(row) {
  editForm.familyUserId = row.familyUserId
  editForm.realName = row.realName
  editForm.phone = row.phone
  editVisible.value = true
}

async function saveEdit() {
  editSaving.value = true
  try {
    const res = await request.put(`/api/community/families/user/${editForm.familyUserId}`, { realName: editForm.realName, phone: editForm.phone })
    if (res.code === 200) { ElMessage.success('已保存'); editVisible.value = false; fetchData() }
    else ElMessage.error(res.msg || '保存失败')
  } catch (e) { ElMessage.error(e?.message || '保存失败') }
  finally { editSaving.value = false }
}

async function toggleStatus(row, action) {
  const label = action === 'enable' ? '启用' : '禁用'
  try {
    await ElMessageBox.confirm(`确定${label}该家属账号吗？`, '确认操作', { type: 'warning', confirmButtonText: `确定${label}`, cancelButtonText: '取消' })
    const res = await request.put(`/api/community/families/user/${row.familyUserId}/status`, { status: label })
    if (res.code === 200) { ElMessage.success('操作成功'); fetchData() }
    else ElMessage.error(res.msg || '操作失败')
  } catch (e) {
    if (e !== 'cancel' && e?.message !== 'cancel') ElMessage.error('操作失败')
    else ElMessage.info(`已取消${label}`)
  }
}

async function fetchData() {
  loading.value = true
  try {
    const res = await request.get('/api/community/families/list', { params: { page: page.value, pageSize: pageSize.value } })
    const d = res.data ?? res
    familyList.value = d.list ?? d.records ?? []
    total.value = d.total ?? familyList.value.length
  } catch { ElMessage.error('获取数据失败') }
  finally { loading.value = false }
}

fetchData()
</script>

<style scoped>
.family-list-container { padding:20px; }
.page-title { font-size:22px; font-weight:600; margin-bottom:16px; }
.pagination-wrap { display:flex; justify-content:flex-end; margin-top:16px; }
</style>
