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
  // 后端时间可能形如 2026-03-02T09:30:00，需先去掉 T 再替换分隔符，否则日期解析失败
  const normalized = String(value).replace('T', ' ').replace(/-/g, '/')
  const start = new Date(normalized)
  if (Number.isNaN(start.getTime())) {
    return 0
  }
  const diff = Date.now() - start.getTime()
  return Math.max(1, Math.floor(diff / 86400000) + 1)
}
