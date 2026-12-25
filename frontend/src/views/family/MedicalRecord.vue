<template>
  <div class="medical-container">
    <div class="elder-selector">
      <span class="selector-label">监护长者</span>
      <el-select v-model="currentElderId" placeholder="请选择长者" size="small" @change="fetchRecords">
        <el-option v-for="elder in elders" :key="elder.id" :label="elder.name" :value="elder.id" />
      </el-select>
    </div>

    <div v-loading="loading" class="record-grid">
      <el-empty v-if="!loading && records.length === 0" description="该长者暂无病历或体检报告" />
      <div v-for="rec in records" :key="rec.id" class="record-card">
        <el-image
          :src="rec.fileUrl"
          fit="cover"
          class="record-thumb"
          :preview-src-list="[rec.fileUrl]"
          :initial-index="0"
          preview-teleported
        />
        <div class="record-info">
          <span class="record-title">{{ rec.title || rec.originalName || '未命名档案' }}</span>
          <el-tag size="small" :type="typeTag(rec.recordType)">{{ typeLabel(rec.recordType) }}</el-tag>
          <span class="record-time">{{ formatTime(rec.createdAt) }}</span>
          <span v-if="rec.ocrStatus !== 'DONE'" class="ocr-hint">AI识别待接入</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const elders = ref([])
const currentElderId = ref(null)
const loading = ref(false)
const records = ref([])

async function fetchElders() {
  try {
    const res = await request.get('/api/family/dashboard/elders')
    if (res && res.code === 200) {
      elders.value = res.data || []
      if (elders.value.length > 0) {
        currentElderId.value = elders.value[0].id
        fetchRecords()
      }
    }
  } catch {
    ElMessage.error('获取长者列表失败')
  }
}

async function fetchRecords() {
  if (!currentElderId.value) { records.value = []; return }
  loading.value = true
  try {
    const res = await request.get('/api/family/medical-records', { params: { elderId: currentElderId.value } })
    if (res && res.code === 200) records.value = res.data || []
  } catch {
    ElMessage.error('获取病历列表失败')
  } finally {
    loading.value = false
  }
}

function typeLabel(t) { return { MEDICAL: '病历', EXAMINE: '体检报告', OTHER: '其他' }[t] || '档案' }
function typeTag(t) { return { MEDICAL: 'danger', EXAMINE: 'success', OTHER: 'info' }[t] || 'info' }
function formatTime(s) { if (!s) return ''; return new Date(s).toLocaleDateString('zh-CN') }

onMounted(fetchElders)
</script>

<style scoped>
.medical-container { padding: 16px; }
.elder-selector { display: flex; align-items: center; gap: 10px; margin-bottom: 16px; }
.selector-label { font-size: 14px; color: #606266; white-space: nowrap; }
.elder-selector .el-select { flex: 1; }
.record-grid { display: flex; flex-direction: column; gap: 12px; min-height: 200px; }
.record-card {
  display: flex; align-items: center; gap: 12px;
  padding: 10px; border: 1px solid #ebeef5; border-radius: 10px; background: #fff;
}
.record-thumb { width: 72px; height: 72px; border-radius: 6px; flex-shrink: 0; cursor: zoom-in; }
.record-info { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 4px; }
.record-title { font-size: 14px; color: #303133; font-weight: 500; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.record-time { font-size: 12px; color: #909399; }
.ocr-hint { font-size: 12px; color: #e6a23c; }
</style>
