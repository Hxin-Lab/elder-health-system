<template>
  <div class="sos-container">
    <div class="sos-button-wrapper">
      <SosButton />
    </div>

    <div class="history-section">
      <h2 class="section-title">求助历史</h2>
      <el-table
        :data="historyList"
        style="width:100%"
        stripe
        v-loading="loading"
      >
        <el-table-column
          prop="createdAt"
          label="时间"
          width="180"
        >
          <template #default="{ row }">
            {{ formatDateTime(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column
          prop="status"
          label="状态"
          width="100"
        >
          <template #default="{ row }">
            <StatusTag :status="row.status" size="small" />
          </template>
        </el-table-column>
        <el-table-column
          prop="description"
          label="描述"
          min-width="200"
          show-overflow-tooltip
        />
        <el-table-column
          label="处理备注"
          min-width="160"
          show-overflow-tooltip
        >
          <template #default="{ row }">
            {{ row.remark || '--' }}
          </template>
        </el-table-column>
      </el-table>
      <div v-if="!loading && historyList.length === 0" class="empty-state">
        <el-empty description="暂无求助历史" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import StatusTag from '@/components/StatusTag.vue'
import { getUser } from '@/utils/auth'
import SosButton from '@/components/SosButton.vue'

const loading = ref(false)
const historyList = ref([])

function formatDateTime(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  const hour = String(d.getHours()).padStart(2, '0')
  const minute = String(d.getMinutes()).padStart(2, '0')
  return `${year}-${month}-${day} ${hour}:${minute}`
}

async function fetchHistory() {
  loading.value = true
  try {
    const res = await request.get('/api/elder/sos/history')
    if (res.code === 200) {
      historyList.value = res.data || []
    }
  } catch {
    ElMessage.error('获取求助历史失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchHistory()
})
</script>

<style scoped>
.sos-container {
  padding: 24px;
}
.sos-button-wrapper {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 240px;
  margin-bottom: 40px;
}
.history-section {
  margin-top: 8px;
}
.section-title {
  font-size: 20px;
  font-weight: 500;
  color: #303133;
  margin: 0 0 16px;
}
.empty-state {
  margin-top: 40px;
}
</style>
