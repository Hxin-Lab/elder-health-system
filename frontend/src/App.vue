<template>
  <router-view />
</template>

<script setup>
import { onMounted, onUnmounted } from 'vue'
import { isAuthenticated, removeToken, removeUser } from '@/utils/auth'
import request from '@/utils/request'

let statusTimer = null

// 定时检查账号状态（非超级管理员每30分钟检查一次）
async function checkAccountStatus() {
  if (!isAuthenticated()) return
  try {
    const userInfo = JSON.parse(localStorage.getItem('elder_health_user') || '{}')
    const roles = userInfo?.roles || []
    // 超级管理员不做检查
    if (roles.includes('SUPER_ADMIN')) return

    const res = await request.get('/api/common/auth/user-info')
    if (res.code === 200 && res.data) {
      // status=0表示已禁用，status=1表示正常
      if (res.data.status === 0) {
        removeToken()
        removeUser()
        window.location.href = '/login'
      }
    }
  } catch {}
}

onMounted(() => {
  statusTimer = setInterval(checkAccountStatus, 30 * 60 * 1000)
  checkAccountStatus()
})

onUnmounted(() => {
  if (statusTimer) clearInterval(statusTimer)
})
</script>
