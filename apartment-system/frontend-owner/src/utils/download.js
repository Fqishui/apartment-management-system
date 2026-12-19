/** 从响应头解析文件名并触发浏览器下载 */
export function saveBlobResponse(response, fallbackName) {
  const disposition = response.headers['content-disposition'] || ''
  let filename = fallbackName

  const utf8Match = disposition.match(/filename\*=UTF-8''([^;]+)/i)
  if (utf8Match) {
    filename = decodeURIComponent(utf8Match[1])
  } else {
    const plainMatch = disposition.match(/filename="?([^";]+)"?/i)
    if (plainMatch) {
      filename = decodeURIComponent(plainMatch[1])
    }
  }

  const blob = new Blob([response.data], {
    type: response.headers['content-type'] || 'application/octet-stream'
  })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  link.remove()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
  return filename
}

/** 生成一次性请求标识，配合后端幂等处理 */
export function newRequestKey(prefix) {
  return `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`
}
