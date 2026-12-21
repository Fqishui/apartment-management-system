<template>
  <view class="home">
    <!-- 顶部渐变头部 -->
    <view class="header" :style="{ paddingTop: statusBarHeight + 24 + 'px' }">
      <view class="header-row">
        <view>
          <text class="hello">{{ greeting }}，{{ displayName }}</text>
          <text class="hello-sub">{{ auditText }}</text>
        </view>
        <view class="avatar" @click="go('/pages/profile/profile', true)">{{ avatarText }}</view>
      </view>

      <!-- 当前入住卡片 -->
      <view class="stay-card" v-if="activeStay">
        <view class="row-between">
          <text class="stay-title">{{ activeStay.buildingName }} · {{ activeStay.roomNumber }}</text>
          <status-tag text="入住中" type="success" />
        </view>
        <text class="stay-sub">入住时间 {{ formatDateTime(activeStay.actualCheckinAt) }}</text>
        <view class="stay-links">
          <text class="stay-link" @click="go('/pages/stays/stays')">入住详情</text>
          <text class="stay-link" @click="go('/pages/access/access')">门禁授权</text>
          <text class="stay-link" @click="go('/pages/resident/visitors')">访客预约</text>
        </view>
      </view>
      <view class="stay-card empty-stay" v-else>
        <text class="stay-title">尚未入住</text>
        <text class="stay-sub">挑选心仪房源，提交入住申请</text>
        <view class="stay-links">
          <text class="stay-link" @click="go('/pages/rooms/rooms')">查看可申请房源 →</text>
        </view>
      </view>
    </view>

    <view class="body">
      <!-- 待办提醒 -->
      <view class="notice-bar" v-if="pendingCount > 0" @click="go('/pages/applications/applications', true)">
        <text class="notice-bar-icon">📌</text>
        <text class="notice-bar-text">你有 {{ pendingCount }} 条申请正在审批中</text>
        <text class="notice-bar-arrow">›</text>
      </view>

      <!-- 快捷入口 -->
      <view class="card">
        <view class="card-title">
          <text>常用服务</text>
        </view>
        <view class="grid">
          <view class="grid-item" v-for="item in quickItems" :key="item.url" @click="go(item.url)">
            <view class="grid-icon" :style="{ background: item.bg }">{{ item.icon }}</view>
            <text class="grid-text">{{ item.text }}</text>
          </view>
        </view>
      </view>

      <!-- 最新公告 -->
      <view class="card">
        <view class="card-title">
          <text>最新公告</text>
          <text class="more" @click="go('/pages/notices/notices', true)">全部 ›</text>
        </view>
        <view v-if="notices.length === 0" class="muted notice-empty">暂无公告</view>
        <view v-for="item in notices" :key="item.id" class="notice-row" @click="openNotice(item.id)">
          <view class="notice-dot" v-if="item.readFlag === 0" />
          <view class="notice-main">
            <text class="notice-title">{{ item.title }}</text>
            <text class="notice-time">{{ formatDate(item.publishAt) }}</text>
          </view>
          <text class="notice-arrow">›</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow, onPullDownRefresh } from '@dcloudio/uni-app'
import { getProfile, listStays, pageNotices, pageApplications } from '@/utils/api'
import { getUser, ensureLogin, updateUser } from '@/utils/auth'
import { formatDateTime, formatDate } from '@/utils/format'
import { auditStatusMap, labelOf } from '@/utils/dict'

const statusBarHeight = ref(20)
const profile = ref(null)
const activeStay = ref(null)
const notices = ref([])
const pendingCount = ref(0)

const quickItems = [
  { text: '房源申请', icon: '🏢', bg: '#eaf1ff', url: '/pages/rooms/rooms' },
  { text: '智能推荐', icon: '✨', bg: '#eef2ff', url: '/pages/recommend/recommend' },
  { text: '我的入住', icon: '🛏️', bg: '#e8f7ee', url: '/pages/stays/stays' },
  { text: '门禁授权', icon: '🔐', bg: '#fff4e5', url: '/pages/access/access' },
  { text: '访客预约', icon: '👥', bg: '#f3ecff', url: '/pages/resident/visitors' },
  { text: '车辆登记', icon: '🚗', bg: '#e6f6fb', url: '/pages/resident/vehicles' },
  { text: '智能咨询', icon: '💬', bg: '#fdecec', url: '/pages/consultation/consultation' }
]

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '凌晨好'
  if (hour < 12) return '上午好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const displayName = computed(
  () => profile.value?.displayName || getUser()?.displayName || getUser()?.username || '业主'
)

const avatarText = computed(() => displayName.value.slice(0, 1))

const auditText = computed(() => {
  const status = profile.value?.auditStatus
  if (!status) {
    return '欢迎回到社区'
  }
  if (status === 'APPROVED') {
    return '身份已认证 · 可使用全部服务'
  }
  return `账号${labelOf(auditStatusMap, status)} · 暂不能提交入住申请`
})

