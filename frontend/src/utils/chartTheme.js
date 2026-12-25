/**
 * 图表主题与工具函数
 * 
 * 配色经过无障碍校验（色盲可辨识度 / 对比度 / 明度），改动前请重新校验：
 * - CATEGORICAL 是分类色，顺序固定不能调换（红绿、绿橙相邻时色盲 ΔE 会掉到 4 左右）
 * - TEAL_RAMP 是顺序色阶，只用于按量值着色的场景（矩形树图）
 */

// 分类色（固定顺序，不循环）
export const CATEGORICAL = ['#21ADB3', '#E6A23C', '#742AB1', '#67C23A', '#409EFF', '#F56C6C']

// 青色顺序色阶：浅 → 深（最深档停在青绿色）
export const TEAL_RAMP = ['#5FC6CB', '#35A9AE', '#16787C']

// 中性色（网格、坐标轴、文字）
export const INK = {
  primary: '#303133',
  secondary: '#606266',
  muted: '#909399',
  grid: '#F0F0F0',
  axis: '#E4E7ED',
  surface: '#FFFFFF'
}

export const OTHERS_COLOR = '#C0C4CC'

/** 十六进制颜色插值，t ∈ [0,1] 在色阶上取色 */
export function rampColor(t, ramp = TEAL_RAMP) {
  const clamped = Math.min(1, Math.max(0, Number.isFinite(t) ? t : 0))
  const pos = clamped * (ramp.length - 1)
  const i = Math.min(ramp.length - 2, Math.floor(pos))
  const f = pos - i
  const from = hex2rgb(ramp[i])
  const to = hex2rgb(ramp[i + 1])
  return `rgb(${Math.round(from[0] + (to[0] - from[0]) * f)},${Math.round(from[1] + (to[1] - from[1]) * f)},${Math.round(from[2] + (to[2] - from[2]) * f)})`
}

function hex2rgb(hex) {
  const h = hex.replace('#', '')
  return [0, 2, 4].map(i => parseInt(h.slice(i, i + 2), 16))
}

function parseRgb(color) {
  const text = String(color || '')
  if (text.startsWith('#')) return hex2rgb(text)
  const match = text.match(/rgba?\(([^)]+)\)/)
  if (!match) return [255, 255, 255]
  return match[1].split(',').slice(0, 3).map(part => Number(part.trim()))
}

/**
 * 根据底色明暗选择文字色：白字需要 4.5:1 对比，即底色相对亮度 <= 0.175
 */
export function inkFor(color) {
  const [r, g, b] = parseRgb(color)
  const linear = channel => {
    const c = channel / 255
    return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4)
  }
  const luminance = 0.2126 * linear(r) + 0.7152 * linear(g) + 0.0722 * linear(b)
  return luminance <= 0.175 ? '#FFFFFF' : INK.primary
}

/** 按类型取分类色，超出色板长度折回「其他」灰 */
export function categoricalColor(index) {
  return index < CATEGORICAL.length ? CATEGORICAL[index] : OTHERS_COLOR
}

/**
 * 超过 max 项时按数值降序保留前 max-1 项，其余合并为「其他」
 * @returns [{name, value}]
 */
export function foldOthers(items, max = 6) {
  const list = (items || [])
    .filter(it => it && Number(it.value) > 0)
    .map(it => ({ name: it.name, value: Number(it.value) }))
    .sort((a, b) => b.value - a.value)
  if (list.length <= max) return list
  const head = list.slice(0, max - 1)
  const restValue = list.slice(max - 1).reduce((sum, it) => sum + it.value, 0)
  if (restValue > 0) head.push({ name: '其他', value: restValue })
  return head
}

// x 轴标签抽稀：宽度不够时按等间隔只保留一部分
export function thinLabels(labels, maxCount) {
  const list = labels || []
  if (maxCount <= 0 || list.length <= maxCount) return list.map((label, index) => ({ label, index }))
  const step = Math.ceil(list.length / maxCount)
  const out = []
  for (let i = 0; i < list.length; i += step) out.push({ label: list[i], index: i })
  // 保证最后一个点也有标签（除非和前一个挤在一起）
  const last = list.length - 1
  if (out[out.length - 1].index !== last && last - out[out.length - 1].index >= step / 2) {
    out.push({ label: list[last], index: last })
  }
  return out
}

// 坐标轴刻度：把最大值向上取整成好读的档位
export function niceMax(max, ticks = 4) {
  const value = Number(max)
  if (!Number.isFinite(value) || value <= 0) return ticks
  const rough = value / ticks
  const magnitude = Math.pow(10, Math.floor(Math.log10(rough)))
  const normalized = rough / magnitude
  const ladder = [1, 1.2, 1.5, 2, 2.5, 3, 4, 5, 6, 8, 10]
  const stepFactor = ladder.find(factor => normalized <= factor) || 10
  return stepFactor * magnitude * ticks
}

// 数值千分位，保留最多 1 位小数
export function formatNumber(value) {
  const n = Number(value)
  if (!Number.isFinite(n)) return '-'
  const rounded = Math.round(n * 10) / 10
  return rounded.toLocaleString('zh-CN')
}

// 百分比文案
export function formatPercent(value, total) {
  if (!total) return '0%'
  return `${Math.round((value / total) * 100)}%`
}

// YYYY-MM-DD HH:mm:ss → M/D
export function shortDate(text) {
  if (!text) return ''
  const s = String(text)
  const m = s.match(/^(\d{4})-(\d{2})-(\d{2})/)
  if (!m) return s
  return `${Number(m[2])}/${Number(m[3])}`
}

/**
 * 环形扇区路径
 * @param cx,cy 圆心  rOuter,rInner 内外半径  startAngle,endAngle 弧度（0 在 12 点方向，顺时针）
 */
export function arcPath(cx, cy, rOuter, rInner, startAngle, endAngle) {
  const largeArc = endAngle - startAngle > Math.PI ? 1 : 0
  const p = (r, angle) => [cx + r * Math.sin(angle), cy - r * Math.cos(angle)]
  const [x1, y1] = p(rOuter, startAngle)
  const [x2, y2] = p(rOuter, endAngle)
  const [x3, y3] = p(rInner, endAngle)
  const [x4, y4] = p(rInner, startAngle)
  return [
    `M ${x1} ${y1}`,
    `A ${rOuter} ${rOuter} 0 ${largeArc} 1 ${x2} ${y2}`,
    `L ${x3} ${y3}`,
    `A ${rInner} ${rInner} 0 ${largeArc} 0 ${x4} ${y4}`,
    'Z'
  ].join(' ')
}
