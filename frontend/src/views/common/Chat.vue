<template>
  <div class="chat-page">
    <div class="chat-sidebar">
      <div class="sidebar-header">
        <h3>消息</h3>
        <el-badge :value="totalUnread" :hidden="!totalUnread" />
      </div>
      <div class="contact-tabs">
        <span :class="['tab', { active: contactTab === 'all' }]" @click="contactTab = 'all'">全部消息</span>
        <span :class="['tab', { active: contactTab === 'contacts' }]" @click="contactTab = 'contacts'">通讯录</span>
        <!-- <span :class="['tab', { active: contactTab === 'chat' }]" @click="contactTab = 'chat'">消息</span> -->
      </div>
      <div class="contact-list">
        <!-- 通讯录模式 -->
        <template v-if="contactTab === 'contacts'">
          <div v-for="c in contacts" :key="c.userId" class="contact-item" :class="{ active: currentContact?.contactId === c.userId }" @click="selectContact(c)">
            <el-avatar :size="40">{{ c.realName?.charAt(0) }}</el-avatar>
            <div class="contact-info">
              <div class="contact-name">
                {{ c.realName }}
                <el-tag size="small" :type="roleTagType(c.role)" class="role-tag">{{ c.role }}</el-tag>
              </div>
              <div class="last-msg">在线</div>
            </div>
          </div>
          <el-empty v-if="!contacts.length" description="暂无联系人" />
        </template>
        <!-- 消息模式
        <template v-if="contactTab === 'chat'">
          <div v-for="c in conversations" :key="c.otherUserId" class="contact-item" :class="{ active: currentContact?.contactId === c.otherUserId }" @click="selectContact(c)">
            <el-avatar :size="40">{{ c.contactName?.charAt(0) }}</el-avatar>
            <div class="contact-info">
              <div class="contact-name">
                {{ c.contactName }}
                <el-tag size="small" :type="roleTagType(c.contactRole)" class="role-tag">{{ c.contactRole }}</el-tag>
              </div>
              <div class="last-msg">{{ c.lastMessage || '暂无消息' }}</div>
            </div>
            <el-badge :value="c.unreadCount" :hidden="!c.unreadCount" />
          </div>
          <el-empty v-if="!conversations.length" description="暂无消息" />
        </template> -->
        <!-- 全部模式（通讯录+有消息的） -->
        <template v-if="contactTab === 'all'">
          <div v-for="c in allContacts" :key="c.userId" class="contact-item" :class="{ active: currentContact?.contactId === c.userId }" @click="selectContact(c)">
            <el-avatar :size="40">{{ c.realName?.charAt(0) }}</el-avatar>
            <div class="contact-info">
              <div class="contact-name">
                {{ c.realName }}
                <el-tag size="small" :type="roleTagType(c.role)" class="role-tag">{{ c.role }}</el-tag>
              </div>
              <div class="last-msg">{{ c.lastMessage || '暂无消息' }}</div>
            </div>
            <el-badge :value="c.unreadCount" :hidden="!c.unreadCount" />
          </div>
          <el-empty v-if="!allContacts.length" description="暂无联系人" />
        </template>
      </div>
    </div>
    <div class="chat-main" v-if="currentContact">
      <ChatBox
        :contact-name="currentContact.contactName || currentContact.realName"
        :contact-id="currentContact.contactId || currentContact.userId"
        :current-user-id="userId"
        :messages="messages"
        @send="handleSend"
        @close="currentContact = null"
      />
    </div>
    <div class="chat-empty" v-else>
      <el-empty description="选择一个联系人开始聊天" />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import request from '@/utils/request'
import { getUser } from '@/utils/auth'
import wsClient from '@/utils/websocket'
import ChatBox from '@/components/ChatBox.vue'

const user = getUser()
const userId = user?.id
const contactTab = ref('all')
const conversations = ref([])
const contacts = ref([])
const currentContact = ref(null)
const messages = ref([])
const totalUnread = ref(0)

// 合并通讯录和消息列表
const allContacts = computed(() => {
  // 通讯录 + 有消息但不在通讯录中的会话
  const convMap = new Map()
  conversations.value.forEach(c => convMap.set(c.otherUserId, c))
  const seen = new Set()
  const merged = contacts.value.map(c => {
    seen.add(c.userId)
    const conv = convMap.get(c.userId)
    return {
      ...c,
      lastMessage: conv?.lastMessage || '',
      unreadCount: conv?.unreadCount || 0,
      contactId: c.userId,
    }
  })
  // 加入只在会话中但不在通讯录的联系人
  conversations.value.forEach(c => {
    if (!seen.has(c.otherUserId)) {
      merged.push({
        userId: c.otherUserId,
        realName: c.contactName,
        role: c.contactRole,
        lastMessage: c.lastMessage,
        unreadCount: c.unreadCount,
        contactId: c.otherUserId,
      })
    }
  })
  return merged
})

