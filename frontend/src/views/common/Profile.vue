<template>
  <el-dialog :model-value="visible" title="个人中心" width="380px" align-center :close-on-click-modal="false" destroy-on-close @update:model-value="$emit('close')" @close="$emit('close')">
    <div class="profile-body">
      <div class="profile-header">
        <el-tooltip content="点击修改头像" placement="top">
          <el-avatar :size="60" :src="avatarPreview || avatarUrl" class="avatar-upload" @click="triggerUpload">
            {{ user?.realName?.charAt(0) || '用' }}
          </el-avatar>
        </el-tooltip>
        <input ref="fileInput" type="file" accept="image/*" style="display:none" @change="onFileSelected" />
        <div v-if="avatarPreview" class="avatar-actions">
          <el-button size="small" @click="cancelAvatar">取消</el-button>
          <el-button size="small" type="primary" :loading="avatarLoading" @click="confirmAvatar">确定修改</el-button>
        </div>
        <h3>{{ user?.realName || '用户' }}</h3>
        <p class="profile-phone">{{ user?.phone }}</p>
        <el-tag :type="roleTag" size="small">{{ roleLabel }}</el-tag>
      </div>

      <el-divider style="margin:12px 0" />

      <div class="profile-menu">
        <div class="menu-item" @click="showPwd = true">
          <el-icon><Lock /></el-icon><span>修改密码</span><el-icon><ArrowRight /></el-icon>
        </div>
        <div v-if="isVolunteer" class="menu-item" @click="openQrcode">
          <el-icon><Wallet /></el-icon><span>收款码</span><el-icon><ArrowRight /></el-icon>
        </div>
        <div class="menu-item logout" @click="handleLogout">
          <el-icon><SwitchButton /></el-icon><span>退出登录</span>
        </div>
      </div>
    </div>

    <!-- 修改密码弹窗 -->
    <el-dialog v-model="showPwd" title="" width="380px" align-center :close-on-click-modal="false" append-to-body destroy-on-close>
      <div class="pwd-dialog">
        <div class="pwd-icon-wrap"><el-icon :size="36"><Lock /></el-icon></div>
        <h3 class="pwd-title">修改密码</h3>
        <p class="pwd-desc">请输入新旧密码完成修改</p>
        <el-form ref="pwdRef" :model="pwdForm" :rules="pwdRules" label-width="0" class="pwd-form">
          <el-form-item prop="oldPassword">
            <el-input v-model="pwdForm.oldPassword" type="password" placeholder="当前密码" show-password :prefix-icon="Lock" />
          </el-form-item>
          <el-form-item prop="newPassword">
            <el-input v-model="pwdForm.newPassword" type="password" placeholder="新密码（至少6位）" show-password :prefix-icon="Lock" />
          </el-form-item>
          <el-form-item prop="confirmPassword">
            <el-input v-model="pwdForm.confirmPassword" type="password" placeholder="确认新密码" show-password :prefix-icon="Lock" />
          </el-form-item>
        </el-form>
        <div class="pwd-actions">
          <el-button size="default" @click="showPwd=false">取消</el-button>
          <el-button size="default" type="primary" :loading="pwdLoading" @click="changePassword" round>确认修改</el-button>
        </div>
      </div>
    </el-dialog>

    <!-- 收款码弹窗-志愿者 -->
    <el-dialog v-model="showQrcode" title="" width="380px" align-center :close-on-click-modal="false" append-to-body destroy-on-close @open="fetchQrcode">
      <div class="pwd-dialog">
        <div class="pwd-icon-wrap"><el-icon :size="36"><Wallet /></el-icon></div>
        <h3 class="pwd-title">收款码</h3>
        <p class="pwd-desc">上传个人微信或支付宝收款码，付款方扫码付款</p>
        <el-form label-width="0" class="pwd-form">
          <el-form-item label="收款码类型" label-position="top">
            <el-radio-group v-model="qrcodeType">
              <el-radio value="WECHAT">微信</el-radio>
              <el-radio value="ALIPAY">支付宝</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item>
            <div class="qrcode-upload" @click="triggerQrcodeUpload">
              <img v-if="qrcodePreview || qrcodeUrl" :src="qrcodePreview || qrcodeUrl" class="qrcode-img" alt="收款码" />
              <div v-else class="qrcode-placeholder">
                <el-icon :size="28"><Plus /></el-icon>
                <span>点击上传收款码</span>
              </div>
            </div>
            <input ref="qrcodeFileInput" type="file" accept="image/*" style="display:none" @change="onQrcodeFileSelected" />
          </el-form-item>
        </el-form>
        <div class="pwd-actions">
          <el-button size="default" @click="showQrcode=false">取消</el-button>
          <el-button size="default" type="primary" :loading="qrcodeLoading" @click="saveQrcode" round>保存</el-button>
        </div>
      </div>
    </el-dialog>
  </el-dialog>
