export function formatDate(date) {
  if (!date) return ''
  const d = new Date(date)
  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

export function formatDateTime(date) {
  if (!date) return ''
  const d = new Date(date)
  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  const hour = String(d.getHours()).padStart(2, '0')
  const min = String(d.getMinutes()).padStart(2, '0')
  return `${year}-${month}-${day} ${hour}:${min}`
}

export function getEvaluationLabel(value, type) {
  const ranges = {
    BP: v => v.systolic >= 140 || v.diastolic >= 90 ? '偏高' : v.systolic < 90 ? '偏低' : '正常',
    GLU: v => v.bloodSugar > 7.0 ? '偏高' : v.bloodSugar < 3.9 ? '偏低' : '正常',
    HR: v => v.heartRate > 100 ? '偏高' : v.heartRate < 60 ? '偏低' : '正常',
  }
  return ranges[type] ? ranges[type](value) : '正常'
}

export function getEvaluationType(value, type) {
  const label = getEvaluationLabel(value, type)
  if (label === '偏高') return 'danger'
  if (label === '偏低') return 'warning'
  return 'success'
}

export function getRiskLevelTag(level) {
  const map = { RED: 'danger', YELLOW: 'warning', BLUE: 'info' }
  return map[level] || 'info'
}

export function getStatusTag(status) {
  const map = {
    PENDING: 'info', APPROVED: 'success', REJECTED: 'danger',
    TAKEN: 'success', MISSED: 'danger', CANCELLED: 'info',
    COMPLETED: 'success', SERVING: 'warning', ASSIGNED: 'primary',
    PUBLISHED: 'success', DRAFT: 'info', OFFLINE: 'danger',
  }
  return map[status] || 'info'
}
