/** 格式化后端返回的时间字符串（yyyy-MM-dd HH:mm:ss） */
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

/** 计算从指定时间到今天的天数 */
export function daysFrom(value) {
  if (!value) {
    return 0
  }
  const start = new Date(String(value).replace(/-/g, '/'))
  if (Number.isNaN(start.getTime())) {
    return 0
  }
  const diff = Date.now() - start.getTime()
  return Math.max(1, Math.floor(diff / 86400000) + 1)
}
