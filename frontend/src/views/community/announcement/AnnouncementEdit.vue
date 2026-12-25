<template>
  <div class="announcement-edit-container">
    <div class="header-bar">
      <el-button text @click="goBack">
        <el-icon><ArrowLeft /></el-icon> 返回
      </el-button>
      <h2 class="page-title">{{ isEdit ? '编辑公告' : '发布公告' }}</h2>
      <div class="header-actions">
        <template v-if="isEdit">
          <el-button type="primary" @click="saveEdit" :loading="saving">保存</el-button>
        </template>
        <template v-else>
          <el-button @click="saveDraft" :loading="saving">保存草稿</el-button>
          <el-button type="primary" @click="publishNow" :loading="publishing">立即发布</el-button>
        </template>
      </div>
    </div>

    <el-card shadow="never" class="form-card">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入公告标题" maxlength="100" show-word-limit />
        </el-form-item>

        <el-form-item label="推送范围" prop="pushType">
          <el-radio-group v-model="form.pushType">
            <el-radio value="ALL">全部</el-radio>
            <el-radio value="ELDER">仅长者</el-radio>
            <el-radio value="FAMILY">仅家属</el-radio>
            <el-radio value="VOLUNTEER">仅志愿者</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="封面图片">
          <el-upload
            :auto-upload="false"
            :show-file-list="false"
            accept="image/*"
            @change="uploadCover"
          >
            <template #trigger>
              <el-button type="primary">选择图片</el-button>
            </template>
            <template #tip>
              <span class="tip-text">建议尺寸 800x400，支持 JPG/PNG</span>
            </template>
          </el-upload>
          <div v-if="form.coverImage" class="cover-preview">
            <img :src="form.coverImage" alt="封面预览" />
            <el-button size="small" type="danger" circle @click="form.coverImage = ''">
              <el-icon><Close /></el-icon>
            </el-button>
          </div>
        </el-form-item>

        <el-form-item label="公告内容" prop="content">
          <div class="content-editor" @paste="handlePaste">
            <el-input
              v-model="form.content"
              type="textarea"
              :rows="12"
              placeholder="请输入公告内容...（支持粘贴图片自动上传）"
              maxlength="999999"
              show-word-limit
            />
          </div>
          <div v-if="uploading" class="upload-tip">图片上传中...</div>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const router = useRouter()
const route = useRoute()
const isEdit = computed(() => !!(route.params.id || route.query.id))

const formRef = ref(null)
const saving = ref(false)
const publishing = ref(false)
const uploading = ref(false)

// 上传封面图片
async function uploadCover(file) {
  const fd = new FormData()
  fd.append('file', file.raw)
  fd.append('dir', 'announcement')
  uploading.value = true
  try {
    const res = await request.post('/api/common/file/upload', fd, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    if (res.code === 200) form.coverImage = res.data.url
    else ElMessage.error(res.msg || '封面上传失败')
  } catch { ElMessage.error('封面上传失败') }
  finally { uploading.value = false }
}

// 粘贴图片时自动上传
async function handlePaste(e) {
  const items = e.clipboardData?.items
  if (!items) return
  for (const item of items) {
    if (item.type?.startsWith('image/')) {
      e.preventDefault()
      const file = item.getAsFile()
      if (!file) continue
      const fd = new FormData()
      fd.append('file', file)
      fd.append('dir', 'announcement')
      uploading.value = true
      try {
        const res = await request.post('/api/common/file/upload', fd, {
          headers: { 'Content-Type': 'multipart/form-data' }
        })
        if (res.code === 200) {
          form.content += `<img src="${res.data.url}" style="max-width:100%" />\n`
        }
      } catch {}
      finally { uploading.value = false }
    }
  }
}

const form = reactive({
  title: '',
  content: '',
  coverImage: '',
  pushType: 'ALL',
  status: 'draft',
})

const rules = {
  title: [
    { required: true, message: '请输入标题', trigger: 'blur' },
    { max: 100, message: '标题不超过100字', trigger: 'blur' },
  ],
  content: [
    { required: true, message: '请输入公告内容', trigger: 'blur' },
  ],
  pushType: [
    { required: true, message: '请选择推送类型', trigger: 'change' },
  ],
}

async function fetchDetail() {
  const id = route.params.id || route.query.id
  if (!id) return
  try {
    const res = await request.get(`/api/community/announcements/${id}`)
    if (res.code !== 200) return
    const d = res.data
    if (d) Object.assign(form, {
      title: d.title || '',
      content: d.content || '',
      coverImage: d.coverImage || '',
      pushType: d.pushType || 'ALL',
      status: d.status || 'DRAFT',
    })
  } catch {
    ElMessage.error('获取公告信息失败')
  }
}

async function saveEdit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    await request.put(`/api/community/announcements/${route.params.id || route.query.id}`, form)
    ElMessage.success('公告已更新')
    router.push('/community/announcements')
  } catch {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

async function saveDraft() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  form.status = 'DRAFT'
  try {
    if (isEdit.value) {
      await request.put(`/api/community/announcements/${route.params.id || route.query.id}`, form)
    } else {
      form.publishedAt = null
      await request.post('/api/community/announcements', form)
    }
    ElMessage.success('草稿已保存')
    router.push('/community/announcements')
  } catch {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

async function publishNow() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  publishing.value = true
  form.status = 'PUBLISHED'
  try {
    if (isEdit.value) {
      await request.put(`/api/community/announcements/${route.params.id || route.query.id}`, form)
    } else {
      await request.post('/api/community/announcements', form)
    }
    ElMessage.success('公告已发布')
    router.push('/community/announcements')
  } catch {
    ElMessage.error('发布失败')
  } finally {
    publishing.value = false
  }
}

function goBack() {
  router.push('/community/announcements')
}

onMounted(fetchDetail)
</script>

<style scoped>
.announcement-edit-container {
  padding: 20px;
}
.header-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}
.page-title {
  flex: 1;
  font-size: 22px;
  font-weight: 600;
  margin: 0;
}
.header-actions {
  display: flex;
  gap: 8px;
}
.form-card { border-radius:8px; }
.form-card :deep(.el-form-item__content) { flex:1; }
.form-card :deep(.el-textarea) { width:100%; }
.cover-preview {
  margin-top: 10px;
  position: relative;
  display: inline-block;
}
.cover-preview img {
  max-width: 400px;
  max-height: 200px;
  border-radius: 4px;
  border: 1px solid #dcdfe6;
}
.cover-preview .el-button {
  position: absolute;
  top: 4px;
  right: 4px;
}
.tip-text {
  font-size: 12px;
  color: #909399;
  margin-left: 8px;
}
.upload-tip { color:#909399; font-size:12px; margin-top:4px; }
.content-editor { width:100%; }
.content-editor :deep(.el-textarea__inner) { min-height:280px; }
</style>