</template>

<script setup>
import { ref, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { removeToken, removeUser, getUser, setUser } from '@/utils/auth'
import request from '@/utils/request'

defineProps({ visible: Boolean })
const emit = defineEmits(['close'])

const user = ref(getUser())
const avatarUrl = ref(user.value?.avatar || '')
const avatarPreview = ref('')
const avatarLoading = ref(false)
const pendingFile = ref(null)
const fileInput = ref(null)
const showPwd = ref(false)
const pwdLoading = ref(false)
const pwdRef = ref(null)
const pwdForm = ref({ oldPassword: '', newPassword: '', confirmPassword: '' })
const pwdRules = {
  oldPassword: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
  newPassword: [{ required: true, message: '请输入新密码', trigger: 'blur' }, { min: 6, message: '至少6位', trigger: 'blur' }],
  confirmPassword: [{ required: true, message: '请确认密码', trigger: 'blur' }, { validator: (r, v, cb) => v !== pwdForm.value.newPassword ? cb(new Error('密码不一致')) : cb(), trigger: 'blur' }]
}

const roleLabel = computed(() => {
  const map = { ELDER: '长者', FAMILY: '家属', VOLUNTEER: '志愿者', COMMUNITY_ADMIN: '社区管理员', SUPER_ADMIN: '超级管理员' }
  return map[user.value?.roles?.[0]] || '用户'
})
const roleTag = computed(() => {
  const map = { ELDER: 'success', FAMILY: 'warning', VOLUNTEER: 'info', COMMUNITY_ADMIN: 'danger', SUPER_ADMIN: 'danger' }
  return map[user.value?.roles?.[0]] || 'info'
})
const isVolunteer = computed(() => (user.value?.roles || []).includes('VOLUNTEER'))

async function changePassword() {
  if (!(await pwdRef.value?.validate().catch(() => false))) return
  pwdLoading.value = true
  try {
    const res = await request.post('/api/common/auth/reset-password', { oldPassword: pwdForm.value.oldPassword, newPassword: pwdForm.value.newPassword })
    if (res.code === 200) {
      ElMessage.success('密码已修改，请重新登录')
      showPwd.value = false
      removeToken()
      removeUser()
      setTimeout(() => { window.location.href = '/login' }, 1000)
    } else ElMessage.error(res.msg || '修改失败')
  } catch (e) { ElMessage.error(e.message) }
  finally { pwdLoading.value = false }
}

// 头像 — 选择文件后本地预览
function triggerUpload() {
  fileInput.value?.click()
}

function onFileSelected(e) {
  const file = e.target?.files?.[0]
  if (!file) return
  pendingFile.value = file
  // 本地预览
  const reader = new FileReader()
  reader.onload = (ev) => { avatarPreview.value = ev.target.result }
  reader.readAsDataURL(file)
  // 重置 input
  e.target.value = ''
}

function cancelAvatar() {
  avatarPreview.value = ''
  pendingFile.value = null
}

async function confirmAvatar() {
  if (!pendingFile.value) return
  avatarLoading.value = true
  try {
    // 上传文件
    const fd = new FormData()
    fd.append('file', pendingFile.value)
    fd.append('dir', 'avatar')
    const uploadRes = await request.post('/api/common/file/upload', fd, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    if (uploadRes.code !== 200) {
      ElMessage.error(uploadRes.msg || '上传失败')
      return
    }
    const url = uploadRes.data.url
    // 更新用户头像
    const updateRes = await request.post('/api/common/auth/update-avatar', { avatarUrl: url })
    if (updateRes.code === 200) {
      avatarUrl.value = url
      avatarPreview.value = ''
      pendingFile.value = null
      const u = getUser()
      if (u) { u.avatar = url; setUser(u) }
      window.dispatchEvent(new Event('user-profile-updated'))
      ElMessage.success('头像更新成功')
    } else {
      ElMessage.error(updateRes.msg || '头像更新失败')
    }
  } catch {
    ElMessage.error('上传失败')
  } finally {
    avatarLoading.value = false
  }
}

const handleLogout = () => {
  ElMessageBox.confirm('确定退出登录？', '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' })
    .then(() => { removeToken(); removeUser(); window.location.href = '/login' })
    .catch(() => {})
}

// 收款码-志愿者
const showQrcode = ref(false)
const qrcodeLoading = ref(false)
const qrcodeUrl = ref('')
const qrcodeType = ref('WECHAT')
const qrcodePreview = ref('')
const pendingQrcodeFile = ref(null)
const qrcodeFileInput = ref(null)

function openQrcode() {
  qrcodePreview.value = ''
  pendingQrcodeFile.value = null
  showQrcode.value = true
}

async function fetchQrcode() {
  try {
    const res = await request.get('/api/volunteer/payment-qrcode')
    if (res.code === 200) {
      qrcodeUrl.value = res.data?.qrcode || ''
      qrcodeType.value = res.data?.qrcodeType || 'WECHAT'
    }
  } catch {}
}

function triggerQrcodeUpload() {
  qrcodeFileInput.value?.click()
}

function onQrcodeFileSelected(e) {
  const file = e.target?.files?.[0]
  if (!file) return
  pendingQrcodeFile.value = file
  const reader = new FileReader()
  reader.onload = (ev) => { qrcodePreview.value = ev.target.result }
  reader.readAsDataURL(file)
  e.target.value = ''
}

async function saveQrcode() {
  qrcodeLoading.value = true
  try {
    let url = qrcodeUrl.value
    if (pendingQrcodeFile.value) {
      const fd = new FormData()
      fd.append('file', pendingQrcodeFile.value)
      fd.append('dir', 'qrcode')
      const uploadRes = await request.post('/api/common/file/upload', fd, {
        headers: { 'Content-Type': 'multipart/form-data' }
      })
      if (uploadRes.code !== 200) {
        ElMessage.error(uploadRes.msg || '上传失败')
        return
      }
      url = uploadRes.data.url
    }
    if (!url) {
      ElMessage.warning('请上传收款码图片')
      return
    }
    const res = await request.put('/api/volunteer/payment-qrcode', {
      qrcode: url,
      qrcodeType: qrcodeType.value
    })
    if (res.code === 200) {
      ElMessage.success('收款码已保存')
      showQrcode.value = false
    } else {
      ElMessage.error(res.msg || '保存失败')
    }
  } catch {
    ElMessage.error('保存失败')
  } finally {
    qrcodeLoading.value = false
  }
}
</script>

<style scoped>
.profile-body { padding:0 4px; }
.profile-header { text-align:center; padding:8px 0; }
.profile-header h3 { margin:8px 0 4px; font-size:16px; }
.avatar-upload { cursor:pointer; }
.avatar-actions { display:flex; justify-content:center; gap:8px; margin-top:8px; }
.profile-phone { font-size:13px; color:#909399; margin:0 0 8px; }
.menu-item { display:flex; align-items:center; gap:8px; padding:10px 0; cursor:pointer; border-bottom:1px solid #f0f0f0; font-size:14px; transition:color .2s; }
.menu-item:hover { color:#21ADB3; }
.menu-item:last-child { border-bottom:none; }
.menu-item.logout { color:#f56c6c; }
.menu-item.logout:hover { color:#e03030; }
.menu-item .el-icon:last-child { margin-left:auto; color:#c0c4cc; }

/* 密码弹窗 */
.pwd-dialog { text-align:center; padding:8px 12px 4px; }
.pwd-icon-wrap {
  width:64px; height:64px; border-radius:50%;
  background:linear-gradient(135deg,#E9F7F7,#BCE6E8);
  display:flex; align-items:center; justify-content:center;
  margin:0 auto 12px;
}
.pwd-icon-wrap .el-icon { color:#21ADB3; }
.pwd-title { margin:0 0 4px; font-size:18px; font-weight:600; color:#303133; }
.pwd-desc { margin:0 0 20px; font-size:13px; color:#909399; }
.pwd-form { text-align:left; }
.pwd-form :deep(.el-input__wrapper) {
  border-radius:8px; padding:4px 12px;
}
.pwd-form :deep(.el-input__inner) { height:38px; }
.pwd-actions { display:flex; justify-content:center; gap:12px; margin-top:20px; }
.qrcode-upload {
  width:100%; height:200px; border:1px dashed #dcdfe6; border-radius:8px;
  display:flex; align-items:center; justify-content:center; overflow:hidden;
  cursor:pointer; background:#fafafa;
}
.qrcode-img { max-width:100%; max-height:100%; object-fit:contain; }
.qrcode-placeholder { display:flex; flex-direction:column; align-items:center; gap:6px; color:#c0c4cc; font-size:13px; }
</style>
