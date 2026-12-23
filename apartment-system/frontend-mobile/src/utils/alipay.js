// 支付宝收银台能力：写入自动提交表单、轮询订单支付结果（H5 端）

/**
 * 手机端 H5 直接把收银台表单提交到当前页面，由支付宝 WAP 收银台接管。
 * 手机浏览器会拦截「接口返回后再 window.open」的新窗口，所以不再开新窗口。
 */
export function openAlipayCashier(payForm) {
  if (!payForm) {
    return false
  }
  if (typeof document !== 'undefined' && document.body) {
    const holder = document.createElement('div')
    holder.style.display = 'none'
    holder.innerHTML = payForm
    document.body.appendChild(holder)
    const form = holder.querySelector('form')
    if (form) {
      form.submit()
      return true
    }
    holder.remove()
  }
  // 非浏览器环境或表单结构异常时回落到新窗口
  if (typeof window === 'undefined' || typeof window.open !== 'function') {
    return false
  }
  const win = window.open('', '_blank')
  if (!win) {
    return false
  }
  win.document.open()
  win.document.write(payForm)
  win.document.close()
  return true
}
