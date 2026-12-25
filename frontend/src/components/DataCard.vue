<template>
  <div class="data-card" :class="[evaluationClass, size]" @click="$emit('click')" :style="customStyle">
    <div class="card-header">
      <span class="card-title">{{ title }}</span>
      <el-tag :type="evaluationTag" size="small" v-if="evaluation">{{ evaluation }}</el-tag>
    </div>
    <div class="card-value">
      <slot name="value">
        <span class="value">{{ value }}</span>
        <span class="unit">{{ unit }}</span>
      </slot>
    </div>
    <div class="card-actions" v-if="showActions">
      <slot name="actions">
        <el-button size="small" type="primary" plain @click.stop="$emit('record')">录入</el-button>
        <el-button size="small" plain @click.stop="$emit('trend')">趋势</el-button>
        <el-button size="small" plain @click.stop="$emit('history')">历史</el-button>
      </slot>
    </div>
    <div class="card-footer" v-if="$slots.footer">
      <slot name="footer"></slot>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  title: String,
  value: [String, Number],
  unit: String,
  evaluation: String,
  evaluationType: { type: String, default: 'success' },
  size: { type: String, default: 'medium' },
  showActions: { type: Boolean, default: true },
  customStyle: {
    type: Object,
    default: {background: '#fff !important'}
  },
})

defineEmits(['click', 'record', 'refresh', 'trend', 'history'])

const evaluationTag = computed(() => props.evaluationType)
const evaluationClass = computed(() => `eval-${props.evaluationType}`)
</script>

<style scoped>
.data-card {
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 12px rgba(0,0,0,0.06);
  transition: all 0.3s;
  cursor: default;
  border: 1px solid #ebeef5;
}
.data-card:hover { box-shadow: 0 4px 20px rgba(0,0,0,0.1); }
.data-card.small { padding: 14px; }
.data-card.eval-danger { border-left: 4px solid #f56c6c; }
.data-card.eval-warning { border-left: 4px solid #e6a23c; }
.data-card.eval-success { border-left: 4px solid #67c23a; }
.card-header {
  display: flex; justify-content: space-between; align-items: center;
  margin-bottom: 12px;
}
.card-title { font-size: 14px; color: #000; font-weight: 500; }
.card-value { margin-bottom: 14px; }
.card-value .value { font-size: 32px; font-weight: 700; color: #303133; }
.card-value .unit { font-size: 14px; color: #000; margin-left: 4px; }
.card-actions { display: flex; gap: 6px; flex-wrap: wrap; }
.card-actions .el-button { font-size: 12px; }
</style>
