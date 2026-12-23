// 推荐条件 → 房源中心筛选的跨页面传递
// 推荐页与找房页不在同一页面栈（找房是 tabBar 页），用本地缓存传一次即清理

export const PENDING_ROOMS_FILTER_KEY = 'owner_rooms_pending_filter'

export function savePendingRoomsFilter(payload) {
  try {
    uni.setStorageSync(PENDING_ROOMS_FILTER_KEY, payload)
  } catch (e) {
    // 缓存失败时不影响跳转本身
  }
}

/** 读取并清除待应用的筛选条件，避免重复生效 */
export function takePendingRoomsFilter() {
  try {
    const cached = uni.getStorageSync(PENDING_ROOMS_FILTER_KEY)
    if (cached && typeof cached === 'object') {
      uni.removeStorageSync(PENDING_ROOMS_FILTER_KEY)
      return cached
    }
  } catch (e) {
    return null
  }
  return null
}
