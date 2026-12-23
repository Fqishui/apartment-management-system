<template>
  <view class="home">
    <!-- 顶部实景头图 -->
    <view class="hero" :style="{ paddingTop: statusBarHeight + 12 + 'px' }">
      <image class="hero-img" src="/static/rooms/room-6.jpg" mode="aspectFill" />
      <view class="hero-veil" />

      <view class="hero-top">
        <view class="hero-text">
          <text class="hero-community">住宅公寓服务</text>
          <text class="hero-greet">{{ greeting }}，{{ displayName }}</text>
        </view>
        <view class="avatar" @click="go('/pages/profile/profile')">{{ avatarText }}</view>
      </view>

      <view class="hero-badge">
        <text class="hero-badge-text">{{ auditText }}</text>
      </view>
    </view>

    <view class="body">
      <!-- 在住房屋 -->
      <view class="stay-card" v-if="activeStay">
        <view class="stay-left">
          <text class="stay-label">当前在住</text>
          <text class="stay-title">{{ activeStay.buildingName }} · {{ activeStay.roomNumber }}</text>
          <text class="stay-sub">已入住 {{ stayDays }} 天</text>
        </view>
        <view class="stay-btn" @click="go('/pages/stays/stays')">查看入住</view>
      </view>
      <view class="stay-card" v-else>
        <view class="stay-left">
          <text class="stay-label">当前在住</text>
          <text class="stay-title">暂无在住房屋，去挑一套</text>
          <text class="stay-sub">在线选房，提交申请后物业快速审批</text>
        </view>
        <view class="stay-btn" @click="go('/pages/rooms/rooms')">去找房</view>
      </view>

      <!-- 待缴提醒（仅有待缴账单时出现） -->
      <view class="pay-card" v-if="pendingBillCount > 0">
        <view class="pay-left">
          <text class="pay-title">待缴 {{ pendingBillCount }} 笔 · 合计 ¥{{ pendingBillTotal }}</text>
          <text class="pay-sub">按时缴费，避免影响入住与门禁</text>
        </view>
        <view class="pay-btn" @click="go('/pages/bills/index')">去缴费</view>
      </view>

      <!-- 审批中申请提醒 -->
      <view class="tip-bar" v-if="pendingCount > 0" @click="go('/pages/applications/applications')">
        <text class="tip-text">{{ pendingCount }} 条申请正在审批中</text>
        <text class="tip-arrow">›</text>
      </view>

      <!-- 快捷入口 -->
      <view class="panel">
        <view class="panel-head">
          <text class="panel-title">常用服务</text>
        </view>
        <view class="grid">
          <view class="grid-item" v-for="item in quickItems" :key="item.url" @click="go(item.url)">
            <view class="grid-icon" :style="{ background: item.bg }">{{ item.icon }}</view>
            <text class="grid-text">{{ item.text }}</text>
          </view>
        </view>
      </view>

      <!-- 为你推荐 -->
      <view class="section-head">
        <text class="section-title">为你推荐</text>
        <text class="section-more" @click="go('/pages/rooms/rooms')">更多房源 ›</text>
      </view>
      <scroll-view v-if="recommendRooms.length" scroll-x class="rec-scroll">
        <view class="rec-line">
          <view v-for="room in recommendRooms" :key="room.id" class="rec-card" @click="openRoom(room)">
            <image class="rec-img" :src="roomImage(room)" mode="aspectFill" lazy-load />
            <view class="rec-body">
              <text class="rec-name">{{ room.buildingName }} · {{ room.roomNumber }}</text>
              <text class="rec-meta">{{ roomLayout(room) }} · {{ roomArea(room) }} ㎡</text>
              <view class="rec-foot">
                <text class="rec-rent">{{ roomRent(room) }}</text>
                <text class="rec-unit">元/月</text>
              </view>
            </view>
          </view>
        </view>
      </scroll-view>
      <view v-else class="panel rec-empty muted">暂无推荐房源，可到「找房」看看</view>

      <!-- 最新公告 -->
      <view class="panel notice-panel">
        <view class="panel-head">
          <text class="panel-title">最新公告</text>
          <text class="section-more" @click="go('/pages/notices/notices')">全部 ›</text>
        </view>
        <view v-if="notices.length === 0" class="muted notice-empty">暂无公告</view>
        <view v-for="item in notices" :key="item.id" class="notice-row" @click="openNotice(item.id)">
          <view class="notice-dot" v-if="item.readFlag === 0" />
          <text class="notice-title">{{ item.title }}</text>
          <text class="notice-time">{{ formatDate(item.publishAt) }}</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow, onPullDownRefresh } from '@dcloudio/uni-app'
