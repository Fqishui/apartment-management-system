<template>
  <view class="profile-page">
    <view class="header" :style="{ paddingTop: statusBarHeight + 30 + 'px' }">
      <view class="header-row">
        <view class="avatar">{{ avatarText }}</view>
        <view class="header-info">
          <text class="name">{{ profile.displayName || profile.username || '业主' }}</text>
          <text class="account">账号：{{ profile.username || '-' }}</text>
        </view>
      </view>
      <view class="status-row">
        <status-tag
          :text="labelOf(auditStatusMap, profile.auditStatus)"
          :type="typeOf(auditStatusMap, profile.auditStatus)"
        />
        <text class="phone">{{ profile.phone || '未填写手机号' }}</text>
      </view>
    </view>

    <view class="body">
      <!-- 数据概览 -->
      <view class="stat-card">
        <view class="stat-item" @click="go('/pages/applications/applications', true)">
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

      <!-- 功能入口 -->
      <view class="menu-card">
        <view v-for="item in menus" :key="item.url" class="menu-row" @click="go(item.url, item.tab)">
          <text class="menu-icon">{{ item.icon }}</text>
          <text class="menu-text">{{ item.text }}</text>
          <text class="menu-arrow">›</text>
        </view>
      </view>

      <view class="menu-card">
        <view class="menu-row" @click="goEdit">
          <text class="menu-icon">👤</text>
          <text class="menu-text">基本信息</text>
          <text class="menu-arrow">›</text>
        </view>
      </view>

      <button class="btn logout-btn" @click="handleLogout">退出登录</button>
      <text class="version">住宅公寓管理系统 · 业主端 v1.0.0</text>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { getProfile, listStays, listPermissions, pageApplications } from '@/utils/api'
import { clearAuth, updateUser } from '@/utils/auth'
import { auditStatusMap, labelOf, typeOf } from '@/utils/dict'

const statusBarHeight = ref(20)
const profile = ref({})
const pendingCount = ref(0)
const activeStayCount = ref(0)
const validPermissionCount = ref(0)

const menus = [
  { text: '缴费中心', icon: '🧾', url: '/pages/bills/index', tab: true },
  { text: '缴费记录', icon: '📑', url: '/pages/bills/records' },
  { text: '我的入住', icon: '🛏️', url: '/pages/stays/stays' },
  { text: '可申请房源', icon: '🏢', url: '/pages/rooms/rooms' },
  { text: '门禁授权', icon: '🔐', url: '/pages/access/access' },
  { text: '访客预约', icon: '👥', url: '/pages/resident/visitors' },
  { text: '车辆登记', icon: '🚗', url: '/pages/resident/vehicles' },
  { text: '智能咨询', icon: '💬', url: '/pages/consultation/consultation' },
  { text: '公告通知', icon: '📢', url: '/pages/notices/notices', tab: true }
]

const avatarText = computed(() => {
  const name = profile.value.displayName || profile.value.username || '业'
  return name.slice(0, 1)
})

onShow(() => {
  const info = uni.getSystemInfoSync()
  statusBarHeight.value = info.statusBarHeight || 20
  loadAll()
})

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

function go(url, isTab = false) {
  if (isTab) {
    uni.switchTab({ url })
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
  background: #f5f6fa;
}

.header {
  background: linear-gradient(150deg, #2b6df6, #4f8bff);
  padding: 0 32rpx 40rpx;
  border-bottom-left-radius: 32rpx;
  border-bottom-right-radius: 32rpx;
}

.header-row {
  display: flex;
  align-items: center;
}

.avatar {
  width: 108rpx;
  height: 108rpx;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.24);
  border: 2rpx solid rgba(255, 255, 255, 0.55);
  color: #ffffff;
  font-size: 42rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.header-info {
  flex: 1;
  margin-left: 24rpx;
}

.name {
  display: block;
  font-size: 36rpx;
  font-weight: 700;
  color: #ffffff;
}

.account {
  display: block;
  margin-top: 8rpx;
  font-size: 23rpx;
  color: rgba(255, 255, 255, 0.82);
}

.status-row {
  display: flex;
  align-items: center;
  margin-top: 24rpx;
}

.phone {
  margin-left: 16rpx;
  font-size: 23rpx;
  color: rgba(255, 255, 255, 0.85);
}

.body {
  padding: 24rpx;
}

.stat-card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 28rpx 0;
  display: flex;
  align-items: center;
  margin-top: -60rpx;
  box-shadow: 0 10rpx 26rpx rgba(31, 36, 48, 0.08);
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
  color: #2b6df6;
}

.stat-label {
  margin-top: 8rpx;
  font-size: 22rpx;
  color: #8a90a2;
}

.stat-line {
  width: 1rpx;
  height: 48rpx;
  background: #eef0f5;
}

.menu-card {
  background: #ffffff;
  border-radius: 20rpx;
  margin-top: 24rpx;
  padding: 0 26rpx;
}

.menu-row {
  display: flex;
  align-items: center;
  padding: 28rpx 0;
  border-bottom: 1rpx solid #f4f5f9;
}

.menu-row:last-child {
  border-bottom: none;
}

.menu-icon {
  font-size: 34rpx;
  margin-right: 20rpx;
}

.menu-text {
  flex: 1;
  font-size: 28rpx;
}

.menu-arrow {
  color: #c4c9d6;
  font-size: 32rpx;
}

.logout-btn {
  margin-top: 32rpx;
  background: #ffffff;
  color: #e5484d;
  font-size: 28rpx;
  box-shadow: 0 6rpx 20rpx rgba(31, 36, 48, 0.04);
}

.version {
  display: block;
  margin-top: 28rpx;
  text-align: center;
  font-size: 21rpx;
  color: #b6bccb;
}
</style>
