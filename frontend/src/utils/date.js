const pad = value => String(value).padStart(2, '0')

export function formatDate(value) {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

export function formatDateTime(value) {
  const day = formatDate(value)
  if (!day) return ''
  const date = new Date(value)
  return `${day} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

export function formatElapsedTime(start, end) {
  const started = new Date(start || '').getTime()
  const ended = new Date(end).getTime()
  const elapsed = Number.isFinite(started) && Number.isFinite(ended)
    ? Math.max(0, Math.floor((ended - started) / 1000)) : 0
  const hours = Math.floor(elapsed / 3600)
  const minutes = Math.floor(elapsed / 60) % 60
  return [hours, minutes, elapsed % 60].map(pad).join(':')
}