import {
  getProfile,
  listStays,
  pageNotices,
  pageApplications,
  pageRooms,
  billSummary
} from '@/utils/api'
import { getUser, ensureLogin, updateUser } from '@/utils/auth'
import { formatDate } from '@/utils/format'
import { auditStatusMap, labelOf } from '@/utils/dict'
import { roomImage, roomLayout, roomArea, roomRent } from '@/utils/room'

/** tabBar 页面：只能用 switchTab 跳转 */
const TAB_PAGES = [
  '/pages/index/index',
  '/pages/rooms/rooms',
  '/pages/bills/index',
  '/pages/notices/notices',
  '/pages/profile/profile'
]

const statusBarHeight = ref(20)
const profile = ref(null)
const activeStay = ref(null)
const notices = ref([])
const pendingCount = ref(0)
const recommendRooms = ref([])
const pendingBillCount = ref(0)
const pendingBillTotal = ref('0.00')

const quickItems = [
  { text: '找房', icon: '🏠', bg: '#FBEEE0', url: '/pages/rooms/rooms' },
  { text: '智能推荐', icon: '✨', bg: '#FBF2E2', url: '/pages/recommend/recommend' },
  { text: '门禁授权', icon: '🔐', bg: '#FBEEE0', url: '/pages/access/access' },
  { text: '访客预约', icon: '👥', bg: '#F7EDE2', url: '/pages/resident/visitors' },
  { text: '车辆登记', icon: '🚗', bg: '#FBF2E2', url: '/pages/resident/vehicles' },
  { text: '智能咨询', icon: '💬', bg: '#F7EDE2', url: '/pages/consultation/consultation' }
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

/** 入住天数：按入住时间当天起算，至少 1 天 */
const stayDays = computed(() => {
  const start = activeStay.value?.actualCheckinAt
  if (!start) {
    return 0
  }
  const time = new Date(String(start).replace(/-/g, '/').replace('T', ' ')).getTime()
  if (Number.isNaN(time)) {
    return 0
  }
  return Math.max(1, Math.ceil((Date.now() - time) / 86400000))
})

onShow(async () => {
  if (!ensureLogin()) {
    return
  }
  const info = uni.getSystemInfoSync()
  statusBarHeight.value = info.statusBarHeight || 20
  await Promise.all([
    loadProfile(),
    loadStay(),
    loadNotices(),
    loadPending(),
    loadRecommend(),
    loadBills()
  ])
})

onPullDownRefresh(async () => {
  await Promise.all([
    loadProfile(),
    loadStay(),
    loadNotices(),
    loadPending(),
    loadRecommend(),
    loadBills()
  ])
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
    const page = await pageNotices({ pageNum: 1, pageSize: 2 })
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

/** 推荐房源：复用可申请房源列表接口，取前 3 间 */
async function loadRecommend() {
  try {
    const page = await pageRooms({ useStatus: 'VACANT', pageNum: 1, pageSize: 3 })
    recommendRooms.value = page.list || []
  } catch (e) {
    recommendRooms.value = []
  }
}

/** 待缴提醒：复用缴费中心的汇总接口 */
async function loadBills() {
  try {
    const summary = (await billSummary()) || {}
    pendingBillCount.value = summary.pendingCount || 0
    pendingBillTotal.value = Number(summary.pendingAmount || 0).toFixed(2)
  } catch (e) {
    pendingBillCount.value = 0
    pendingBillTotal.value = '0.00'
  }
}

/** 统一跳转：tabBar 页面走 switchTab，其余用 navigateTo（支持带参路径） */
function go(url) {
  const path = url.split('?')[0]
  if (TAB_PAGES.includes(path)) {
    uni.switchTab({ url: path })
    return
  }
  uni.navigateTo({ url })
}

function openRoom(room) {
  const payload = encodeURIComponent(JSON.stringify(room))
  uni.navigateTo({ url: `/pages/rooms/detail?room=${payload}` })
}

function openNotice(id) {
  uni.navigateTo({ url: `/pages/notices/detail?id=${id}` })
}
</script>

<style scoped>
.home {
  background: #f7f4ef;
  min-height: 100vh;
  padding-bottom: 140rpx;
}

/* ---------- 顶部头图 ---------- */
.hero {
  position: relative;
  min-height: 320rpx;
  padding-left: 32rpx;
  padding-right: 32rpx;
  padding-bottom: 140rpx;
  overflow: hidden;
}

.hero-img {
  position: absolute;
  left: 0;
  top: 0;
  width: 100%;
  height: 100%;
}

.hero-veil {
  position: absolute;
  left: 0;
  top: 0;
  width: 100%;
  height: 100%;
  background: linear-gradient(
    160deg,
    rgba(38, 28, 20, 0.82) 0%,
    rgba(58, 40, 26, 0.6) 50%,
    rgba(120, 72, 34, 0.42) 100%
  );
}

.hero-top {
  position: relative;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding-top: 16rpx;
}

.hero-text {
  flex: 1;
  overflow: hidden;
}

.hero-community {
  display: block;
  font-size: 30rpx;
  font-weight: 600;
  color: #ffffff;
  letter-spacing: 2rpx;
}

.hero-greet {
  display: block;
  margin-top: 14rpx;
  font-size: 40rpx;
  font-weight: 700;
  color: #ffffff;
}

.avatar {
  width: 76rpx;
  height: 76rpx;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.22);
  border: 2rpx solid rgba(255, 255, 255, 0.6);
  color: #ffffff;
  font-size: 30rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.hero-badge {
  position: relative;
  display: inline-flex;
  align-items: center;
  margin-top: 20rpx;
  padding: 8rpx 20rpx;
  border-radius: 999rpx;
  background: rgba(0, 0, 0, 0.28);
}

.hero-badge-text {
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.92);
}

/* ---------- 主体 ---------- */
.body {
  position: relative;
  z-index: 2;
  margin-top: -120rpx;
  padding: 0 24rpx 24rpx;
}

/* 在住房屋 */
.stay-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #ffffff;
  border-radius: 24rpx;
  padding: 28rpx;
  box-shadow: 0 12rpx 30rpx rgba(84, 58, 34, 0.1);
}

.stay-left {
  flex: 1;
  margin-right: 20rpx;
  overflow: hidden;
}

.stay-label {
  display: block;
  font-size: 22rpx;
  color: #a1968a;
}

.stay-title {
  display: block;
  margin-top: 8rpx;
  font-size: 34rpx;
  font-weight: 700;
  color: #2b241c;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.stay-sub {
  display: block;
  margin-top: 10rpx;
  font-size: 23rpx;
  color: #8d8175;
}

.stay-btn {
  flex-shrink: 0;
  padding: 14rpx 28rpx;
  border-radius: 999rpx;
  background: #fdf1e6;
  color: #d9782f;
  font-size: 24rpx;
  font-weight: 600;
}

/* 待缴提醒 */
.pay-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 20rpx;
  padding: 24rpx 28rpx;
  border-radius: 24rpx;
  background: linear-gradient(135deg, #d9782f 0%, #e8974c 100%);
  box-shadow: 0 10rpx 24rpx rgba(217, 120, 47, 0.24);
}

.pay-left {
  flex: 1;
  margin-right: 20rpx;
}

.pay-title {
  display: block;
  font-size: 28rpx;
  font-weight: 700;
  color: #ffffff;
}

.pay-sub {
  display: block;
  margin-top: 8rpx;
  font-size: 21rpx;
  color: rgba(255, 255, 255, 0.82);
}

.pay-btn {
  flex-shrink: 0;
  padding: 12rpx 28rpx;
  border-radius: 999rpx;
  background: #ffffff;
  color: #c96a22;
  font-size: 24rpx;
  font-weight: 600;
}

/* 审批中提醒 */
.tip-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 20rpx;
  padding: 20rpx 24rpx;
  border-radius: 20rpx;
  background: #fdf6ec;
}

