<template>
  <div class="layout-container">
    <header class="layout-header">
      <div class="header-left">
        <span class="header-title">智慧养老社区{{ communityName ? ' · ' + communityName : '' }}</span>
        <span class="header-location" v-if="locationName">{{ locationName }}</span>
      </div>
      <div class="header-right">
        <!-- <el-tooltip content="公告通知" placement="bottom">
          <el-badge :value="unreadAnnounceCount" :hidden="unreadAnnounceCount===0" class="header-ann-badge">
            <el-icon :size="20" color="#606266" style="cursor:pointer" @click="goAnnouncements"><Message /></el-icon>
          </el-badge>
        </el-tooltip> -->
        <el-tooltip v-if="!isVolunteer" content="活动" placement="bottom">
          <el-icon :size="20" color="#606266" style="cursor:pointer" @click="goActivities"><Calendar /></el-icon>
        </el-tooltip>
        <el-dropdown trigger="click" @command="handleCommand">
          <span class="user-info">
            <el-avatar :size="32" :src="user?.avatar">{{ user?.realName?.charAt(0) || '用' }}</el-avatar>
            <span class="user-name">{{ user?.realName || '用户' }}</span>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人中心</el-dropdown-item>
              <el-dropdown-item v-if="isVolunteer" command="certification">实名认证</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </header>
    <main class="layout-content"><router-view /></main>
    <nav class="layout-bottom-nav">
      <div v-for="tab in tabs" :key="tab.label" class="nav-item" :class="{ active: tab.path && route.path.startsWith(tab.path) }" @click="switchTab(tab)">
        <el-badge v-if="tab.label === '消息'" :value="unreadMsgCount" :hidden="unreadMsgCount===0" :offset="[6,2]" class="nav-msg-badge">
          <el-icon :size="22"><component :is="tab.icon" /></el-icon>
        </el-badge>
        <el-icon v-else :size="22"><component :is="tab.icon" /></el-icon>
        <span class="nav-label">{{ tab.label }}</span>
      </div>
    </nav>
    <ProfileDialog :visible="showProfile" @close="showProfile = false" />

    <!-- 实名认证弹窗 -->
    <el-dialog v-model="showCert" title="实名认证" width="420px" align-center :close-on-click-modal="false">
      <div v-if="certAuthStatus === 'APPROVED'" class="cert-status approved">✅ 已通过实名认证</div>
      <div v-else-if="certAuthStatus === 'REJECTED'" class="cert-status rejected">❌ 认证已驳回，请重新提交</div>
      <div v-else-if="certAuthStatus === 'PENDING'" class="cert-status pending">⏳ 认证资料已提交，等待社区审核</div>
      <div v-else class="cert-status unverified">📝 请填写实名认证信息提交审核</div>

      <el-form ref="certRef" :model="certForm" :rules="certRules" label-width="100px" size="small">
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="certForm.realName" placeholder="真实姓名" :disabled="certAuthStatus === 'APPROVED'" />
        </el-form-item>
        <el-form-item label="身份证号" prop="idCard">
          <el-input v-model="certForm.idCard" placeholder="18位身份证号" maxlength="18" :disabled="certAuthStatus === 'APPROVED'" />
        </el-form-item>
        <el-form-item label="性别" prop="gender">
          <el-radio-group v-model="certForm.gender" :disabled="certAuthStatus === 'APPROVED'">
            <el-radio :value="1">男</el-radio>
            <el-radio :value="2">女</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="出生日期" prop="birthday">
          <el-date-picker v-model="certForm.birthday" type="date" placeholder="选择日期" value-format="YYYY-MM-DD" style="width:100%" :disabled="certAuthStatus === 'APPROVED'" />
        </el-form-item>
        <el-form-item label="紧急联系人">
          <el-input v-model="certForm.emergencyContact" placeholder="联系人姓名" />
        </el-form-item>
        <el-form-item label="联系人电话">
          <el-input v-model="certForm.emergencyPhone" placeholder="联系人电话" maxlength="11" />
        </el-form-item>
        <el-form-item label="技能标签">
          <el-input v-model="certForm.skillTags" placeholder="如:医疗护理,心理辅导,清洁" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="showCert=false">关闭</el-button>
        <el-button v-if="certAuthStatus !== 'APPROVED'" size="small" type="primary" :loading="certLoading" @click="submitCert">{{ certAuthStatus === 'PENDING' ? '重新提交' : '提交审核' }}</el-button>
        <el-button v-if="certAuthStatus === 'APPROVED' && certChanged" size="small" type="primary" :loading="certLoading" @click="submitCertUpdate">修改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { HomeFilled, FirstAidKit, Document, List, Message, UserFilled, WarningFilled, Clock, Aim, Calendar } from '@element-plus/icons-vue'
import { removeToken, removeUser, getUser, setUser } from '@/utils/auth'
import request from '@/utils/request'
import wsClient from '@/utils/websocket'
import { showSosAlert } from '@/utils/sos'
import ProfileDialog from '@/views/common/Profile.vue'

