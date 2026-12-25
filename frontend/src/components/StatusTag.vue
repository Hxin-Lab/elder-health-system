<template>
  <el-tag v-if="status !== null && status !== undefined && status !== ''" :type="tagType" size="small" effect="plain">
    {{ label }}
  </el-tag>
  <span v-else class="no-status">-</span>
</template>

<script setup>
import { computed } from 'vue'
import { translateStatus, statusTagType } from '@/utils/status'

const props = defineProps({
  status: [String, Number],
  type: { type: String, default: '' },
  map: { type: Object, default: null }
})

const label = computed(() => {
  if (props.map) return props.map[props.status] || props.status
  return translateStatus(props.status)
})

const tagType = computed(() => {
  if (props.type) return props.type
  return statusTagType(props.status)
})
</script>

<style scoped>
.no-status { color: #c0c4cc; font-size: 12px; }
</style>
