// 缴费中心专用字典：账单状态、缴费方式与金额展示（供缴费列表、详情、记录共用）

export const billStatusMap = {
  PENDING: { label: '待缴费', type: 'warning' },
  PAID: { label: '已缴费', type: 'success' },
  REFUNDING: { label: '退款审核中', type: 'warning' },
  REFUNDED: { label: '已退款', type: 'info' },
  CANCELLED: { label: '已取消', type: 'info' }
}

export const payMethodMap = {
  MOCK: { label: '模拟支付', type: 'primary' },
  ALIPAY: { label: '支付宝', type: 'success' },
  OFFLINE: { label: '线下缴费', type: 'info' }
}

/** 金额统一保留两位小数，如 ¥1280.00 */
export function formatAmount(value) {
  const num = Number(value || 0)
  return `¥${num.toFixed(2)}`
}
