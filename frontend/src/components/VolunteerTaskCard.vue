<template>
  <el-card class="task-card" shadow="hover" @click="$emit('click')">
    <div class="task-header">
      <h3 class="task-title">{{ task.title }}</h3>
      <slot name="tags" />
    </div>
    <div class="task-body">
      <p class="task-desc">{{ task.description }}</p>
      <div class="task-info">
        <div class="task-info-item">
          <el-icon><List /></el-icon>
          <span>{{ serviceTypeLabel(task.serviceType) }}</span>
        </div>
        <div v-if="task.taskType === 'PAID'" class="task-info-item">
          <el-icon><Money /></el-icon>
          <span class="task-fee">服务费用：{{ task.fee ?? 0 }} 元</span>
        </div>
        <div class="task-info-item">
          <el-icon><Clock /></el-icon>
          <span>{{ formatDateTime(task.requiredStart) }}</span>
        </div>
        <div class="task-info-item">
          <el-icon><Location /></el-icon>
          <span class="task-location">{{ task.location || '待定' }}</span>
        </div>
        <div v-if="task.elderName" class="task-info-item">
          <el-icon><User /></el-icon>
          <span>服务对象：{{ task.elderName }}</span>
        </div>
        <div v-if="task.volunteerName" class="task-info-item">
          <el-icon><UserFilled /></el-icon>
          <span>志愿者：{{ task.volunteerName }}</span>
        </div>
      </div>
    </div>
    <div class="task-footer">
      <slot name="footer" />
    </div>
  </el-card>
</template>

<script setup>
import { formatDateTime } from '@/utils/date'
import { serviceTypeLabel } from '@/utils/serviceType'

defineProps({ task: { type: Object, required: true } })
defineEmits(['click'])
</script>

<style scoped src="../styles/volunteer-task-card.css"></style>
