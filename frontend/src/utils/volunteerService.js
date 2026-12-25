export function validateServicePhoto(file) {
  const raw = file?.raw || file
  if (!raw?.type?.startsWith('image/')) throw new Error('请选择图片文件')
  if (raw.size > 10 * 1024 * 1024) throw new Error('图片大小不能超过10MB')
  return raw
}

export function createVolunteerService(request) {
  async function uploadPhoto(file) {
    if (!file) return ''
    const data = new FormData()
    data.append('file', validateServicePhoto(file))
    data.append('dir', 'service')
    const result = await request.post('/api/common/file/upload', data, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    if (!result.data?.url) throw new Error('上传失败，请重试')
    return result.data.url
  }

  async function submitAttendance(assignmentId, action, file) {
    if (!['checkin', 'checkout'].includes(action)) throw new Error('无效的签到操作')
    const photo = await uploadPhoto(file)
    return request.post(`/api/volunteer/service/${assignmentId}/${action}`, null, {
      params: photo ? { photo } : {}
    })
  }

  function reportAnomaly(assignmentId, description) {
    const desc = description.trim()
    if (!desc) throw new Error('请填写异常情况')
    if (desc.length > 1000) throw new Error('异常描述不能超过1000字')
    return request.post(`/api/volunteer/service/${assignmentId}/anomaly`, null, { params: { desc } })
  }

  return { submitAttendance, reportAnomaly }
}
