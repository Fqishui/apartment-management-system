// 日期处理：统计默认区间与趋势补点

export function formatDate(date) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

/** 默认统计区间：近 12 个月，保证演示数据可见 */
export function defaultRange() {
  const end = new Date()
  const start = new Date()
  start.setFullYear(start.getFullYear() - 1)
  return { startDate: formatDate(start), endDate: formatDate(end) }
}

/** 后端趋势只返回有申请的日期，这里补齐区间内的空白天，避免曲线断点 */
export function fillTrend(list, startDate, endDate) {
  if (!startDate || !endDate) {
    return list || []
  }
  const map = new Map((list || []).map((item) => [item.statDate, item]))
  const result = []
  const cursor = new Date(`${startDate}T00:00:00`)
  const end = new Date(`${endDate}T00:00:00`)
  while (cursor <= end) {
    const key = formatDate(cursor)
    const item = map.get(key)
    result.push(item || { statDate: key, submitted: 0, approved: 0, completed: 0 })
    cursor.setDate(cursor.getDate() + 1)
  }
  return result
}
