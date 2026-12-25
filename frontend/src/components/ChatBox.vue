<template>
  <div class="chat-box">
    <div class="chat-header">
      <span>{{ contactName || '聊天' }}</span>
      <el-button size="small" text @click="$emit('close')">✕</el-button>
    </div>
    <div class="chat-messages" ref="messagesRef">
      <div
        v-for="msg in messages"
        :key="msg.id"
        :class="['message', msg.senderId === currentUserId ? 'mine' : 'other']"
      >
        <div class="message-content">{{ msg.content }}</div>
        <div class="message-time">{{ formatTime(msg.createdAt) }}</div>
      </div>
      <div v-if="!messages.length" class="empty-msg">暂无消息</div>
    </div>
    <div class="chat-input">
      <el-input
        v-model="inputText"
        placeholder="输入消息..."
        size="large"
        @keyup.enter="send"
        class="chat-input-field"
      />
      <el-button @click="send" type="primary" size="large">发送</el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, nextTick, watch } from 'vue'
import { formatDateTime } from '../utils/format'

const props = defineProps({
  contactName: String,
  contactId: Number,
  currentUserId: Number,
  messages: { type: Array, default: () => [] }
})

const emit = defineEmits(['send', 'close'])
const inputText = ref('')
const messagesRef = ref(null)

function send() {
  if (!inputText.value.trim()) return
  emit('send', { receiverId: props.contactId, content: inputText.value.trim() })
  inputText.value = ''
}

function formatTime(time) {
  return formatDateTime(time)
}

watch(() => props.messages.length, async () => {
  await nextTick()
  if (messagesRef.value) {
    messagesRef.value.scrollTop = messagesRef.value.scrollHeight
  }
})
</script>

<style scoped>
.chat-box {
  display: flex; flex-direction: column; height: 100%; border: 1px solid #e4e7ed; border-radius: 8px; background: #fff;
}
.chat-header {
  display: flex; justify-content: space-between; align-items: center;
  padding: 12px 16px; border-bottom: 1px solid #e4e7ed; font-weight: 600;
}
.chat-messages {
  flex: 1; overflow-y: auto; padding: 16px; display: flex; flex-direction: column; gap: 12px;
}
.message { max-width: 80%; }
.message.mine { align-self: flex-end; }
.message.other { align-self: flex-start; }
.message-content {
  padding: 10px 14px; border-radius: 8px; font-size: 14px; line-height: 1.5;
  word-break: break-word;
}
.mine .message-content { background: #21ADB3; color: #fff; border-radius: 8px 0 8px 8px; }
.other .message-content { background: #f0f2f5; color: #303133; border-radius: 0 8px 8px 8px; }
.message-time { font-size: 11px; color: #c0c4cc; margin-top: 4px; text-align: right; }
.empty-msg { text-align: center; color: #c0c4cc; padding: 40px 0; }
.chat-input { border-top: 1px solid #e4e7ed; padding: 8px; display:flex; gap:8px; align-items:center; }
.chat-input-field { flex:1; }
</style>
