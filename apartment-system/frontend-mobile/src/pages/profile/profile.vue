<template>
  <view class="profile-page">
    <!-- 顶部用户卡 -->
    <view class="hero" :style="{ paddingTop: statusBarHeight + 20 + 'px' }">
      <image class="hero-img" src="/static/rooms/room-6.jpg" mode="aspectFill" />
      <view class="hero-veil" />

      <view class="hero-inner">
        <view class="hero-row">
          <view class="avatar">{{ avatarText }}</view>
          <view class="hero-info">
            <text class="name">{{ profile.displayName || profile.username || '业主' }}</text>
            <text class="phone">{{ maskPhone(profile.phone) }}</text>
          </view>
          <view class="edit-btn" @click="goEdit">编辑</view>
        </view>

        <view class="status-pill" :class="`status-pill--${statusKey}`">
          <text class="status-dot" />
          <text class="status-text">{{ labelOf(auditStatusMap, profile.auditStatus) }}</text>
        </view>
      </view>
    </view>

    <view class="body">
      <!-- 数据概览 -->
      <view class="stat-card">
        <view class="stat-item" @click="go('/pages/applications/applications')">
          <text class="stat-value">{{ pendingCount }}</text>
          <text class="stat-label">审批中申请</text>
        </view>
        <view class="stat-line" />
        <view class="stat-item" @click="go('/pages/stays/stays')">
          <text class="stat-value">{{ activeStayCount }}</text>
          <text class="stat-label">入住中房源</text>
        </view>
        <view class="stat-line" />
        <view class="stat-item" @click="go('/pages/access/access')">
          <text class="stat-value">{{ validPermissionCount }}</text>
          <text class="stat-label">有效门禁</text>
        </view>
      </view>

      <!-- 功能分组 -->
      <view v-for="group in groups" :key="group.title" class="group">
        <text class="group-title">{{ group.title }}</text>
        <view class="group-card">
          <view v-for="item in group.items" :key="item.url" class="menu-row" @click="go(item.url)">
            <view class="menu-icon" :style="{ background: item.bg }">{{ item.icon }}</view>
            <text class="menu-text">{{ item.text }}</text>
            <text class="menu-arrow">›</text>
          </view>
        </view>
      </view>

      <button class="logout-btn" @click="handleLogout">退出登录</button>
      <text class="version">住宅公寓管理系统 · 业主端 v1.0.0</text>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { getProfile, listStays, listPermissions, pageApplications } from '@/utils/api'
import { clearAuth, updateUser } from '@/utils/auth'
import { auditStatusMap, labelOf } from '@/utils/dict'

/** tabBar 页面：只能用 switchTab 跳转 */
const TAB_PAGES = [
  '/pages/index/index',
  '/pages/rooms/rooms',
  '/pages/bills/index',
  '/pages/notices/notices',
  '/pages/profile/profile'
]

const statusBarHeight = ref(20)
const profile = ref({})
const pendingCount = ref(0)
const activeStayCount = ref(0)
const validPermissionCount = ref(0)

const groups = [
  {
    title: '我的房屋',
    items: [
      { text: '我的入住', icon: '🛏️', bg: '#FBEEE0', url: '/pages/stays/stays' },
      { text: '我的申请', icon: '📋', bg: '#F7EDE2', url: '/pages/applications/applications' }
    ]
  },
  {
    title: '费用',
    items: [
      { text: '缴费中心', icon: '🧾', bg: '#FBEEE0', url: '/pages/bills/index' },
      { text: '缴费记录', icon: '📑', bg: '#F7EDE2', url: '/pages/bills/records' }
    ]
  },
  {
    title: '生活',
    items: [
      { text: '门禁授权', icon: '🔐', bg: '#FBEEE0', url: '/pages/access/access' },
      { text: '访客预约', icon: '👥', bg: '#F7EDE2', url: '/pages/resident/visitors' },
      { text: '车辆登记', icon: '🚗', bg: '#FBEEE0', url: '/pages/resident/vehicles' },
      { text: '智能咨询', icon: '💬', bg: '#F7EDE2', url: '/pages/consultation/consultation' }
    ]
  },
  {
    title: '其他',
    items: [
      { text: '个人资料', icon: '👤', bg: '#F7EDE2', url: '/pages/profile/edit' },
      { text: '公告通知', icon: '📢', bg: '#FBEEE0', url: '/pages/notices/notices' }
    ]
  }
]

const avatarText = computed(() => {
  const name = profile.value.displayName || profile.value.username || '业'
  return name.slice(0, 1)
})

/** 认证状态配色：待审核/已认证/未通过 */
const statusKey = computed(() => {
  const status = profile.value.auditStatus
  if (status === 'APPROVED') return 'approved'
  if (status === 'REJECTED') return 'rejected'
  return 'pending'
})

onShow(() => {
  const info = uni.getSystemInfoSync()
  statusBarHeight.value = info.statusBarHeight || 20
  loadAll()
})

/** 手机号掩码：138****8888 */
function maskPhone(phone) {
  const text = String(phone || '')
  if (!text) {
    return '未填写手机号'
  }
  if (text.length < 7) {
    return text
  }
  return `${text.slice(0, 3)}****${text.slice(-4)}`
}