.tip-text {
  font-size: 23rpx;
  color: #b07a3c;
}

.tip-arrow {
  font-size: 28rpx;
  color: #cdb59b;
}

/* 通用卡片 */
.panel {
  margin-top: 24rpx;
  padding: 28rpx 24rpx;
  background: #ffffff;
  border-radius: 24rpx;
  box-shadow: 0 8rpx 22rpx rgba(84, 58, 34, 0.05);
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8rpx;
}

.panel-title {
  font-size: 30rpx;
  font-weight: 700;
  color: #2b241c;
}

/* 快捷入口 */
.grid {
  display: flex;
  flex-wrap: wrap;
}

.grid-item {
  width: 33.33%;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 18rpx 0 8rpx;
}

.grid-icon {
  width: 84rpx;
  height: 84rpx;
  border-radius: 26rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 38rpx;
  margin-bottom: 12rpx;
}

.grid-text {
  font-size: 24rpx;
  color: #5b5147;
}

/* 区块标题 */
.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 32rpx 4rpx 16rpx;
}

.section-title {
  font-size: 30rpx;
  font-weight: 700;
  color: #2b241c;
}

.section-more {
  font-size: 23rpx;
  color: #a1968a;
}

/* 推荐房源横滑 */
.rec-scroll {
  white-space: nowrap;
}

