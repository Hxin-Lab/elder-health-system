<template>
  <div class="medical-container">
    <div class="toolbar">
      <el-button type="primary" size="small" @click="pickCamera">拍照上传</el-button>
      <el-button type="primary" plain size="small" @click="pickGallery">相册选取</el-button>
    </div>
    <input ref="cameraInput" type="file" accept="image/*" capture="environment" style="display:none" @change="onFileSelected" />
    <input ref="galleryInput" type="file" accept="image/*" style="display:none" @change="onFileSelected" />

    <div v-loading="loading" class="record-grid">
      <el-empty v-if="!loading && records.length === 0" description="暂无病历或体检报告，点击上方按钮上传" />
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
        <el-button class="record-del" size="small" text type="danger" @click="removeRecord(rec.id)">删除</el-button>
      </div>
    </div>

    <el-dialog v-model="confirmVisible" title="确认上传" width="320px" align-center :close-on-click-modal="false">
      <el-form label-width="70px" size="small">
        <el-form-item label="类型">
          <el-radio-group v-model="form.recordType">
            <el-radio value="MEDICAL">病历</el-radio>
            <el-radio value="EXAMINE">体检报告</el-radio>
            <el-radio value="OTHER">其他</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="名称">
          <el-input v-model="form.title" maxlength="100" placeholder="档案名称（默认取文件名）" />
        </el-form-item>
        <el-alert type="info" :closable="false" show-icon title="上传后自动同步至已绑定家属端，可点击缩略图查看原图" />
      </el-form>
      <template #footer>
        <el-button size="small" @click="confirmVisible = false">取消</el-button>
        <el-button size="small" type="primary" :loading="uploading" @click="confirmUpload">上传</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const records = ref([])
const cameraInput = ref(null)
const galleryInput = ref(null)
const confirmVisible = ref(false)
const uploading = ref(false)
let pendingFile = null
const form = ref({ recordType: 'MEDICAL', title: '' })

function pickCamera() { if (cameraInput.value) cameraInput.value.click() }
function pickGallery() { if (galleryInput.value) galleryInput.value.click() }

function onFileSelected(e) {
  const file = e.target.files && e.target.files[0]
  e.target.value = ''
  if (!file) return
  if (!/^image\//.test(file.type)) { ElMessage.warning('请选择图片文件'); return }
  pendingFile = file
  form.value.title = file.name
  form.value.recordType = 'MEDICAL'
  confirmVisible.value = true
}

async function confirmUpload() {
  if (!pendingFile) return
  uploading.value = true
  try {
    const fd = new FormData()
    fd.append('file', pendingFile)
    fd.append('dir', 'medical')
    const upRes = await request.post('/api/common/file/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
    if (!upRes || upRes.code !== 200) throw new Error('图片上传失败')
    const { url, name, size } = upRes.data
    const body = {
      recordType: form.value.recordType || 'MEDICAL',
      title: (form.value.title && form.value.title.trim()) || name || '病历档案',
      fileUrl: url,
      originalName: name || pendingFile.name,
      fileSize: size || pendingFile.size
    }
    const res = await request.post('/api/elder/medical-records', body)
    if (res && res.code === 200) {
      ElMessage.success('上传成功')
      confirmVisible.value = false
      fetchRecords()
    } else {
      throw new Error((res && res.msg) || '登记失败')
    }
  } catch (e) {
    ElMessage.error(e.message || '上传失败')
  } finally {
    uploading.value = false
    pendingFile = null
  }
}

async function fetchRecords() {
  loading.value = true
  try {
    const res = await request.get('/api/elder/medical-records')
    if (res && res.code === 200) records.value = res.data || []
  } catch {
    ElMessage.error('获取病历列表失败')
  } finally {
    loading.value = false
  }
}

async function removeRecord(id) {
  try {
    await ElMessageBox.confirm('确定删除该档案？删除后无法恢复。', '删除确认', { type: 'warning' })
  } catch { return }
  try {
    const res = await request.delete(`/api/elder/medical-records/${id}`)
    if (res && res.code === 200) { ElMessage.success('已删除'); fetchRecords() }
  } catch { ElMessage.error('删除失败') }
}

function typeLabel(t) { return { MEDICAL: '病历', EXAMINE: '体检报告', OTHER: '其他' }[t] || '档案' }
function typeTag(t) { return { MEDICAL: 'danger', EXAMINE: 'success', OTHER: 'info' }[t] || 'info' }
function formatTime(s) { if (!s) return ''; return new Date(s).toLocaleDateString('zh-CN') }

onMounted(fetchRecords)
</script>

<style scoped>
.medical-container { padding: 16px; }
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.record-grid { display: flex; flex-direction: column; gap: 12px; min-height: 200px; }
.record-card {
  position: relative;
  display: flex; align-items: center; gap: 12px;
  padding: 10px; border: 1px solid #ebeef5; border-radius: 10px; background: #fff;
}
.record-thumb { width: 72px; height: 72px; border-radius: 6px; flex-shrink: 0; cursor: zoom-in; }
.record-info { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 4px; }
.record-title { font-size: 14px; color: #303133; font-weight: 500; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.record-time { font-size: 12px; color: #909399; }
.ocr-hint { font-size: 12px; color: #e6a23c; }
.record-del { flex-shrink: 0; }
</style>
