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

/**
 * 轮询订单状态，直到支付成功或超时。
 * @param {string} orderNo 订单号
 * @param {(orderNo: string) => Promise<any>} fetchStatus 状态查询方法
 * @param {{interval?: number, maxTimes?: number}} [options] 间隔与最大次数
 * @returns {Promise<boolean>} 是否已支付
 */
export async function pollOrderPaid(orderNo, fetchStatus, options = {}) {
  const interval = options.interval ?? 2000
  const maxTimes = options.maxTimes ?? 30
  for (let i = 0; i < maxTimes; i += 1) {
    await new Promise((resolve) => setTimeout(resolve, interval))
    try {
      const data = await fetchStatus(orderNo)
      if (data && data.orderStatus === 'PAID') {
        return true
      }
    } catch (e) {
      // 单次查询失败继续轮询
    }
  }
  return false
}
