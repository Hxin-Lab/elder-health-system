import { ElMessageBox } from 'element-plus'

/**
 * 弹出长者 SOS 紧急求助弹窗（管理员/家属端实时提示）。
 * 仅能通过点击「确定」关闭，点击确定后执行回调（如跳转到 SOS 处理页）。
 * @param {Object} data 后端推送的 SOS 消息 data
 * @param {Function} onClick 点击「确定」后的回调（例如跳转到处理页）
 */
export function showSosAlert(data, onClick) {
  const name = data?.elderName || '长者'
  const parts = []
  parts.push(`描述：${data?.description || '一键紧急求助'}`)
  if (data?.elderPhone) parts.push(`电话：${data.elderPhone}`)
  if (data?.latitude && data?.longitude) parts.push(`位置：${data.latitude}, ${data.longitude}`)
  if (data?.createdAt) parts.push(`时间：${new Date(data.createdAt).toLocaleString('zh-CN')}`)

  ElMessageBox.alert(parts.join('<br/>'), `紧急求助 · ${name}`, {
    type: 'error',
    confirmButtonText: '确定',
    dangerouslyUseHTMLString: true,
    closeOnClickModal: false,
    closeOnPressEscape: false,
    showClose: false,
    customClass: 'sos-alert-box',
  }).then(() => { if (onClick) onClick() }).catch(() => {})
}
