<template>
  <div class="activity-edit-container">
    <div class="header-bar">
      <el-button text @click="$router.push('/community/activities')">
        <el-icon><ArrowLeft /></el-icon> 返回
      </el-button>
      <h2 class="page-title">{{ isEdit ? '编辑活动' : '创建活动' }}</h2>
      <div class="header-actions">
        <el-button type="primary" @click="saveActivity" :loading="saving">{{ isEdit ? '保存' : '创建活动' }}</el-button>
      </div>
    </div>

    <el-card shadow="never" class="form-card">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
        <el-form-item label="活动类型" prop="activityType">
          <el-select v-model="form.activityType" placeholder="请选择活动类型" style="width: 100%">
            <el-option label="义诊" value="FREE_CLINIC" />
            <el-option label="讲座" value="LECTURE" />
            <el-option label="运动" value="SPORTS" />
            <el-option label="文娱" value="ENTERTAINMENT" />
            <el-option label="其他" value="OTHER" />
          </el-select>
        </el-form-item>

        <el-form-item label="活动名称" prop="title">
          <el-input v-model="form.title" placeholder="请输入活动名称" maxlength="100" show-word-limit />
        </el-form-item>

        <el-form-item label="活动描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="6"
            placeholder="请输入活动描述..."
            maxlength="2000"
            show-word-limit
          />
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
          </el-upload>
          <div v-if="uploading" style="font-size:12px;color:#909399">上传中...</div>
          <div v-if="form.coverImage" class="cover-preview">
            <img :src="form.coverImage" alt="封面" />
            <el-button size="small" type="danger" circle @click="form.coverImage = ''">
              <el-icon><Close /></el-icon>
            </el-button>
          </div>
        </el-form-item>

        <el-form-item label="活动地点" prop="location">
          <el-input v-model="form.location" placeholder="请输入地点" />
        </el-form-item>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="开始时间" prop="startTime">
              <el-date-picker
                v-model="form.startTime"
                type="datetime"
                placeholder="选择开始时间"
                style="width: 100%"
                value-format="YYYY-MM-DD HH:mm:ss"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束时间" prop="endTime">
              <el-date-picker
                v-model="form.endTime"
                type="datetime"
                placeholder="选择结束时间"
                style="width: 100%"
                value-format="YYYY-MM-DD HH:mm:ss"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="人数上限">
              <el-input-number v-model="form.maxParticipants" :min="0" :max="9999" style="width:100%" />
              <div style="font-size:12px;color:#909399;margin-top:4px">0 表示不限制人数</div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="报名截止">
              <el-date-picker v-model="form.registrationDeadline" type="datetime" placeholder="选填" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" />
              <div style="font-size:12px;color:#909399;margin-top:4px">不填则默认为开始时间</div>
            </el-form-item>
          </el-col>
        </el-row>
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
const isEdit = computed(() => !!route.params.id || route.query.id)

const formRef = ref(null)
const saving = ref(false)

const form = reactive({
  title: '',
  activityType: 'LECTURE',
  description: '',
  coverImage: '',
  location: '',
  startTime: '',
  endTime: '',
  maxParticipants: 0,
  registrationDeadline: '',
})

const rules = {
  activityType: [{ required: true, message: '请选择活动类型', trigger: 'change' }],
  title: [
    { required: true, message: '请输入活动名称', trigger: 'blur' },
    { max: 100, message: '名称不超过100字', trigger: 'blur' },
  ],
  description: [{ required: true, message: '请输入活动描述', trigger: 'blur' }],
  location: [{ required: true, message: '请输入活动地点', trigger: 'blur' }],
  startTime: [
    { required: true, message: '请选择开始时间', trigger: 'change' },
    { validator: (_rule, val, cb) => {
      if (!val) return cb()
      if (new Date(val) <= new Date()) return cb(new Error('开始时间必须晚于当前时间'))
      cb()
    }, trigger: 'change' }
  ],
  endTime: [
    { required: true, message: '请选择结束时间', trigger: 'change' },
    { validator: (_rule, val, cb) => {
      if (!val || !form.startTime) return cb()
      if (new Date(val) <= new Date(form.startTime)) return cb(new Error('结束时间必须晚于开始时间'))
      cb()
    }, trigger: 'change' }
  ],
  maxParticipants: [{ required: true, message: '请设置最大参与人数', trigger: 'blur' }],
}

const uploading = ref(false)

async function uploadCover(file) {
  const fd = new FormData()
  fd.append('file', file.raw)
  fd.append('dir', 'activity')
  uploading.value = true
  try {
    const res = await request.post('/api/common/file/upload', fd, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    if (res.code === 200) form.coverImage = res.data.url
    else ElMessage.error(res.msg || '上传失败')
  } catch { ElMessage.error('上传失败') }
  finally { uploading.value = false }
}

async function fetchDetail() {
  if (!(route.params.id || route.query.id)) return
  try {
    const res = await request.get(`/api/community/activities/${route.params.id || route.query.id}`)
    if (res.code !== 200) return
    const d = res.data
    Object.assign(form, {
      activityType: d.activityType || d.type || '',
      title: d.title || '',
      description: d.description || '',
      coverImage: d.coverImage || '',
      location: d.location || '',
      startTime: d.startTime || '',
      endTime: d.endTime || '',
      maxParticipants: d.maxParticipants ?? 0,
    })
  } catch {
    ElMessage.error('获取活动信息失败')
  }
}

async function saveActivity() {
  if (!(await formRef.value?.validate().catch(() => false))) return
  saving.value = true
  try {
    if (isEdit.value) {
      await request.put(`/api/community/activities/${route.params.id || route.query.id}`, form)
    } else {
      await request.post('/api/community/activities', form)
    }
    ElMessage.success(isEdit.value ? '已保存' : '活动已创建')
    router.push('/community/activities')
  } catch { ElMessage.error('保存失败') }
  finally { saving.value = false }
}

onMounted(fetchDetail)
</script>

<style scoped>
.activity-edit-container {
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
.form-card {
  border-radius: 8px;
  max-width: 800px;
}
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
</style>