const router = useRouter()
const route = useRoute()
const user = ref(getUser())
const showProfile = ref(false)
const showCert = ref(false)
const communityName = ref('')
const locationName = ref('')
const isVolunteer = computed(() => (user.value?.roles || []).includes('VOLUNTEER'))
const unreadMsgCount = ref(0)
const unreadAnnounceCount = ref(0)

// 跳转到公告列表
function goAnnouncements() {
  const roles = user.value?.roles || []
  if (roles.includes('ELDER')) router.push('/elder/announcements')
  else if (roles.includes('FAMILY')) router.push('/family/announcements')
  else if (roles.includes('VOLUNTEER')) router.push('/volunteer/announcements')
}
// 跳转到活动列表
function goActivities() {
  const roles = user.value?.roles || []
  if (roles.includes('ELDER')) router.push('/elder/activities')
  // 家属和志愿者暂无活动列表页面
}

// 轮询未读消息数 + 未读公告数
let unreadTimer = null
async function fetchUnreadCounts() {
  try {
    const chatRes = await request.get('/api/common/chat/unread-count')
    if (chatRes.code === 200) unreadMsgCount.value = chatRes.data || 0
  } catch {}
  try {
    const annRes = await request.get('/api/common/announcements/unread-count')
    if (annRes.code === 200) unreadAnnounceCount.value = annRes.data || 0
  } catch {}
}
function refreshUser() {
  user.value = getUser()
}
// 长者 SOS 实时告警（家属端）：求助由社区端处理，家属只到首页看最近告警
function onSosAlert(data) {
  showSosAlert(data, () => {
    if ((user.value?.roles || []).includes('FAMILY')) router.push('/family/dashboard')
  })
}
onMounted(async () => {
  window.addEventListener('user-profile-updated', refreshUser)
  // fetchUnreadCounts()
  // unreadTimer = setInterval(fetchUnreadCounts, 10000)
  // window.addEventListener('announcement-read', fetchUnreadCounts)
  // 刷新用户信息（头像等）
  try {
    const res = await request.get('/api/common/auth/user-info')
    if (res.code === 200 && res.data) {
      user.value = res.data
      setUser(res.data)
    }
  } catch {}
  loadCommunity()
  // 全局连接 WebSocket，接收 SOS 等实时推送
  if (user.value?.id) {
    wsClient.connect(user.value.id)
    wsClient.on('SOS', onSosAlert)
  }
})
onUnmounted(() => {
  if (unreadTimer) clearInterval(unreadTimer)
  // window.removeEventListener('announcement-read', fetchUnreadCounts)
  window.removeEventListener('user-profile-updated', refreshUser)
  wsClient.off('SOS', onSosAlert)
})

// 加载社区名称和省市区位置
async function loadCommunity() {
  const uid = user.value?.communityId
  if (uid) {
    const res = await request.get('/api/common/region/community/all')
    if (res.code === 200) {
      const c = (res.data || []).find(c => c.id === uid)
      if (c) {
        communityName.value = c.communityName
        // 查询区域路径
        if (c.regionId) {
          const regionRes = await request.get('/api/common/region/all')
          if (regionRes.code === 200) {
            const all = regionRes.data || []
            const byId = {}
            all.forEach(r => { byId[r.id] = r })
            const dist = byId[c.regionId]
            if (dist) {
              const city = byId[dist.parentId]
              const province = city ? byId[city.parentId] : null
              locationName.value = [province?.regionName, city?.regionName, dist.regionName].filter(Boolean).join(' ')
            }
          }
        }
      }
    }
  }
}

const roleTabsMap = {
  ELDER: [
    { label: '首页', path: '/elder/dashboard', icon: HomeFilled },
    { label: '用药', path: '/elder/medication', icon: FirstAidKit },
    { label: '病历', path: '/elder/medical-records', icon: Document },
    { label: '任务', path: '/elder/tasks', icon: List },
    { label: '消息', path: '/elder/chat', icon: Message }
  ],
  FAMILY: [
    { label: '监护', path: '/family/dashboard', icon: HomeFilled },
    { label: '病历', path: '/family/medical-records', icon: Document },
    { label: '风险', path: '/family/risks', icon: WarningFilled },
    { label: '任务', path: '/family/tasks', icon: List },
    { label: '消息', path: '/family/chat', icon: Message }
  ],
  VOLUNTEER: [
    { label: '大厅', path: '/volunteer/task-hall', icon: Aim },
    { label: '任务', path: '/volunteer/my-tasks', icon: List },
    { label: '时长', path: '/volunteer/hours', icon: Clock },
    { label: '消息', path: '/volunteer/chat', icon: Message }
  ]
}

const tabs = computed(() => {
  const roles = user.value?.roles || []
  if (roles.includes('ELDER')) return roleTabsMap.ELDER
  if (roles.includes('FAMILY')) return roleTabsMap.FAMILY
  if (roles.includes('VOLUNTEER')) return roleTabsMap.VOLUNTEER
  return roleTabsMap.ELDER
})

