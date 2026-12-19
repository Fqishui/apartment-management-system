// 时间与请求标识工具

/** 后端返回形如 2026-12-12T19:53:19，转成便于阅读的 2026-12-12 19:53 */
export function formatDateTime(value) {
  if (!value) {
    return '-'
  }
  return String(value).replace('T', ' ').slice(0, 16)
}

export function formatDate(value) {
  if (!value) {
    return '-'
  }
  return String(value).replace('T', ' ').slice(0, 10)
}

/** 申请列表用：今天显示时分，其他显示月日 */
export function shortTime(value) {
  if (!value) {
    return '-'
  }
  const text = formatDateTime(value)
  const today = new Date().toISOString().slice(0, 10)
  return text.slice(0, 10) === today ? text.slice(11) : text.slice(5)
}

/** 提交申请所需的幂等请求标识，每次点击生成一次 */
export function makeRequestKey(prefix = 'req') {
  const random = Math.random().toString(36).slice(2, 10)
  return `${prefix}-${Date.now()}-${random}`
}

/** 当前时间字符串，作为访客到访时间默认值 */
export function nowText() {
  const d = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(
    d.getMinutes()
  )}`
}
