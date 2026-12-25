<template>
  <div class="trend-chart">
    <div class="chart-header">
      <span class="chart-title">{{ title }}</span>
      <el-radio-group v-if="showSwitch" v-model="period" size="small" @change="$emit('period-change', period)">
        <el-radio-button value="7">近7天</el-radio-button>
        <el-radio-button value="30">近30天</el-radio-button>
      </el-radio-group>
    </div>
    <div class="chart-body" ref="chartRef" :style="{ height: height + 'px' }"></div>
  </div>
</template>

<script setup>
import { ref, onMounted, watch, onUnmounted } from 'vue'

const props = defineProps({
  title: String,
  type: { type: String, default: '' },
  data: { type: Array, default: () => [] },
  xField: { type: String, default: 'date' },
  yField: { type: String, default: 'value' },
  height: { type: Number, default: 250 },
  showSwitch: { type: Boolean, default: true },
  color: { type: String, default: '#21ADB3' }
})

const emit = defineEmits(['period-change'])
const period = ref('7')
const chartRef = ref(null)
let chartInstance = null

function initChart() {}

function renderChart() {
  if (!chartRef.value || !props.data.length) return
  const svg = createSvgChart(props.data)
  chartRef.value.innerHTML = svg
}

function createSvgChart(data) {
  const baseWidth = chartRef.value?.clientWidth || 500
  // 数据量多时加宽SVG以支持横向滚动
  const width = Math.max(baseWidth, data.length * 60)
  const h = props.height - 40
  const padding = { top: 20, right: 20, bottom: 30, left: 50 }
  const chartW = width - padding.left - padding.right
  const chartH = h - padding.top - padding.bottom

  const isBP = props.type === 'blood_pressure'
  const values = isBP
    ? data.map(d => Number(d.systolic))  // 血压用收缩压
    : data.map(d => Number(d[props.yField]))
  const validVals = values.filter(v => !isNaN(v))
  if (!validVals.length) return '<div style="text-align:center;padding:40px;color:#999">暂无数据</div>'
  const max = Math.max(...validVals) * 1.2 || 100
  const min = 0
  const points = data.map((d, i) => ({
    x: padding.left + (i / (data.length - 1 || 1)) * chartW,
    y: padding.top + chartH - (((isBP ? Number(d.systolic) : Number(d[props.yField])) - min) / (max - min)) * chartH,
    label: d[props.xField],
    value: isBP ? d.systolic + '/' + d.diastolic : d[props.yField]
  })).filter(p => !isNaN(p.y))

  let pathD = points.map((p, i) => `${i === 0 ? 'M' : 'L'} ${p.x} ${p.y}`).join(' ')
  let areaD = pathD + ` L ${points[points.length-1].x} ${padding.top + chartH} L ${points[0].x} ${padding.top + chartH} Z`

  return `<svg width="${width}" height="${h}" xmlns="http://www.w3.org/2000/svg">
    <defs>
      <linearGradient id="areaGrad" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0%" stop-color="${props.color}" stop-opacity="0.2"/>
        <stop offset="100%" stop-color="${props.color}" stop-opacity="0.02"/>
      </linearGradient>
    </defs>
    <path d="${areaD}" fill="url(#areaGrad)"/>
    <path d="${pathD}" fill="none" stroke="${props.color}" stroke-width="2"/>
    ${points.map(p => `<circle cx="${p.x}" cy="${p.y}" r="4" fill="#fff" stroke="${props.color}" stroke-width="2"/>`).join('')}
    ${(() => {
      let lastLabelX = -999
      return points.map((p, i) => {
        const isLast = i === points.length - 1
        // 至少间隔60px才显示标签，最后一个强制显示(除非太近)
        if (!isLast && p.x - lastLabelX < 60) return ''
        if (isLast && p.x - lastLabelX < 30) return ''
        lastLabelX = p.x
        return `<text x="${p.x}" y="${padding.top + chartH + 20}" text-anchor="middle" font-size="11" fill="#909399">${formatLabel(p.label)}</text>`
      }).join('')
    })()}
    ${points.map(p => `<text x="${p.x}" y="${p.y - 10}" text-anchor="middle" font-size="12" fill="#303133">${p.value}</text>`).join('')}
  </svg>`
}

function formatLabel(label) {
  if (!label) return ''
  const s = String(label)
  // 只显示月-日 时:分
  if (s.length >= 16) return s.slice(5, 16)
  if (s.length >= 10) return s.slice(5, 10)
  return s
}

watch(() => props.data, renderChart, { deep: true })

onMounted(() => {
  renderChart()
  window.addEventListener('resize', renderChart)
})

onUnmounted(() => {
  window.removeEventListener('resize', renderChart)
})
</script>

<style scoped>
.trend-chart {
  background: #fff; border-radius: 12px; padding: 16px;
  box-shadow: 0 2px 12px rgba(0,0,0,0.06);
}
.chart-header {
  display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px;
}
.chart-title { font-size: 15px; font-weight: 600; color: #303133; }
.chart-body { width: 100%; overflow-x: auto; }
</style>