.rec-line {
  display: flex;
  width: max-content;
  gap: 20rpx;
  padding-bottom: 6rpx;
}

.rec-card {
  width: 320rpx;
  background: #ffffff;
  border-radius: 24rpx;
  overflow: hidden;
  box-shadow: 0 8rpx 22rpx rgba(84, 58, 34, 0.07);
}

.rec-img {
  width: 100%;
  height: 200rpx;
  background: #f0ebe4;
}

.rec-body {
  padding: 18rpx 20rpx 22rpx;
}

.rec-name {
  display: block;
  font-size: 27rpx;
  font-weight: 600;
  color: #2b241c;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.rec-meta {
  display: block;
  margin-top: 8rpx;
  font-size: 22rpx;
  color: #8d8175;
}

.rec-foot {
  display: flex;
  align-items: baseline;
  margin-top: 12rpx;
}

.rec-rent {
  font-size: 32rpx;
  font-weight: 700;
  color: #d9782f;
}

.rec-unit {
  margin-left: 4rpx;
  font-size: 21rpx;
  color: #d9782f;
}

.rec-empty {
  text-align: center;
  padding: 32rpx 24rpx;
  font-size: 24rpx;
}

/* 公告 */
.notice-panel {
  margin-top: 24rpx;
  padding-bottom: 12rpx;
}

.notice-empty {
  padding: 20rpx 0;
  text-align: center;
}

.notice-row {
  display: flex;
  align-items: center;
  padding: 22rpx 0;
  border-bottom: 1rpx solid #f4efea;
}

.notice-row:last-child {
  border-bottom: none;
}

.notice-dot {
  width: 12rpx;
  height: 12rpx;
  border-radius: 50%;
  background: #d9782f;
  margin-right: 14rpx;
  flex-shrink: 0;
}

.notice-title {
  flex: 1;
  min-width: 0;
  font-size: 27rpx;
  color: #2b241c;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-right: 16rpx;
}

.notice-time {
  flex-shrink: 0;
  font-size: 22rpx;
  color: #a1968a;
}
</style>
