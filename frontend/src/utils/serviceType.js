const serviceTypes = {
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
  OTHER: '其他'
}

export function serviceTypeLabel(type) {
  return Object.hasOwn(serviceTypes, type) ? serviceTypes[type] : (type || '-')
}

export const serviceTypeOptions = [
  'VISIT', 'COMPANION', 'CLEAN', 'SHOPPING', 'ESCORT', 'REPAIR', 'OTHER'
].map(value => ({ value, label: serviceTypes[value] }))
