// 状态码显示映射

export const statusMap = {
  // 通用状态
  UNVERIFIED: '未认证',
  PENDING: '待审核',
  APPROVED: '已通过',
  REJECTED: '已驳回',
  PASS: '已通过',
  PROCESSING: '处理中',
  RESOLVED: '已解决',
  CANCELLED: '已取消',
  COMPLETED: '已完成',
  CLOSED: '已归档',

  // 任务状态
  ASSIGNED: '已指派',
  IN_PROGRESS: '进行中',
  WAIT_CONFIRM: '待确认完成',
  WAIT_PAY: '待付款',
  WAIT_SETTLE: '待确认到账',
  ACCEPTED: '已接受',
  SERVING: '服务中',
  REVIEWED: '已验收',
  DRAFT: '草稿',
  PUBLISHED: '已发布',
  published: '已发布',
  OFFLINE: '已下架',
  FINISHED: '已结束',
  PUBLISHED: '已发布',
  published: '已发布',
  UPCOMING: '即将开始',
  ONGOING: '进行中',
  ENDED: '已结束',

  // 活动报名
  REGISTERED: '已报名',
  CHECKED_IN: '已签到',
  ABSENT: '缺席',

  // 认证审核
  BLACKLIST: '黑名单',

  // 风险等级
  RED: '严重',
  YELLOW: '一般',
  BLUE: '正常',
  GREEN: '良好',

  // 告警等级
  CRITICAL: '紧急',
  WARNING: '警告',
  INFO: '提示',
  NORMAL: '正常',
  URGENT: '紧急',
  EMERGENCY: '加急',
  HIGH: '高',
  MEDIUM: '中',
  LOW: '低',

  // 阅读状态
  UNREAD: '未读',
  READ: '已读',

  // 服务记录审核
  PENDING_REVIEW: '待审核',

  // 绑定审核
  UNBIND_REQUESTED: '已解绑',

  // 活动签到
  QR_CODE: '扫码签到',
  LOCATION: '定位签到',
  MANUAL: '人工签到',

  // 体征评估
  EXCELLENT: '优秀',
  GOOD: '良好',
  FAIR: '一般',
  POOR: '较差',

  // SOS状态
  RESPONDING: '处置中',
  FALSE_ALARM: '误触',

  // 匿名
  YES: '是',
  NO: '否',

  // 性别
  MALE: '男',
  FEMALE: '女',
  UNKNOWN: '未知',

  // 居住状况
  ALONE: '独居',
  WITH_FAMILY: '与家人同住',
  SERVANT: '有保姆',

  // 任务类型
  PUBLIC_WELFARE: '公益',
  PAID: '有偿',

  // 服务类型
  VISIT: '上门探访',
  ESCORT: '陪同就医',
  ACCOMPANY: '陪同就医',
  SHOPPING: '代买代办',
  ERRAND: '代买代办',
  CLEAN: '卫生打扫',
  CLEANING: '卫生打扫',
  COMPANION: '精神陪伴',
  BATHING: '助浴',
  CARE: '陪护',
  REHAB: '康复理疗',
  REPAIR: '维修',
  OTHER: '其他',

  // 活动类型
  LECTURE: '健康讲座',
  FREE_CLINIC: '义诊',
  SPORTS: '文体活动',
  POLICY: '政策宣讲',

  // 社区归属
  BOUND: '已加入',
  UNBOUND: '未加入',

  // 任务来源
  PUBLIC: '任务池',
  ASSIGN: '定向指派',
  AUTO: '自动派单',
}

// 通用翻译函数：传入状态值返回中文
export function translateStatus(status) {
  if (status === null || status === undefined) return '-'
  return statusMap[status] || status
}

// 获取状态对应的Tag 类型
export function statusTagType(status) {
  const map = {
    PENDING: 'info',
    APPROVED: 'success',
    REJECTED: 'danger',
    PASS: 'success',
    PROCESSING: 'warning',
    RESOLVED: 'success',
    CANCELLED: 'info',
    COMPLETED: 'success',
    CLOSED: 'info',
    ASSIGNED: 'primary',
    IN_PROGRESS: 'warning',
    WAIT_CONFIRM: 'warning',
    WAIT_PAY: 'danger',
    WAIT_SETTLE: 'primary',
    ACCEPTED: 'success',
    SERVING: 'warning',
    PUBLISHED: 'success',
    DRAFT: 'info',
    OFFLINE: 'danger',
    FINISHED: 'info',
    UPCOMING: 'primary',
    ONGOING: 'warning',
    ENDED: 'info',
    REGISTERED: 'success',
    CHECKED_IN: 'success',
    ABSENT: 'danger',
    BLACKLIST: 'danger',
    RED: 'danger',
    YELLOW: 'warning',
    BLUE: 'info',
    CRITICAL: 'danger',
    WARNING: 'warning',
    INFO: 'info',
    NORMAL: 'success',
    UNREAD: 'danger',
    READ: 'info',
  }
  return map[status] || 'info'
}
