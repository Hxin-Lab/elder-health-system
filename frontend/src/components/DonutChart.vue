<template>
  <div class="chart-block">
    <div class="chart-head">
      <div class="chart-head-left">
        <span class="chart-title">{{ title }}</span>
        <span v-if="subtitle" class="chart-subtitle">{{ subtitle }}</span>
      </div>
      <slot name="extra"></slot>
    </div>

    <div ref="wrapRef" class="chart-wrap" :style="{ minHeight: height + 'px' }">
      <div v-if="!hasData" class="chart-empty" :style="{ height: height + 'px' }">{{ emptyText }}</div>

      <div v-else class="donut-body">
        <svg :width="size" :height="size" :viewBox="`0 0 ${size} ${size}`">
          <g>
            <path v-for="(slice, i) in slices" :key="slice.name" :d="slice.path" :fill="slice.color"
              :opacity="activeIndex === -1 || activeIndex === i ? 1 : 0.32" class="donut-slice"
              @mouseenter="activeIndex = i" @mouseleave="activeIndex = -1" />
          </g>
          <!-- 中心汇总切换为该扇区详情 -->
          <text :x="size / 2" :y="size / 2 - 2" text-anchor="middle" font-size="20" font-weight="700"
            :fill="INK.primary">{{ centerValue }}</text>
          <text :x="size / 2" :y="size / 2 + 16" text-anchor="middle" font-size="11" :fill="INK.muted">{{
            centerLabel }}</text>
        </svg>

        <ul class="donut-legend">
          <li v-for="(slice, i) in slices" :key="slice.name" class="donut-legend-item"
            :class="{ 'is-active': activeIndex === i }" @mouseenter="activeIndex = i" @mouseleave="activeIndex = -1">
            <i class="legend-dot" :style="{ background: slice.color }"></i>
            <span class="legend-name">{{ slice.name }}</span>
            <span class="legend-value">{{ formatNumber(slice.value) }}{{ unit }}</span>
            <span class="legend-percent">{{ slice.percent }}</span>
          </li>
        </ul>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { INK, arcPath, categoricalColor, foldOthers, formatNumber, formatPercent } from '@/utils/chartTheme'

const props = defineProps({
  title: String,
  subtitle: String,
  items: { type: Array, default: () => [] },
  height: { type: Number, default: 200 },
  unit: { type: String, default: '' },
  centerTitle: { type: String, default: '合计' },
  maxSlices: { type: Number, default: 6 },
  emptyText: { type: String, default: '暂无数据' }
})

const wrapRef = ref(null)
const width = ref(320)
const activeIndex = ref(-1)
let observer = null

const data = computed(() => foldOthers(props.items, props.maxSlices))
const total = computed(() => data.value.reduce((sum, it) => sum + it.value, 0))
const hasData = computed(() => total.value > 0)

const size = computed(() => {
  const byHeight = props.height
  const byWidth = width.value * 0.5
  return Math.round(Math.max(96, Math.min(byHeight, byWidth, 190)))
})

const slices = computed(() => {
  if (!total.value) return []
  const cx = size.value / 2
  const cy = size.value / 2
  const rOuter = size.value / 2
  const rInner = rOuter * 0.62
  // 扇区间2px缝（按外半径换算成弧度）
  const gap = Math.min(0.12, 2 / rOuter)
  let angle = 0
  return data.value.map((item, i) => {
    const sweep = (item.value / total.value) * Math.PI * 2
    const start = angle + gap / 2
    const end = angle + sweep - gap / 2
    angle += sweep
    return {
      name: item.name,
      value: item.value,
      color: categoricalColor(i),
      percent: formatPercent(item.value, total.value),
      path: end > start ? arcPath(cx, cy, rOuter, rInner, start, end) : ''
    }
  })
})

const centerValue = computed(() => {
  if (activeIndex.value >= 0 && slices.value[activeIndex.value]) {
    return formatNumber(slices.value[activeIndex.value].value)
  }
  return formatNumber(total.value)
})

const centerLabel = computed(() => {
  if (activeIndex.value >= 0 && slices.value[activeIndex.value]) {
    return `${slices.value[activeIndex.value].name} · ${slices.value[activeIndex.value].percent}`
  }
  return `${props.centerTitle}${props.unit ? `(${props.unit})` : ''}`
})

onMounted(() => {
  if (!wrapRef.value) return
  observer = new ResizeObserver(entries => {
    const w = entries[0]?.contentRect?.width
    if (w) width.value = Math.round(w)
  })
  observer.observe(wrapRef.value)
  width.value = Math.round(wrapRef.value.clientWidth || 320)
})

onUnmounted(() => {
  if (observer) observer.disconnect()
})
</script>

<style scoped>
.chart-block {
  padding: 16px;
}

.chart-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.chart-head-left {
  display: flex;
  align-items: baseline;
  gap: 8px;
  min-width: 0;
}

.chart-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.chart-subtitle {
  font-size: 12px;
  color: #909399;
}

.chart-wrap {
  width: 100%;
}

.chart-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #909399;
  font-size: 13px;
}

.donut-body {
  display: flex;
  align-items: center;
  gap: 16px;
}

.donut-slice {
  transition: opacity 0.15s;
  cursor: default;
}

.donut-legend {
  flex: 1;
  min-width: 0;
  margin: 0;
  padding: 0;
  list-style: none;
}

.donut-legend-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 4px 6px;
  border-radius: 4px;
  font-size: 12px;
  color: #606266;
}

.donut-legend-item.is-active {
  background: #f5f7fa;
}

.legend-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}

.legend-name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #303133;
}

.legend-value {
  font-weight: 600;
  color: #303133;
}

.legend-percent {
  width: 38px;
  text-align: right;
  color: #909399;
}
</style>
