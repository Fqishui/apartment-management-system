// 支付宝收银台能力：写入自动提交表单、轮询订单支付结果（H5 端）

/**
 * 把后端返回的收银台表单 HTML 写入新窗口，由其自动提交到支付宝。
 * 返回 false 表示新窗口被浏览器拦截。
 */
export function openAlipayCashier(payForm) {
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
