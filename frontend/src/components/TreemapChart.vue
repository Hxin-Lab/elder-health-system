<template>
  <div class="chart-block">
    <div class="chart-head">
      <div class="chart-head-left">
        <span class="chart-title">{{ title }}</span>
        <span v-if="subtitle" class="chart-subtitle">{{ subtitle }}</span>
      </div>
      <slot name="extra"></slot>
    </div>

    <div ref="wrapRef" class="chart-wrap" :style="{ height: height + 'px' }">
      <div v-if="!hasData" class="chart-empty">{{ emptyText }}</div>

      <template v-else>
        <svg :width="width" :height="height" :viewBox="`0 0 ${width} ${height}`" @mousemove="handleMove"
          @mouseleave="hoverIndex = -1">
          <g v-for="(tile, i) in tiles" :key="tile.name">
            <rect :x="tile.x" :y="tile.y" :width="tile.w" :height="tile.h" :fill="tile.color" rx="3"
              :opacity="hoverIndex === -1 || hoverIndex === i ? 1 : 0.55" class="treemap-tile" />
            <template v-if="tile.w >= 54 && tile.h >= 26">
              <text :x="tile.x + 8" :y="tile.y + 18" font-size="12" font-weight="600" :fill="tile.ink">{{
                tile.label }}</text>
              <text v-if="tile.h >= 42" :x="tile.x + 8" :y="tile.y + 34" font-size="11" :fill="tile.ink">{{
                formatNumber(tile.value) }}{{ unit }} · {{ tile.percent }}</text>
            </template>
          </g>
        </svg>

        <div v-if="hoverIndex >= 0" class="chart-tip" :style="tipStyle">
          <div class="tip-title">{{ tiles[hoverIndex].name }}</div>
          <div class="tip-row">
            <span class="tip-name">数值</span>
            <span class="tip-value">{{ formatNumber(tiles[hoverIndex].value) }}{{ unit }}</span>
          </div>
          <div class="tip-row">
            <span class="tip-name">占比</span>
            <span class="tip-value">{{ tiles[hoverIndex].percent }}</span>
          </div>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { formatNumber, formatPercent, inkFor, rampColor } from '@/utils/chartTheme'

const props = defineProps({
  title: String,
  subtitle: String,
  items: { type: Array, default: () => [] },
  height: { type: Number, default: 200 },
  unit: { type: String, default: '' },
  emptyText: { type: String, default: '暂无数据' }
})

const GAP = 2

const wrapRef = ref(null)
const width = ref(320)
const hoverIndex = ref(-1)
const pointerX = ref(0)
let observer = null

const data = computed(() =>
  (props.items || [])
    .filter(it => it && Number(it.value) > 0)
    .map(it => ({ name: String(it.name), value: Number(it.value) }))
    .sort((a, b) => b.value - a.value)
    .slice(0, 8)
)

const total = computed(() => data.value.reduce((sum, it) => sum + it.value, 0))
const hasData = computed(() => total.value > 0)

const tiles = computed(() => {
  if (!hasData.value) return []
  const count = data.value.length
  return layout(data.value, 0, 0, width.value, props.height).map((tile, i) => {
    const ratio = count > 1 ? i / (count - 1) : 0
    // 数值越大颜色越深
    const color = rampColor(1 - ratio)
    return {
      ...tile,
      x: tile.x + GAP / 2,
      y: tile.y + GAP / 2,
      w: Math.max(0, tile.w - GAP),
      h: Math.max(0, tile.h - GAP),
      color,
      ink: inkFor(color),
      label: truncate(tile.name, tile.w),
      percent: formatPercent(tile.value, total.value)
    }
  })
})

// 标签截断，避免病史溢出
function truncate(text, tileWidth) {
  const size = String(text || '')
  const maxChars = Math.max(2, Math.floor((tileWidth - 16) / 12))
  return size.length > maxChars ? `${size.slice(0, maxChars - 1)}…` : size
}

// 递归二分切分：每次把剩余项按数值对半分成两组，沿长边按比例切
function layout(items, x, y, w, h) {
  if (!items.length) return []
  if (items.length === 1) return [{ name: items[0].name, value: items[0].value, x, y, w, h }]

  const sum = items.reduce((acc, it) => acc + it.value, 0)
  let headValue = 0
  let splitIndex = 1
  for (let i = 0; i < items.length - 1; i++) {
    headValue += items[i].value
    if (headValue >= sum / 2) {
      splitIndex = i + 1
      break
    }
  }
  const head = items.slice(0, splitIndex)
  const tail = items.slice(splitIndex)
  const headSum = head.reduce((acc, it) => acc + it.value, 0)
  const ratio = sum > 0 ? headSum / sum : 0.5

  if (w >= h) {
    const headW = w * ratio
    return [...layout(head, x, y, headW, h), ...layout(tail, x + headW, y, w - headW, h)]
  }
  const headH = h * ratio
  return [...layout(head, x, y, w, headH), ...layout(tail, x, y + headH, w, h - headH)]
}

const tipStyle = computed(() => {
  const left = Math.min(Math.max(pointerX.value + 12, 4), Math.max(4, width.value - 130))
  return { left: `${left}px`, top: '8px' }
})

function handleMove(event) {
  const rect = event.currentTarget.getBoundingClientRect()
  const x = event.clientX - rect.left
  const y = event.clientY - rect.top
  pointerX.value = x
  hoverIndex.value = tiles.value.findIndex(t => x >= t.x && x <= t.x + t.w && y >= t.y && y <= t.y + t.h)
}

onMounted(() => {
  if (!wrapRef.value) return
  observer = new ResizeObserver(entries => {
    const w = entries[0]?.contentRect?.width
    if (w) width.value = Math.max(200, Math.round(w))
  })
  observer.observe(wrapRef.value)
  width.value = Math.max(200, Math.round(wrapRef.value.clientWidth || 320))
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

.treemap-tile {
  transition: opacity 0.15s;
}

.chart-tip {
  position: absolute;
  min-width: 110px;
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
  gap: 10px;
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
