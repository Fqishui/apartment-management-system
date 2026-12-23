// 支付宝收银台能力：在当页提交收银台表单、回跳后确认订单结果

/**
 * 直接把后端返回的收银台表单提交到当前页面。
 * 浏览器会拦截「接口返回后再 window.open」的新窗口，整页跳转更可靠；
 * 支付完成后由支付宝 return_url 回到账单页。
 */
export function openAlipayCashier(payForm) {
  if (!payForm || typeof document === 'undefined' || !document.body) {
    return false
  }
  const holder = document.createElement('div')
  holder.style.display = 'none'
  holder.innerHTML = payForm
  document.body.appendChild(holder)
  const form = holder.querySelector('form')
  if (!form) {
    holder.remove()
    return false
  }
  form.submit()
  return true
}

const PENDING_ORDER_KEY = 'owner_pending_alipay_order'

/** 跳转前记住订单号，回到账单页后据此确认支付结果 */
export function rememberPendingOrder(orderNo) {
  try {
    sessionStorage.setItem(PENDING_ORDER_KEY, orderNo)
  } catch (e) {
    // 无 sessionStorage 时忽略，最多影响回跳后的自动刷新
  }
}

/** 取出并清除待确认订单号，避免重复提示 */
export function takePendingOrder() {
  try {
    const value = sessionStorage.getItem(PENDING_ORDER_KEY)
    if (value) {
      sessionStorage.removeItem(PENDING_ORDER_KEY)
    }
    return value
  } catch (e) {
    return null
  }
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
      // 单次查询失败忽略，继续下一轮
    }
  }
  return false
}
