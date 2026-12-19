// 状态字典：与后端枚举保持一致，页面统一取标签与配色

export const applicationStatusMap = {
  SUBMITTED: { label: '审批中', type: 'warning' },
  APPROVED: { label: '已通过', type: 'success' },
  REJECTED: { label: '已驳回', type: 'danger' },
  COMPLETED: { label: '已办结', type: 'info' }
}

export const applicationTypeMap = {
  CHECK_IN: { label: '入住申请', type: 'primary' },
  CHECK_OUT: { label: '退房申请', type: 'warning' }
}

export const stayStatusMap = {
  ACTIVE: { label: '入住中', type: 'success' },
  CLOSED: { label: '已退房', type: 'info' }
}

export const voucherStatusMap = {
  VALID: { label: '凭证有效', type: 'success' },
  INVALID: { label: '凭证失效', type: 'info' }
}

export const roomStatusMap = {
  VACANT: { label: '可申请', type: 'success' },
  OCCUPIED: { label: '已入住', type: 'primary' },
  DISABLED: { label: '已停用', type: 'info' }
}

export const permissionStatusMap = {
  PENDING: { label: '待配置', type: 'warning' },
  VALID: { label: '有效', type: 'success' },
  INVALID: { label: '已失效', type: 'info' }
}

export const recordStatusMap = {
  SUBMITTED: { label: '待确认', type: 'warning' },
  CONFIRMED: { label: '已确认', type: 'success' },
  CANCELLED: { label: '已取消', type: 'info' }
}

export const auditStatusMap = {
  PENDING: { label: '审核中', type: 'warning' },
  APPROVED: { label: '已认证', type: 'success' },
  REJECTED: { label: '未通过', type: 'danger' }
}

export const accountStatusMap = {
  ENABLED: { label: '正常', type: 'success' },
  DISABLED: { label: '已停用', type: 'danger' }
}

export function labelOf(map, value) {
  if (value === null || value === undefined || value === '') {
    return '-'
  }
  const item = map[value]
  return item ? item.label : value
}

export function typeOf(map, value) {
  const item = map[value]
  return item ? item.type : 'info'
}
