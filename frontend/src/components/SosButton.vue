<template>
  <div class="sos-container">
    <el-button
      :class="['sos-button', { shaking: isShaking }]"
      @click="openSosDialog"
      :loading="loading"
      :disabled="cooldown > 0"
    >
      <span class="sos-icon">SOS</span>
      <span class="sos-text">紧急求助</span>
    </el-button>
    <div v-if="cooldown > 0" class="cooldown-tip">
      请勿频繁操作，{{ cooldown }}秒后可再次发送
    </div>

    <!-- SOS 发起表单：位置 + 求助描述 -->
    <el-dialog v-model="dialogVisible" title="紧急求助" width="340px" align-center :close-on-click-modal="false"
      :close-on-press-escape="false">
      <el-form label-width="80px" size="small">
        <el-alert type="warning" :closable="false" show-icon
          title="提交后将立即通知您的家属与社区，请如实填写"
          style="margin-bottom:12px" />
        <el-form-item label="位置">
          <el-input v-model="form.location" placeholder="请输入位置，如：3号楼502室" />
        </el-form-item>
        <el-form-item label="求助描述">
          <el-input v-model="form.description" type="textarea" :rows="4" maxlength="200" show-word-limit
            placeholder="请描述您的紧急情况，如：突感头晕、急需帮助" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="dialogVisible = false">取消</el-button>
        <el-button size="small" type="danger" :loading="loading" @click="submitSos">确认求助</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '../utils/request'

const loading = ref(false)
const cooldown = ref(0)
const isShaking = ref(true)
let timer = null

const dialogVisible = ref(false)
const form = ref({ location: '', description: '' })

const emit = defineEmits(['sos-sent'])

function openSosDialog() {
  if (cooldown.value > 0) return
  form.value = { location: '', description: '' }
  dialogVisible.value = true
  // 尝试自动获取当前位置（经纬度），同时允许长者手动填写位置文字
  getCurrentPosition().then((pos) => {
    if (pos) {
      form.value.latitude = pos.latitude
      form.value.longitude = pos.longitude
    }
  })
}

async function submitSos() {
  if (!form.value.location || !form.value.location.trim()) {
    ElMessage.warning('请填写位置')
    return
  }
  if (!form.value.description || !form.value.description.trim()) {
    ElMessage.warning('请填写求助描述')
    return
  }

  loading.value = true
  try {
    const sosData = {
      description: form.value.description.trim(),
      location: form.value.location.trim()
    }
    if (form.value.latitude != null && form.value.longitude != null) {
      sosData.latitude = form.value.latitude
      sosData.longitude = form.value.longitude
    }

    const res = await request.post('/api/elder/sos', sosData)
    if (res.code === 200) {
      ElMessage.success('紧急求助已发送！请保持电话畅通')
      dialogVisible.value = false
      emit('sos-sent')
      startCooldown()
    }
  } catch (e) {
    ElMessage.error('发送失败，请拨打紧急电话')
  } finally {
    loading.value = false
  }
}

/** 获取浏览器地理位置 */
function getCurrentPosition() {
  if (!navigator.geolocation) return null

  return new Promise((resolve) => {
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        resolve({
          latitude: pos.coords.latitude,
          longitude: pos.coords.longitude,
        })
      },
      () => resolve(null),
      { enableHighAccuracy: true, timeout: 8000 }
    )
  })
}

function startCooldown() {
  cooldown.value = 60
  timer = setInterval(() => {
    cooldown.value--
    if (cooldown.value <= 0) {
      clearInterval(timer)
      timer = null
    }
  }, 1000)
}

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.sos-container {
  display: flex; flex-direction: column; align-items: center; gap: 8px;
}
.sos-button {
  width: 120px; height: 120px; border-radius: 50% !important;
  background: linear-gradient(145deg, #f56c6c, #e03030) !important;
  border: 4px solid #fff !important;
  box-shadow: 0 4px 20px rgba(245,108,108,0.4) !important;
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  gap: 4px; transition: all 0.3s;
}
.sos-button:hover {
  transform: scale(1.05);
  box-shadow: 0 6px 30px rgba(245,108,108,0.6) !important;
}
.sos-icon { font-size: 28px; font-weight: 900; color: #fff; letter-spacing: 2px; }
.sos-text { font-size: 14px; color: #fff; }
.shaking { animation: shake 2s ease-in-out infinite; }
@keyframes shake {
  0%, 100% { transform: rotate(0deg); }
  2% { transform: rotate(5deg); }
  4% { transform: rotate(-5deg); }
  6% { transform: rotate(3deg); }
  8% { transform: rotate(-3deg); }
  10%, 100% { transform: rotate(0deg); }
}
.cooldown-tip { font-size: 12px; color: #909399; }
</style>
