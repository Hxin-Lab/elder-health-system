<template>
  <div class="layout-container">
    <header class="layout-header">
      <div class="header-left">
        <el-icon :size="22" color="#21ADB3">
          <HomeFilled />
        </el-icon>
        <span class="header-title">智慧养老社区{{ communityName ? ' · ' + communityName : '' }}</span>
        <span class="header-location" v-if="locationName">{{ locationName }}</span>
      </div>
      <div class="header-right">
        <el-dropdown trigger="click" @command="handleCommand">
          <span class="user-info">
            <el-avatar :size="32" :src="user?.avatar">{{ user?.realName?.charAt(0) || '管' }}</el-avatar>
            <span class="user-name">{{ user?.realName || '管理员' }}</span>
            <el-icon>
              <ArrowDown />
            </el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人中心</el-dropdown-item>
              <el-dropdown-item v-if="!isSuperAdmin" command="settings">社区设置</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </header>
    <div class="layout-body">
      <aside class="layout-sidebar" :class="{ collapsed }">
        <el-menu :default-active="route.path" :collapse="collapsed" :router="true" class="sidebar-menu"
          background-color="#fff" text-color="#606266" active-text-color="#21ADB3">
          <el-menu-item v-if="!isSuperAdmin" index="/community/dashboard"><el-icon>
              <HomeFilled />
            </el-icon><template #title>首页</template></el-menu-item>
          <el-menu-item index="/community/elders"><template #title><el-icon>
                <UserFilled />
              </el-icon><span>长者管理</span></template></el-menu-item>
          <el-sub-menu v-if="!isSuperAdmin" index="family"><template #title><el-icon>
                <Link />
              </el-icon><span>家属管理</span></template><el-menu-item
              index="/community/families">家属列表</el-menu-item><el-menu-item
              index="/community/families/review">绑定审核</el-menu-item></el-sub-menu>
          <el-menu-item v-if="!isSuperAdmin" index="/community/volunteers"><template #title><el-icon>
                <User />
              </el-icon><span>志愿者管理</span></template></el-menu-item>
          <el-menu-item v-if="!isSuperAdmin" index="/community/announcements"><template #title><el-icon>
                <WarningFilled />
              </el-icon><span>公告管理</span></template></el-menu-item>
          <el-menu-item v-if="!isSuperAdmin" index="/community/activities"><template #title><el-icon>
                <Calendar />
              </el-icon><span>活动管理</span></template></el-menu-item>
          <el-menu-item v-if="!isSuperAdmin" index="/community/tasks"><template #title><el-icon>
                <List />
              </el-icon><span>任务管理</span></template></el-menu-item>
          <el-menu-item v-if="!isSuperAdmin" index="/community/sos"><el-icon>
              <WarningFilled />
            </el-icon><template #title>SOS求助</template></el-menu-item>
          <el-menu-item v-if="!isSuperAdmin" index="/community/chat">
            <el-icon>
              <ChatDotSquare />
            </el-icon>
            <template #title>
              <span class="menu-chat-title">
                <span>社区聊天</span>
                <sup v-if="unreadMsgCount > 0" class="menu-chat-badge">{{ unreadMsgCount > 99 ? '99+' : unreadMsgCount
                }}</sup>
              </span>
            </template>
          </el-menu-item>
          <el-menu-item v-if="!isSuperAdmin" index="/community/settings"><el-icon>
              <Setting />
            </el-icon><template #title>社区设置</template></el-menu-item>
          <el-sub-menu v-if="isSuperAdmin" index="super-admin"><template #title><el-icon>
                <OfficeBuilding />
              </el-icon><span>社区管理</span></template>
            <el-menu-item index="/community/community-manage">社区列表</el-menu-item>
            <el-menu-item index="/community/community-manage/admins">管理员管理</el-menu-item>
          </el-sub-menu>
        </el-menu>
        <div class="collapse-btn" @click="collapsed = !collapsed">
          <el-icon>
            <Fold v-if="!collapsed" />
            <Expand v-else />
          </el-icon>
        </div>
      </aside>
      <main class="layout-content"><router-view /></main>
    </div>
    <ProfileDialog :visible="showProfile" @close="showProfile = false" />
    <el-dialog
      v-model="sosVisible"
      width="560px"
      :show-close="false"
      :close-on-click-modal="false"
      :close-on-press-escape="false"
      align-center
      append-to-body
      class="sos-warning-dialog"
    >
      <div class="sos-card" v-for="rec in sosNewRecords" :key="rec.sos_id">
        <div class="sos-banner">SOS</div>
        <div class="sos-main">
          <div class="sos-info">
            <div class="sos-name">{{ rec.name || '长者' }}</div>
            <div class="sos-row">
              <span class="sos-txt">电话：{{ rec.phone || '-' }}</span>
              <button v-if="rec.phone" class="sos-dial" @click="dial(rec.phone)">拨号</button>
            </div>
            <div class="sos-row">
              <span class="sos-txt">亲属：{{ rec.emergency_contact || '-' }}</span>
            </div>
            <div class="sos-row">
              <span class="sos-txt">亲属联系电话：{{ rec.emergency_phone || '-' }}</span>
              <button v-if="rec.emergency_phone" class="sos-dial" @click="dial(rec.emergency_phone)">拨号</button>
            </div>
          </div>
          <div class="sos-actions">
            <button class="sos-btn sos-btn-done" @click="goSosList">已处理</button>
            <button class="sos-btn sos-btn-jump" @click="goElderDetail(rec.elder_id)">跳转</button>
          </div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { removeToken, removeUser, getUser, setUser } from '@/utils/auth'
