<template>
  <div class="binding-review-container">
    <h2 class="page-title">绑定审核</h2>

    <el-card shadow="never">
      <el-table :data="pendingList" v-loading="loading" stripe>
        <el-table-column type="index" label="#" width="50" />
        <el-table-column prop="familyName" label="家属姓名" min-width="100" />
        <el-table-column prop="familyPhone" label="家属电话" width="130" />
        <el-table-column prop="elderName" label="长者姓名" min-width="100" />
        <el-table-column prop="elderPhone" label="长者电话" width="130" />
        <el-table-column prop="relation" label="关系" width="80" />
        <el-table-column prop="createdAt" label="申请时间" width="160">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="80">
          <template #default="{row}">
            <el-tag :type="row.auditStatus==='PENDING'?'warning':row.auditStatus==='APPROVED'?'success':'danger'" size="small">
              {{ row.auditStatus==='PENDING'?'待审核':row.auditStatus==='APPROVED'?'已通过':'已驳回' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <template v-if="row.auditStatus === 'PENDING'">
              <el-button type="success" size="small" @click="approve(row)">通过</el-button>
              <el-button type="danger" size="small" plain @click="reject(row)">驳回</el-button>
            </template>
            <span v-else style="color:#909399">-</span>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && !pendingList.length" description="暂无待审核申请" />
      <div v-if="total > 0" class="pagination-wrap">
        <el-pagination v-model:current-page="page" :page-size="pageSize" :page-sizes="[10,20,50]" :total="total" layout="total,sizes,prev,pager,next" @current-change="fetchData" @size-change="(v)=>{pageSize=v;fetchData()}" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const pendingList = ref([])
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)

function formatTime(t) {
  if (!t) return '-'
  return new Date(t).toLocaleString('zh-CN', { hour12: false })
}

async function fetchData() {
  loading.value = true
  try {
    const res = await request.get('/api/community/families/pending', { params: { page: page.value, pageSize: pageSize.value } })
    const d = res.data ?? res
    pendingList.value = d.list ?? d.records ?? []
    total.value = d.total ?? pendingList.value.length
  } catch (e) { ElMessage.error(e?.message || '获取数据失败') }
  finally { loading.value = false }
}

async function approve(row) {
  try {
    const res = await request.post(`/api/community/families/${row.bindingId}/approve`)
    if (res.code === 200) { ElMessage.success('已通过'); fetchData() }
    else ElMessage.error(res.msg || '操作失败')
  } catch (e) { ElMessage.error(e?.message || '操作失败') }
}

async function reject(row) {
  try {
    const { value } = await ElMessageBox.prompt('请输入驳回原因', '驳回申请', {
      inputPlaceholder: '选填', confirmButtonText: '确认驳回', cancelButtonText: '取消', type: 'warning'
    })
    const res = await request.post(`/api/community/families/${row.bindingId}/reject`, null, { params: { reason: value || '' } })
    if (res.code === 200) { ElMessage.success('已驳回'); fetchData() }
    else ElMessage.error(res.msg || '操作失败')
  } catch (e) {
    if (e !== 'cancel' && e?.message !== 'cancel') ElMessage.error(e?.message || '操作失败')
  }
}

onMounted(fetchData)
</script>

<style scoped>
.binding-review-container { padding:20px; }
.page-title { font-size:22px; font-weight:600; margin-bottom:16px; }
.pagination-wrap { display:flex; justify-content:flex-end; margin-top:16px; }
</style>