const switchTab = (tab) => {
  if (!tab.path) {
    if (tab.label === '我的') showProfile.value = true
    return
  }
  if (route.path !== tab.path) router.push(tab.path)
}

const handleCommand = (cmd) => {
  if (cmd === 'profile') showProfile.value = true
  else if (cmd === 'certification') showCert.value = true
  else if (cmd === 'logout') {
    ElMessageBox.confirm('确定退出？','提示',{confirmButtonText:'确定',cancelButtonText:'取消',type:'warning'})
      .then(() => { wsClient.disconnect(); removeToken(); removeUser(); router.push('/login'); ElMessage.success('已退出') })
      .catch(() => {})
  }
}

// 实名认证
const certRef = ref(null)
const certLoading = ref(false)
const certAuthStatus = ref('')
const certForm = reactive({
  realName: '', idCard: '', gender: 1, birthday: null,
  emergencyContact: '', emergencyPhone: '', skillTags: ''
})
const certRules = {
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  idCard: [{ required: true, message: '请输入身份证号', trigger: 'blur' }, { min: 18, max: 18, message: '身份证号必须为18位', trigger: 'blur' }],
  gender: [{ required: true, message: '请选择性别', trigger: 'change' }],
  birthday: [{ required: true, message: '请选择出生日期', trigger: 'change' }],
}

// 记录已通过认证时加载的原始值
const certOrigin = reactive({ emergencyContact: '', emergencyPhone: '', skillTags: '' })
const certChanged = computed(() => {
  return certForm.emergencyContact !== certOrigin.emergencyContact
      || certForm.emergencyPhone !== certOrigin.emergencyPhone
      || certForm.skillTags !== certOrigin.skillTags
})

// 打开认证时加载已有数据
watch(showCert, async (val) => {
  if (val) {
    const res = await request.get('/api/volunteer/certification')
    if (res.code === 200 && res.data) {
      certAuthStatus.value = res.data.authStatus || ''
      Object.assign(certForm, res.data)
      // 记录原始值
      Object.assign(certOrigin, {
        emergencyContact: certForm.emergencyContact || '',
        emergencyPhone: certForm.emergencyPhone || '',
        skillTags: certForm.skillTags || ''
      })
    }
  }
})

async function submitCert() {
  if (!(await certRef.value?.validate().catch(() => false))) return
  certLoading.value = true
  try {
    const res = await request.put('/api/volunteer/certification', certForm)
    if (res.code === 200) {
      ElMessage.success('认证信息已保存')
      showCert.value = false
    } else ElMessage.error(res.msg || '保存失败')
  } catch (e) { ElMessage.error(e.message) }
  finally { certLoading.value = false }
}

async function submitCertUpdate() {
  certLoading.value = true
  try {
    const res = await request.put('/api/volunteer/certification', {
      emergencyContact: certForm.emergencyContact,
      emergencyPhone: certForm.emergencyPhone,
      skillTags: certForm.skillTags
    })
    if (res.code === 200) {
      ElMessage.success('信息已修改')
      showCert.value = false
    } else ElMessage.error(res.msg || '修改失败')
  } catch (e) { ElMessage.error(e.message) }
  finally { certLoading.value = false }
}
</script>

<style scoped>
.layout-container { display:flex; flex-direction:column; height:100vh; }
.layout-header { display:flex; align-items:center; justify-content:space-between; height:50px; padding:0 16px; border-bottom:1px solid #ebeef5; flex-shrink:0; z-index:100; }
.header-title { font-size:16px; font-weight:700; color:#21ADB3; }
.header-left { display:flex; align-items:center; gap:8px; flex:1; min-width:0; }
.header-ann-badge { display:inline-flex; position:relative; }
.header-ann-badge .el-badge__content { z-index:10; }
.header-location { font-size:11px; color:#909399; margin-left:6px; max-width:160px; overflow:hidden; text-overflow:ellipsis; white-space:nowrap; }
.header-right { display:flex; align-items:center; gap:12px; }
.user-info { display:flex; align-items:center; gap:8px; cursor:pointer; }
.user-name { font-size:14px; color:#606266; }
.layout-content { flex:1; overflow-y:auto; padding-bottom:60px; }
.layout-bottom-nav { position:fixed; bottom:0; left:0; right:0; display:flex; align-items:center; justify-content:space-around; height:56px; background:#fff; border-top:1px solid #eee; z-index:100; padding-bottom:env(safe-area-inset-bottom,0); }
.nav-item { display:flex; flex-direction:column; align-items:center; justify-content:center; flex:1; height:100%; cursor:pointer; color:#909399; user-select:none; position:relative; }
.nav-item.active { color:#21ADB3; }
.nav-msg-badge .el-badge__content { z-index:1; }
.cert-status { text-align:center; padding:8px 0 12px; font-size:14px; font-weight:500; }
.cert-status.approved { color:#67c23a; }
.cert-status.rejected { color:#f56c6c; }
.cert-status.pending { color:#e6a23c; }
.cert-status.unverified { color:#909399; }
.nav-label { font-size:11px; line-height:1; }
</style>