import request from '@/utils/request'
import wsClient from '@/utils/websocket'
import { showSosAlert } from '@/utils/sos'
import ProfileDialog from '@/views/common/Profile.vue'

const router = useRouter()
const route = useRoute()
const user = ref(getUser())
const collapsed = ref(false)
const unreadMsgCount = ref(0)
const showProfile = ref(false)
const locationName = ref('')
const communityName = ref('')
const sosVisible = ref(false)
const sosNewRecords = ref([])

const isSuperAdmin = computed(() => {
  const roles = user.value?.roles || []
  return roles.includes('SUPER_ADMIN')
})

// 加载社区信息
async function loadCommunity() {
  const uid = user.value?.communityId
  if (!uid) return
  const res = await request.get('/api/common/region/community/all')
  if (res.code === 200) {
    const c = (res.data || []).find(c => c.id === uid)
    if (c) {
      communityName.value = c.communityName
      if (c.regionId) {
        const regionRes = await request.get('/api/common/region/all')
        if (regionRes.code === 200) {
          const all = regionRes.data || [], byId = {}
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

// 轮询未读消息数
let unreadTimer = null
async function fetchUnreadCount() {
  try {
    const res = await request.get('/api/common/chat/unread-count')
    if (res.code === 200) unreadMsgCount.value = res.data || 0
  } catch { }
}
function refreshUser() {
  user.value = getUser()
}
// 长者 SOS 实时告警
function onSosAlert(data) {
  showSosAlert(data, () => router.push('/community/sos'))
}

// 轮询未处理 SOS，有待处理的就弹窗提醒（同一批记录只弹一次）
let unPendingSOSCountTimer = null
const shownSosIds = new Set()
const fetchUnPengdingSOS = async () => {
  try {
    const res = await request.get('/api/community/sos/unPendingSOS')
    const records = Array.isArray(res.data) ? res.data : []
    if (records.length === 0) {
      if (sosVisible.value) sosVisible.value = false
      return
    }
    if (records.some(r => !shownSosIds.has(r.sos_id))) {
      records.forEach(r => shownSosIds.add(r.sos_id))
      sosNewRecords.value = records
      sosVisible.value = true
    }
  } catch (e) { }
}

// 拨号
function dial(phone) {
  if (!phone) return
  window.location.href = `tel:${phone}`
}

// 已处理 → SOS 求助列表页
function goSosList() {
  sosVisible.value = false
  router.push('/community/sos')
}

// 跳转 → 长者管理里对应长者的详情页
function goElderDetail(elderId) {
  sosVisible.value = false
  if (elderId) router.push(`/community/elders/${elderId}`)
}

onMounted(async () => {
  window.addEventListener('user-profile-updated', refreshUser)
  fetchUnreadCount()
  unreadTimer = setInterval(fetchUnreadCount, 10000)
  fetchUnPengdingSOS()
  unPendingSOSCountTimer = setInterval(fetchUnPengdingSOS, 5 * 1000)
  try {
    const res = await request.get('/api/common/auth/user-info')
    if (res.code === 200 && res.data) {
      user.value = res.data
      setUser(res.data)
    }
  } catch { }
  loadCommunity()
  // 全局连接 WebSocket，接收 SOS 等实时推送
  if (user.value?.id) {
    wsClient.connect(user.value.id)
    wsClient.on('SOS', onSosAlert)
  }
})
onUnmounted(() => {
  window.removeEventListener('user-profile-updated', refreshUser)
  if (unreadTimer) clearInterval(unreadTimer)
  if(unPendingSOSCountTimer) clearInterval(unPendingSOSCountTimer)
  wsClient.off('SOS', onSosAlert)
})

const handleCommand = (cmd) => {
  if (cmd === 'profile') showProfile.value = true
  else if (cmd === 'settings') router.push('/community/settings')
  else if (cmd === 'logout') {
    ElMessageBox.confirm('确定退出？', '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' })
      .then(() => { wsClient.disconnect(); removeToken(); removeUser(); router.push('/login'); ElMessage.success('已退出') })
      .catch(() => { })
  }
}
</script>

<style scoped>
.layout-container {
  display: flex;
  flex-direction: column;
  height: 100vh;
}

.layout-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 56px;
  padding: 0 20px;
  border-bottom: 1px solid #e4e7ed;
  flex-shrink: 0;
  z-index: 1000;
  box-shadow: 0 1px 4px rgba(0, 0, 0, .02);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.header-title {
  font-size: 18px;
  font-weight: 700;
  color: #303133;
}

.header-location {
  font-size: 12px;
  color: #909399;
  margin-left: 8px;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 20px;
}

.menu-chat-title {
  display: flex;
  align-items: center;
  flex: 1;
}

.menu-chat-badge {
  margin-left: auto;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 18px;
  min-width: 18px;
  padding: 0 6px;
  border-radius: 10px;
  background: #f56c6c;
  color: #fff;
  font-size: 12px;
  line-height: 1;
  vertical-align: middle;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 2px 8px;
  border-radius: 6px;
}

.user-info:hover {
  background: #f5f7fa;
}

.user-name {
  font-size: 14px;
  color: #606266;
}

.layout-body {
  display: flex;
  flex: 1;
  overflow: hidden;
}

.layout-sidebar {
  width: 220px;
  background: #fff;
  display: flex;
  flex-direction: column;
  transition: width .3s;
  flex-shrink: 0;
  overflow: hidden;
  border-right: 1px solid #e4e7ed;
}

.layout-sidebar.collapsed {
  width: 64px;
}

.sidebar-menu {
  flex: 1;
  overflow-y: auto;
  border-right: none;
  background: #fff !important;
}

.sidebar-menu:not(.el-menu--collapse) {
  width: 220px;
}

/* 子菜单*/
.sidebar-menu .el-menu-item {
  border-radius: 0 8px 8px 0;
  margin: 2px 8px 2px 0;
  background: #fff;
}

.sidebar-menu .el-menu-item.is-active {
  background: #D3EFF0 !important;
  color: #21ADB3 !important;
  font-weight: 600;
}

.sidebar-menu .el-menu-item:hover {
  background: #E9F7F7;
}

.sidebar-menu .el-sub-menu__title {
  background: #fff;
}

.sidebar-menu .el-sub-menu__title:hover {
  background: #E9F7F7;
}

.sidebar-menu .el-sub-menu .el-menu-item {
  padding-left: 56px !important;
}

.collapse-btn {
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #909399;
  cursor: pointer;
  border-top: 1px solid #e4e7ed;
}

.collapse-btn:hover {
  color: #21ADB3;
}

.layout-content {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  background: #f0f2f5;
}

</style>

<!-- SOS 求助弹窗挂载全局 -->
<style>
.sos-warning-dialog {
  border: 2px solid #fff; 
  border-radius: 8px;
  overflow: hidden;
  animation: sos-border-flash 1s infinite;
}

/* 边框闪烁 + 光晕呼吸 */
@keyframes sos-border-flash {
  0% {
    border-color: #fff;
    box-shadow: 0 0 6px rgba(230, 45, 51, 0.5);
  }

  50% {
    border-color: #ffe0e0;
    box-shadow: 0 0 20px 4px rgba(230, 45, 51, 0.9);
  }

  100% {
    border-color: #fff;
    box-shadow: 0 0 6px rgba(230, 45, 51, 0.5);
  }
}

.sos-warning-dialog .el-dialog__header,
.sos-warning-dialog .el-dialog__footer {
  display: none;
}

.sos-warning-dialog .el-dialog__body {
  padding: 0;
}

.sos-card + .sos-card {
  margin-top: 10px;
}

/* 顶部 SOS 横幅 */
.sos-banner {
  background: #e62d33;
  color: #fff;
  font-family: Arial, Helvetica, sans-serif;
  font-size: 46px;
  font-weight: 800;
  line-height: 1.25;
  letter-spacing: 16px;
  text-indent: 16px; 
  text-align: center;
  padding: 8px 0;
}

.sos-main {
  display: flex;
  gap: 14px;
  align-items: center;
  padding: 16px;
  background: #fdecec;
}

/* 长者与亲属信息 */
.sos-info {
  flex: 1;
  min-width: 0;
  padding: 14px 16px;
  background: #fff;
  border: 1px solid #e9aeb1;
  border-radius: 4px;
}

.sos-name {
  text-align: center;
  font-size: 17px;
  font-weight: 700;
  color: #303133;
  margin-bottom: 10px;
}

.sos-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
  font-size: 13px;
  color: #303133;
}

.sos-row::before {
  content: '';
  flex-shrink: 0;
  width: 5px;
  height: 5px;
  border: 1px solid #a8abb2;
  border-radius: 50%;
}

.sos-txt {
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.sos-dial {
  flex-shrink: 0;
  margin-left: auto;
  height: 22px;
  padding: 0 10px;
  font-family: inherit;
  font-size: 12px;
  line-height: 20px;
  color: #e62d33;
  background: #fff;
  border: 1px solid #f0a6a9;
  border-radius: 11px;
  cursor: pointer;
}

.sos-dial:hover {
  background: #fdecec;
}

/* 右侧按钮列 */
.sos-actions {
  flex-shrink: 0;
  width: 104px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.sos-btn {
  width: 100%;
  height: 32px;
  font-family: inherit;
  font-size: 13px;
  border-radius: 4px;
  cursor: pointer;
}

.sos-btn-done {
  color: #c0392b;
  background: #fbdcdc;
  border: 1px solid #e9aeb1;
}

.sos-btn-done:hover {
  background: #f7cfcf;
}

.sos-btn-jump {
  color: #fff;
  background: #2f9bee;
  border: none;
  padding-right: 16px;
  clip-path: polygon(0 0, 84% 0, 100% 50%, 84% 100%, 0 100%);
}

.sos-btn-jump:hover {
  background: #1f8ade;
}
</style>
