// 状态字典：与后端枚举保持一致，页面统一引用，避免各处硬编码文案

export const auditStatusMap = {
  PENDING: { label: '待审核', type: 'warning' },
  APPROVED: { label: '已通过', type: 'success' },
  REJECTED: { label: '已驳回', type: 'danger' }
}

export const accountStatusMap = {
  ENABLED: { label: '正常', type: 'success' },
  DISABLED: { label: '已停用', type: 'info' }
}

export const roomStatusMap = {
  VACANT: { label: '空置', type: 'success' },
  OCCUPIED: { label: '已入住', type: 'primary' },
  DISABLED: { label: '已停用', type: 'info' }
}

export const applicationStatusMap = {
  SUBMITTED: { label: '待审批', type: 'warning' },
  APPROVED: { label: '已通过', type: 'success' },
  REJECTED: { label: '已驳回', type: 'danger' },
  COMPLETED: { label: '已办结', type: 'info' }
}

export const applicationTypeMap = {
  CHECK_IN: { label: '入住申请', type: 'primary' },
  CHECK_OUT: { label: '退房申请', type: 'warning' }
}

export const recordStatusMap = {
  SUBMITTED: { label: '待核对', type: 'warning' },
  CONFIRMED: { label: '已确认', type: 'success' },
  CANCELLED: { label: '已取消', type: 'info' }
}

export const noticeStatusMap = {
  DRAFT: { label: '草稿', type: 'info' },
  PUBLISHED: { label: '已发布', type: 'success' },
  DISABLED: { label: '已下线', type: 'warning' }
}

export const permissionStatusMap = {
  PENDING: { label: '待配置', type: 'warning' },
  VALID: { label: '有效', type: 'success' },
  INVALID: { label: '已失效', type: 'info' }
}

export const validStatusMap = {
  ENABLED: { label: '启用', type: 'success' },
  DISABLED: { label: '停用', type: 'info' }
}

export const scopeMap = {
  COMMON: '通用咨询',
  ROOM: '房源相关',
  APPLICATION: '申请相关'
}

export const stayStatusMap = {
  ACTIVE: { label: '入住中', type: 'success' },
  CLOSED: { label: '已退房', type: 'info' }
}

export const voucherStatusMap = {
  VALID: { label: '凭证有效', type: 'success' },
  INVALID: { label: '凭证已失效', type: 'info' }
}

/** 通用取标签方法，未匹配到枚举时原样显示 */
export function labelOf(map, value) {
  if (value === null || value === undefined || value === '') {
    return '-'
  }
  const item = map[value]
  return item ? item.label : value
}

export function tagTypeOf(map, value) {
  const item = map[value]
  return item ? item.type : 'info'
}

export function optionsOf(map) {
  return Object.keys(map).map((key) => ({ value: key, label: map[key].label || map[key] }))
}