function roleTagType(role) {
  if (!role) return 'info'
  if (role.includes('管理员')) return 'danger'
  if (role === '志愿者') return 'success'
  if (role === '长者') return 'primary'
  if (role === '家属') return 'warning'
  return 'info'
}

async function loadContacts() {
  const res = await request.get('/api/common/chat/contacts')
  if (res.code === 200) contacts.value = res.data || []
}

async function loadConversations() {
  const res = await request.get('/api/common/chat/conversations')
  if (res.code === 200) conversations.value = res.data || []
}

async function loadHistory(contactId) {
  const res = await request.get('/api/common/chat/history', { params: { userId: contactId, page: 1, pageSize: 50 } })
  if (res.code === 200) {
    messages.value = (res.data?.records || []).slice().reverse()
  }
}

async function loadUnreadCount() {
  const res = await request.get('/api/common/chat/unread-count')
  if (res.code === 200) totalUnread.value = res.data || 0
}

async function selectContact(c) {
  const contactId = c.contactId || c.userId || c.otherUserId
  currentContact.value = {
    contactId,
    contactName: c.contactName || c.realName,
  }
  // 标记消息已读
  try {
    await request.put(`/api/common/chat/read-all/${contactId}`)
  } catch {}
  // 刷新未读数和会话列表
  await Promise.all([loadHistory(contactId), loadUnreadCount(), loadConversations()])
}

function handleSend({ receiverId, content }) {
  wsClient.sendMessage(receiverId, content)
  messages.value.push({ id: Date.now(), senderId: userId, content, createdAt: new Date().toISOString() })
  // 发送后更新未读数
  loadUnreadCount()
}

// 播放消息提示音
function playMessageSound() {
  try {
    const ctx = new (window.AudioContext || window.webkitAudioContext)()
    const playTone = (freq, startTime, duration) => {
      const osc = ctx.createOscillator()
      const gain = ctx.createGain()
      osc.type = 'sine'
      osc.frequency.value = freq
      gain.gain.setValueAtTime(0.3, startTime)
      gain.gain.exponentialRampToValueAtTime(0.01, startTime + duration)
      osc.connect(gain)
      gain.connect(ctx.destination)
      osc.start(startTime)
      osc.stop(startTime + duration)
    }
    const now = ctx.currentTime
    playTone(800, now, 0.15)
    playTone(1000, now + 0.18, 0.15)
    
    setTimeout(() => ctx.close(), 500)
  } catch {}
}

function onMessage(data) {
  // 统一 WebSocket 消息格式（fromUserId → senderId, createTime → createdAt）
  const msg = {
    id: data.id,
    senderId: data.fromUserId || data.senderId,
    content: data.content,
    msgType: data.msgType || 'TEXT',
    createdAt: data.createTime || data.createdAt,
  }
  // 非本人消息播放提示音
  if (msg.senderId !== userId) {
    playMessageSound()
  }
  if (currentContact.value && msg.senderId === currentContact.value.contactId) {
    messages.value.push(msg)
  }
  loadConversations()
  loadUnreadCount()
}

onMounted(async () => {
  await Promise.all([loadContacts(), loadConversations(), loadUnreadCount()])
  if (userId) {
    wsClient.connect(userId)
    wsClient.on('MESSAGE', onMessage)
  }
})
onUnmounted(() => wsClient.off('MESSAGE', onMessage))
</script>

<style scoped>
.chat-page { display:flex; height:100%; }
.chat-sidebar { width:300px; border-right:1px solid #e4e7ed; display:flex; flex-direction:column; }
.sidebar-header { padding:16px; border-bottom:1px solid #e4e7ed; display:flex; align-items:center; justify-content:left; gap: 5px; }
.sidebar-header h3 { margin:0; font-size:16px; }
.contact-tabs { display:flex; border-bottom:1px solid #e4e7ed; }
.contact-tabs .tab { flex:1; text-align:center; padding:10px 0; font-size:13px; color:#909399; cursor:pointer; transition:all .2s; }
.contact-tabs .tab:hover { color:#21ADB3; }
.contact-tabs .tab.active { color:#21ADB3; font-weight:600; border-bottom:2px solid #21ADB3; }
.contact-list { flex:1; overflow-y:auto; }
.contact-item { display:flex; align-items:center; gap:12px; padding:12px 16px; cursor:pointer; transition:background .2s; }
.contact-item:hover, .contact-item.active { background:#E9F7F7; }
.contact-info { flex:1; min-width:0; }
.contact-name { font-size:14px; font-weight:500; color:#303133; display:flex; align-items:center; gap:6px; }
.role-tag { flex-shrink:0; }
.last-msg { font-size:12px; color:#909399; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.chat-main { flex:1; display:flex; flex-direction:column; }
.chat-empty { flex:1; display:flex; align-items:center; justify-content:center; }
</style>