onShow(async () => {
  if (!ensureLogin()) {
    return
  }
  const info = uni.getSystemInfoSync()
  statusBarHeight.value = info.statusBarHeight || 20
  await Promise.all([loadProfile(), loadStay(), loadNotices(), loadPending()])
})

onPullDownRefresh(async () => {
  await Promise.all([loadProfile(), loadStay(), loadNotices(), loadPending()])
  uni.stopPullDownRefresh()
})

async function loadProfile() {
  try {
    profile.value = await getProfile()
    updateUser({ displayName: profile.value.displayName, auditStatus: profile.value.auditStatus })
  } catch (e) {
    // 令牌失效时请求层已处理
  }
}

async function loadStay() {
  try {
    const list = await listStays({ stayStatus: 'ACTIVE' })
    activeStay.value = list && list.length ? list[0] : null
  } catch (e) {
    activeStay.value = null
  }
}

async function loadNotices() {
  try {
    const page = await pageNotices({ pageNum: 1, pageSize: 3 })
    notices.value = page.list || []
  } catch (e) {
    notices.value = []
  }
}

async function loadPending() {
  try {
    const page = await pageApplications({ pageNum: 1, pageSize: 1, applicationStatus: 'SUBMITTED' })
    pendingCount.value = page.total || 0
  } catch (e) {
    pendingCount.value = 0
  }
}

function go(url, isTab = false) {
  if (isTab) {
    uni.switchTab({ url })
    return
  }
  uni.navigateTo({ url })
}

function openNotice(id) {
  uni.navigateTo({ url: `/pages/notices/detail?id=${id}` })
}
</script>

<style scoped>
.home {
  background: #f5f6fa;
}

.header {
  background: linear-gradient(150deg, #2b6df6 0%, #4f8bff 55%, #6f9dff 100%);
  padding: 0 32rpx 32rpx;
  border-bottom-left-radius: 32rpx;
  border-bottom-right-radius: 32rpx;
}

.header-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 28rpx;
}

.hello {
  display: block;
  color: #ffffff;
  font-size: 38rpx;
  font-weight: 700;
}

.hello-sub {
  display: block;
  margin-top: 8rpx;
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.82);
}

.avatar {
  width: 76rpx;
  height: 76rpx;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.24);
  color: #ffffff;
  font-size: 30rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 2rpx solid rgba(255, 255, 255, 0.5);
}

.stay-card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 26rpx 28rpx;
  box-shadow: 0 10rpx 24rpx rgba(20, 50, 110, 0.12);
}

.empty-stay .stay-title {
  color: #1f2430;
}

.stay-title {
  font-size: 32rpx;
  font-weight: 600;
}

.stay-sub {
  display: block;
  margin-top: 10rpx;
  font-size: 24rpx;
  color: #8a90a2;
}

.stay-links {
  display: flex;
  gap: 24rpx;
  margin-top: 20rpx;
  padding-top: 20rpx;
  border-top: 1rpx solid #eef0f5;
}

.stay-link {
  font-size: 24rpx;
  color: #2b6df6;
}

.body {
  padding: 24rpx 24rpx 40rpx;
}

.notice-bar {
  display: flex;
  align-items: center;
  background: #fff7e8;
  border-radius: 16rpx;
  padding: 20rpx 24rpx;
  margin-bottom: 24rpx;
}

.notice-bar-icon {
  margin-right: 12rpx;
}

.notice-bar-text {
  flex: 1;
  font-size: 24rpx;
  color: #b45309;
}

.notice-bar-arrow {
  color: #d97706;
  font-size: 30rpx;
}

.grid {
  display: flex;
  flex-wrap: wrap;
}

.grid-item {
  width: 33.33%;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 16rpx 0;
}

.grid-icon {
  width: 84rpx;
  height: 84rpx;
  border-radius: 24rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 38rpx;
  margin-bottom: 12rpx;
}

.grid-text {
  font-size: 24rpx;
  color: #4a5163;
}

.more {
  font-size: 24rpx;
  color: #8a90a2;
  font-weight: 400;
}

.notice-empty {
  padding: 20rpx 0;
  text-align: center;
}

.notice-row {
  display: flex;
  align-items: center;
  padding: 18rpx 0;
  border-bottom: 1rpx solid #f2f4f8;
}

.notice-row:last-child {
  border-bottom: none;
}

.notice-dot {
  width: 12rpx;
  height: 12rpx;
  border-radius: 50%;
  background: #e5484d;
  margin-right: 14rpx;
  flex-shrink: 0;
}

.notice-main {
  flex: 1;
  overflow: hidden;
}

.notice-title {
  display: block;
  font-size: 27rpx;
  color: #1f2430;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.notice-time {
  display: block;
  margin-top: 6rpx;
  font-size: 22rpx;
  color: #9aa1b3;
}

.notice-arrow {
  color: #c4c9d6;
  font-size: 30rpx;
  margin-left: 12rpx;
}
</style>