async function loadAll() {
  try {
    profile.value = await getProfile()
    updateUser({ displayName: profile.value.displayName })
  } catch (e) {
    // 请求层已提示
  }
  try {
    const stays = await listStays({ stayStatus: 'ACTIVE' })
    activeStayCount.value = stays.length
  } catch (e) {
    activeStayCount.value = 0
  }
  try {
    const pending = await pageApplications({ pageNum: 1, pageSize: 1, applicationStatus: 'SUBMITTED' })
    pendingCount.value = pending.total || 0
  } catch (e) {
    pendingCount.value = 0
  }
  try {
    const permissions = await listPermissions()
    validPermissionCount.value = permissions.filter((item) => item.permissionStatus === 'VALID').length
  } catch (e) {
    validPermissionCount.value = 0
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

function goEdit() {
  uni.navigateTo({ url: '/pages/profile/edit' })
}

function handleLogout() {
  uni.showModal({
    title: '退出登录',
    content: '确认退出当前账号？',
    success: (res) => {
      if (!res.confirm) {
        return
      }
      clearAuth()
      uni.reLaunch({ url: '/pages/login/login' })
    }
  })
}
</script>

<style scoped>
.profile-page {
  background: #f7f4ef;
  min-height: 100vh;
  padding-bottom: 140rpx;
}

/* ---------- 顶部用户卡 ---------- */
.hero {
  position: relative;
  min-height: 300rpx;
  padding-left: 32rpx;
  padding-right: 32rpx;
  padding-bottom: 130rpx;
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
    155deg,
    rgba(48, 32, 20, 0.84) 0%,
    rgba(96, 56, 24, 0.62) 55%,
    rgba(140, 82, 36, 0.44) 100%
  );
}

.hero-inner {
  position: relative;
  padding-top: 20rpx;
}

.hero-row {
  display: flex;
  align-items: center;
}

.avatar {
  width: 112rpx;
  height: 112rpx;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.22);
  border: 2rpx solid rgba(255, 255, 255, 0.6);
  color: #ffffff;
  font-size: 44rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.hero-info {
  flex: 1;
  margin-left: 24rpx;
  overflow: hidden;
}

.name {
  display: block;
  font-size: 38rpx;
  font-weight: 700;
  color: #ffffff;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.phone {
  display: block;
  margin-top: 10rpx;
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.82);
}

.edit-btn {
  flex-shrink: 0;
  padding: 10rpx 24rpx;
  border-radius: 999rpx;
  border: 1rpx solid rgba(255, 255, 255, 0.5);
  color: #ffffff;
  font-size: 23rpx;
}

.status-pill {
  display: inline-flex;
  align-items: center;
  margin-top: 24rpx;
  padding: 8rpx 20rpx;
  border-radius: 999rpx;
}

.status-dot {
  width: 10rpx;
  height: 10rpx;
  border-radius: 50%;
  margin-right: 10rpx;
  background: currentColor;
}

.status-text {
  font-size: 22rpx;
  color: inherit;
}

.status-pill--approved {
  background: rgba(255, 255, 255, 0.22);
  color: #f6f2e8;
}

.status-pill--pending {
  background: rgba(255, 255, 255, 0.2);
  color: #ffe0b0;
}

.status-pill--rejected {
  background: rgba(255, 255, 255, 0.2);
  color: #ffd2c8;
}

/* ---------- 主体 ---------- */
.body {
  position: relative;
  z-index: 2;
  margin-top: -110rpx;
  padding: 0 24rpx;
}

.stat-card {
  display: flex;
  align-items: center;
  background: #ffffff;
  border-radius: 24rpx;
  padding: 28rpx 0;
  box-shadow: 0 12rpx 30rpx rgba(84, 58, 34, 0.1);
}

.stat-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.stat-value {
  font-size: 38rpx;
  font-weight: 700;
  color: #d9782f;
}

.stat-label {
  margin-top: 8rpx;
  font-size: 22rpx;
  color: #8d8175;
}

.stat-line {
  width: 1rpx;
  height: 48rpx;
  background: #f2ece5;
}

/* 分组列表 */
.group {
  margin-top: 28rpx;
}

.group-title {
  display: block;
  margin: 0 8rpx 14rpx;
  font-size: 24rpx;
  color: #a1968a;
}

.group-card {
  background: #ffffff;
  border-radius: 24rpx;
  padding: 0 26rpx;
  box-shadow: 0 8rpx 22rpx rgba(84, 58, 34, 0.05);
}

.menu-row {
  display: flex;
  align-items: center;
  padding: 26rpx 0;
  border-bottom: 1rpx solid #f5f0ea;
}

.menu-row:last-child {
  border-bottom: none;
}

.menu-icon {
  width: 64rpx;
  height: 64rpx;
  border-radius: 20rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 30rpx;
  margin-right: 20rpx;
}

.menu-text {
  flex: 1;
  font-size: 28rpx;
  color: #2b241c;
}

.menu-arrow {
  color: #c9bfb4;
  font-size: 32rpx;
}

/* 退出登录 */
.logout-btn {
  margin-top: 36rpx;
  height: 88rpx;
  line-height: 88rpx;
  border-radius: 24rpx;
  background: #ffffff;
  color: #c25c33;
  font-size: 28rpx;
  box-shadow: 0 8rpx 22rpx rgba(84, 58, 34, 0.05);
}

.version {
  display: block;
  margin-top: 28rpx;
  text-align: center;
  font-size: 21rpx;
  color: #bdb3a8;
}
</style>
