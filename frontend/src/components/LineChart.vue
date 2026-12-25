<template>
  <div class="chart-block">
    <div class="chart-head">
      <div class="chart-head-left">
        <span class="chart-title">{{ title }}</span>
        <span v-if="subtitle" class="chart-subtitle">{{ subtitle }}</span>
      </div>
      <slot name="extra"></slot>
    </div>

    <div v-if="legend.length > 1" class="chart-legend">
      <span v-for="item in legend" :key="item.name" class="legend-item">
        <i class="legend-dot" :style="{ background: item.color }"></i>{{ item.name }}
      </span>
    </div>

    <div ref="wrapRef" class="chart-wrap" :style="{ height: height + 'px' }">
      <div v-if="!hasData" class="chart-empty">{{ emptyText }}</div>

      <template v-else>
        <svg :width="width" :height="height" :viewBox="`0 0 ${width} ${height}`"
          @mousemove="handleMove" @mouseleave="hoverIndex = -1">
          <g>
            <template v-for="(tick, i) in yTicks" :key="'y' + i">
              <line :x1="pad.left" :y1="tick.y" :x2="width - pad.right" :y2="tick.y" :stroke="INK.grid"
                stroke-width="1" />
              <text :x="pad.left - 8" :y="tick.y + 4" text-anchor="end" font-size="11" :fill="INK.muted">{{
                tick.label }}</text>
            </template>
          </g>

          <!-- 基线 -->
          <line :x1="pad.left" :y1="plotBottom" :x2="width - pad.right" :y2="plotBottom" :stroke="INK.axis"
            stroke-width="1" />

          <!-- 面积（仅单系列时铺底） -->
          <path v-if="showArea && usableSeries.length === 1" :d="areaPath(0)" :fill="`url(#${gradientId(0)})`"
            stroke="none" />

          <!-- 折线 -->
          <path v-for="(s, si) in usableSeries" :key="'l' + si" :d="linePath(si)" fill="none" :stroke="colorOf(s, si)"
            stroke-width="2" stroke-linejoin="round" stroke-linecap="round" />

          <!-- 数据点 -->
          <template v-for="(s, si) in usableSeries" :key="'p' + si">
            <circle v-for="(pt, pi) in points(si)" :key="pi" :cx="pt.x" :cy="pt.y" :r="hoverIndex === pi ? 5 : 4"
              fill="#fff" :stroke="colorOf(s, si)" stroke-width="2" />
          </template>

          <!-- hover 十字准线 -->
          <line v-if="hoverIndex >= 0" :x1="pointX(hoverIndex)" :y1="pad.top" :x2="pointX(hoverIndex)"
            :y2="plotBottom" :stroke="INK.axis" stroke-width="1" stroke-dasharray="3 3" />

          <!-- x 轴标签 -->
          <text v-for="item in xLabels" :key="'x' + item.index" :x="pointX(item.index)" :y="height - 8"
            text-anchor="middle" font-size="11" :fill="INK.muted">{{ item.label }}</text>

          <!-- 末点数值直接标注 -->
          <text v-for="(s, si) in usableSeries" :key="'v' + si" :x="lastPoint(si).x" :y="lastPoint(si).y - 10"
            text-anchor="end" font-size="11" :fill="INK.primary">{{ lastValue(si) }}</text>

          <defs>
            <linearGradient v-for="(s, si) in usableSeries" :key="'grad' + si" :id="gradientId(si)" x1="0" y1="0"
              x2="0" y2="1">
              <stop offset="0%" :stop-color="colorOf(s, si)" stop-opacity="0.18" />
              <stop offset="100%" :stop-color="colorOf(s, si)" stop-opacity="0.02" />
            </linearGradient>
          </defs>
        </svg>
        <div v-if="hoverIndex >= 0" class="chart-tip" :style="tipStyle">
          <div class="tip-title">{{ labels[hoverIndex] }}</div>
          <div v-for="(s, si) in usableSeries" :key="'t' + si" class="tip-row">
            <i class="legend-dot" :style="{ background: colorOf(s, si) }"></i>
            <span class="tip-name">{{ s.name }}</span>
            <span class="tip-value">{{ formatNumber(pointValue(si, hoverIndex)) }}{{ unit }}</span>
          </div>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { CATEGORICAL, INK, formatNumber, niceMax, thinLabels } from '@/utils/chartTheme'

const props = defineProps({
  title: String,
  subtitle: String,
  series: { type: Array, default: () => [] },
  height: { type: Number, default: 220 },
  unit: { type: String, default: '' },
  showArea: { type: Boolean, default: true },
  emptyText: { type: String, default: '暂无数据' }
})

const pad = { top: 18, right: 16, bottom: 28, left: 42 }

const wrapRef = ref(null)
const width = ref(320)
const hoverIndex = ref(-1)
let observer = null

const usableSeries = computed(() => (props.series || []).filter(s => s && (s.points || []).length))

const hasData = computed(() =>
  usableSeries.value.some(s => s.points.some(p => Number.isFinite(Number(p.value))))
)

