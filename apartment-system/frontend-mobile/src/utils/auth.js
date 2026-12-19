// 登录态存取：令牌与业主基本信息统一放在本地缓存

const TOKEN_KEY = 'apartment_owner_token'
const USER_KEY = 'apartment_owner_user'

export function getToken() {
  return uni.getStorageSync(TOKEN_KEY) || ''
}

export function getUser() {
  return uni.getStorageSync(USER_KEY) || null
}

export function setAuth(loginResult) {
  uni.setStorageSync(TOKEN_KEY, loginResult.token)
  uni.setStorageSync(USER_KEY, {
    accountId: loginResult.accountId,
    username: loginResult.username,
    displayName: loginResult.displayName,
    role: loginResult.role,
    auditStatus: loginResult.auditStatus
  })
}

export function updateUser(patch) {
  const user = getUser() || {}
  uni.setStorageSync(USER_KEY, { ...user, ...patch })
}

export function clearAuth() {
  uni.removeStorageSync(TOKEN_KEY)
  uni.removeStorageSync(USER_KEY)
}

/** 当前页面路由，用于跳转判断 */
function currentRoute() {
  const pages = getCurrentPages()
  if (!pages.length) {
    return ''
  }
  return pages[pages.length - 1].route || ''
}

/** 未登录时跳登录页，已在登录/注册页则不打扰 */
let redirecting = false

export function ensureLogin() {
  if (getToken()) {
    redirecting = false
    return true
  }
  const route = currentRoute()
  if (route === 'pages/login/login' || route === 'pages/register/register') {
    return false
  }
  if (!redirecting) {
    redirecting = true
    // onLaunch 阶段页面栈尚未就绪，延后跳转并忽略跳转失败，避免未处理的 Promise 异常
    setTimeout(() => {
      uni.reLaunch({
        url: '/pages/login/login',
        fail: () => {
          redirecting = false
        }
      })
    }, 0)
  }
  return false
}

/** 登录失效统一跳转 */
export function redirectToLogin() {
  if (redirecting) {
    return
  }
  redirecting = true
  clearAuth()
  uni.reLaunch({
    url: '/pages/login/login',
    fail: () => {
      redirecting = false
    }
  })
}