const labels = computed(() => {
  const first = usableSeries.value[0]
  return first ? first.points.map(p => p.label) : []
})

const maxValue = computed(() => {
  const all = usableSeries.value.flatMap(s => s.points.map(p => Number(p.value))).filter(Number.isFinite)
  return niceMax(all.length ? Math.max(...all) : 0)
})

const plotBottom = computed(() => props.height - pad.bottom)
const plotWidth = computed(() => Math.max(10, width.value - pad.left - pad.right))
const plotHeight = computed(() => Math.max(10, plotBottom.value - pad.top))

function pointX(index) {
  const count = labels.value.length
  if (count <= 1) return pad.left
  return pad.left + (index / (count - 1)) * plotWidth.value
}

function pointY(value) {
  const v = Number(value)
  if (!Number.isFinite(v)) return plotBottom.value
  return plotBottom.value - (v / (maxValue.value || 1)) * plotHeight.value
}

function points(seriesIndex) {
  const s = usableSeries.value[seriesIndex]
  if (!s) return []
  return s.points.map((p, i) => ({ x: pointX(i), y: pointY(p.value) }))
}

function pointValue(seriesIndex, index) {
  const s = usableSeries.value[seriesIndex]
  if (!s || !s.points[index]) return 0
  return s.points[index].value
}

function linePath(seriesIndex) {
  return points(seriesIndex).map((p, i) => `${i === 0 ? 'M' : 'L'} ${p.x} ${p.y}`).join(' ')
}

function areaPath(seriesIndex) {
  const pts = points(seriesIndex)
  if (!pts.length) return ''
  return `${linePath(seriesIndex)} L ${pts[pts.length - 1].x} ${plotBottom.value} L ${pts[0].x} ${plotBottom.value} Z`
}

function colorOf(series, index) {
  return series?.color || CATEGORICAL[index % CATEGORICAL.length]
}

// 渐变 id 按实例区分，避免同页多个折线图互相串色
let instanceSeq = 0
const instanceId = `line-chart-${++instanceSeq}`

function gradientId(index) {
  return `${instanceId}-grad-${index}`
}

const legend = computed(() =>
  usableSeries.value.map((s, i) => ({ name: s.name || `系列${i + 1}`, color: colorOf(s, i) }))
)

const yTicks = computed(() => {
  const count = 4
  const out = []
  for (let i = 0; i <= count; i++) {
    const value = (maxValue.value / count) * i
    out.push({ y: pointY(value), label: formatNumber(value) })
  }
  return out
})

const xLabels = computed(() => {
  const maxCount = Math.max(2, Math.floor(plotWidth.value / 56))
  return thinLabels(labels.value, maxCount)
})

function lastPoint(seriesIndex) {
  const pts = points(seriesIndex)
  return pts.length ? pts[pts.length - 1] : { x: 0, y: 0 }
}

function lastValue(seriesIndex) {
  const s = usableSeries.value[seriesIndex]
  if (!s || !s.points.length) return ''
  return `${formatNumber(s.points[s.points.length - 1].value)}${props.unit}`
}

const tipStyle = computed(() => {
  const x = pointX(hoverIndex.value)
  const left = Math.min(Math.max(x + 12, 4), Math.max(4, width.value - 130))
  return { left: `${left}px`, top: `${pad.top}px` }
})

function handleMove(event) {
  if (!labels.value.length) return
  const rect = event.currentTarget.getBoundingClientRect()
  const x = event.clientX - rect.left
  const count = labels.value.length
  if (count <= 1) {
    hoverIndex.value = 0
    return
  }
  const ratio = (x - pad.left) / plotWidth.value
  hoverIndex.value = Math.min(count - 1, Math.max(0, Math.round(ratio * (count - 1))))
}

onMounted(() => {
  if (!wrapRef.value) return
  observer = new ResizeObserver(entries => {
    const w = entries[0]?.contentRect?.width
    if (w) width.value = Math.max(240, Math.round(w))
  })
  observer.observe(wrapRef.value)
  width.value = Math.max(240, Math.round(wrapRef.value.clientWidth || 320))
})

onUnmounted(() => {
  if (observer) observer.disconnect()
})
</script>

<style scoped>
.chart-block {
  padding: 16px 16px 8px;
}

.chart-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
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

.chart-legend {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 6px;
}

.legend-item {
  display: inline-flex;
  align-items: center;
  font-size: 12px;
  color: #606266;
}

.legend-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  margin-right: 4px;
  flex-shrink: 0;
}

.chart-wrap {
  position: relative;
  width: 100%;
}

.chart-empty {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #909399;
  font-size: 13px;
}

.chart-tip {
  position: absolute;
  min-width: 120px;
  padding: 8px 10px;
  background: rgba(48, 49, 51, 0.92);
  border-radius: 6px;
  pointer-events: none;
  z-index: 5;
}

.tip-title {
  font-size: 12px;
  color: #fff;
  margin-bottom: 4px;
}

.tip-row {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #e4e7ed;
  line-height: 1.6;
}

.tip-name {
  margin-right: auto;
}

.tip-value {
  color: #fff;
  font-weight: 600;
}
</style>
