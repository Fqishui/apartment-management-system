<template>
  <view class="page-body">
    <view class="hero">
      <image class="hero-img" src="/static/life/notice-1.jpg" mode="aspectFill" />
      <view class="hero-veil" />
      <view class="hero-inner">
        <text class="hero-eyebrow">COMMUNITY NOTICES</text>
        <text class="hero-title">公告通知</text>
        <text class="hero-sub">社区通知、服务安排与重要事项都在这里</text>

        <view class="hero-stats">
          <view class="hero-stat">
            <text class="stat-num">{{ total }}</text>
            <text class="stat-label">公告总数</text>
          </view>
          <view class="hero-stat">
            <text class="stat-num is-warm">{{ unreadCount }}</text>
            <text class="stat-label">未读</text>
          </view>
        </view>
      </view>
    </view>

    <view v-if="featured" class="feature-card" @click="openDetail(featured.id)">
      <image class="feature-img" :src="coverOf(featured)" mode="aspectFill" />
      <view class="feature-veil" />
      <view v-if="featured.readFlag === 0" class="feature-flag">未读</view>
      <view class="feature-body">
        <text class="feature-title">{{ featured.title }}</text>
        <text class="feature-meta">
          {{ formatDateTime(featured.publishAt) }} · {{ featured.publisherName || '物业服务中心' }}
        </text>
      </view>
    </view>

    <view
      v-for="item in restNotices"
      :key="item.id"
      class="notice-row"
      @click="openDetail(item.id)"
    >
      <image class="row-thumb" :src="coverOf(item)" mode="aspectFill" />

      <view class="row-main">
        <view class="row-title-line">
          <view v-if="item.readFlag === 0" class="unread-dot" />
          <text class="row-title">{{ item.title }}</text>
        </view>

        <text class="row-preview">{{ preview(item.content) }}</text>

        <view class="row-foot">
          <text class="row-time">{{ formatDateTime(item.publishAt) }}</text>
          <text class="row-publisher">{{ item.publisherName || '物业服务中心' }}</text>
        </view>
      </view>
    </view>

    <list-skeleton v-if="loading && notices.length === 0" :rows="3" />
    <empty-block
      v-else-if="!loading && loadError"
      text="公告加载失败，检查网络后重试"
      icon="⚠️"
    >
      <view class="retry-btn" @click="reload">重新加载</view>
    </empty-block>
    <empty-block v-else-if="!loading && notices.length === 0" text="暂无公告" icon="📢" />
    <view v-if="loading && notices.length > 0" class="loading-text">加载中…</view>
    <view v-else-if="notices.length > 0 && notices.length >= total" class="loading-text">没有更多了</view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import { pageNotices } from '@/utils/api'
import { formatDateTime } from '@/utils/format'

const notices = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 10
const loading = ref(false)
/** 首屏请求失败标记：展示重试态而不是空列表 */
const loadError = ref(false)

const unreadCount = computed(() => notices.value.filter(item => item.readFlag === 0).length)
const featured = computed(() => notices.value[0] || null)
const restNotices = computed(() => notices.value.slice(1))

onShow(() => {
  reload()
})

onPullDownRefresh(async () => {
  await reload()
  uni.stopPullDownRefresh()
})

onReachBottom(() => {
  if (notices.value.length < total.value && !loading.value) {
    pageNum.value += 1
    loadNotices()
  }
})

/** 按公告 id 稳定分配两张公告栏实景图 */
function coverOf(item) {
  const raw = Number(item && item.id)
  const id = Number.isFinite(raw) ? Math.abs(Math.trunc(raw)) : 0
  return `/static/life/notice-${id % 2 === 0 ? 2 : 1}.jpg`
}

function preview(content) {
  if (!content) {
    return '点击查看公告详情'
  }
  const text = String(content).replace(/\s+/g, ' ')
  return text.length > 52 ? `${text.slice(0, 52)}…` : text
}

async function reload() {
  pageNum.value = 1
  notices.value = []
  total.value = 0
  await loadNotices()
}

async function loadNotices() {
  if (loading.value) {
    return
  }
  loading.value = true
  try {
    const page = await pageNotices({ pageNum: pageNum.value, pageSize })
    loadError.value = false
    total.value = page.total || 0
    notices.value = pageNum.value === 1 ? page.list || [] : notices.value.concat(page.list || [])
  } catch (e) {
    // 首屏失败时展示重试态，请求层已有 toast 提示
    loadError.value = notices.value.length === 0
  } finally {
    loading.value = false
  }
}

function openDetail(id) {
  uni.navigateTo({ url: `/pages/notices/detail?id=${id}` })
}
</script>

<style scoped>
/* 头图 */
.hero {
  position: relative;
  overflow: hidden;
  height: 300rpx;
  margin-bottom: 24rpx;
  border-radius: 24rpx;
  background: #4a3b30;
  box-shadow: 0 16rpx 32rpx rgba(40, 30, 22, 0.16);
}

.hero-img {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
}

.hero-veil {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: linear-gradient(100deg, rgba(38, 26, 18, 0.88) 0%, rgba(52, 34, 22, 0.6) 52%, rgba(52, 34, 22, 0.2) 100%);
}

.hero-inner {
  position: relative;
  display: flex;
  height: 100%;
  flex-direction: column;
  justify-content: center;
  padding: 0 32rpx;
}

.hero-eyebrow {
  font-size: 19rpx;
  font-weight: 700;
  letter-spacing: 3rpx;
  color: rgba(255, 255, 255, 0.68);
}

.hero-title {
  margin-top: 8rpx;
  font-size: 44rpx;
  font-weight: 700;
  color: #ffffff;
  letter-spacing: 1rpx;
}

.hero-sub {
  margin-top: 10rpx;
  font-size: 23rpx;
  line-height: 1.6;
  color: rgba(255, 255, 255, 0.8);
}

.hero-stats {
  display: flex;
  margin-top: 24rpx;
  gap: 48rpx;
}

.hero-stat {
  display: flex;
  flex-direction: column;
}

.stat-num {
  font-size: 36rpx;
  font-weight: 700;
  color: #ffffff;
  line-height: 1.2;
}

.stat-num.is-warm {
  color: #ffc689;
}

.stat-label {
  margin-top: 2rpx;
  font-size: 19rpx;
  color: rgba(255, 255, 255, 0.64);
}

/* 置顶大卡 */
.feature-card {
  position: relative;
  overflow: hidden;
  height: 340rpx;
  margin-bottom: 20rpx;
  border-radius: 24rpx;
  background: #d8ccbe;
  box-shadow: 0 10rpx 26rpx rgba(28, 42, 68, 0.1);
}

.feature-img {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
}

.feature-veil {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: linear-gradient(180deg, rgba(18, 14, 10, 0.06) 30%, rgba(18, 14, 10, 0.82) 100%);
}

.feature-flag {
  position: absolute;
  top: 22rpx;
  left: 22rpx;
  padding: 4rpx 18rpx;
  border-radius: 999rpx;
  background: linear-gradient(135deg, #ec6a5f, #d94a3f);
  color: #ffffff;
  font-size: 20rpx;
  font-weight: 600;
}

.feature-body {
  position: absolute;
  right: 28rpx;
  bottom: 26rpx;
  left: 28rpx;
}

.feature-title {
  display: -webkit-box;
  overflow: hidden;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  color: #ffffff;
  font-size: 33rpx;
  font-weight: 700;
  line-height: 1.45;
}

.feature-meta {
  display: block;
  margin-top: 10rpx;
  color: rgba(255, 255, 255, 0.76);
  font-size: 21rpx;
}

/* 列表行 */
.notice-row {
  display: flex;
  margin-bottom: 18rpx;
  padding: 18rpx;
  border-radius: 20rpx;
  background: #ffffff;
  box-shadow: 0 6rpx 20rpx rgba(31, 36, 48, 0.04);
}

.row-thumb {
  width: 176rpx;
  height: 148rpx;
  flex-shrink: 0;
  margin-right: 20rpx;
  border-radius: 16rpx;
  background: #eef1f6;
}

.row-main {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
}

.row-title-line {
  display: flex;
  align-items: center;
}

.unread-dot {
  width: 12rpx;
  height: 12rpx;
  flex-shrink: 0;
  margin-right: 10rpx;
  border-radius: 50%;
  background: #e0645c;
}

.row-title {
  display: -webkit-box;
  overflow: hidden;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  color: #1f2430;
  font-size: 28rpx;
  font-weight: 600;
  line-height: 1.45;
}

.row-preview {
  display: -webkit-box;
  overflow: hidden;
  margin-top: 8rpx;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  color: #6b7280;
  font-size: 23rpx;
  line-height: 1.6;
}

.row-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: auto;
  padding-top: 12rpx;
  border-top: 1rpx solid #f4f5f9;
}

.row-time,
.row-publisher {
  color: #9aa1b3;
  font-size: 21rpx;
}

.loading-text {
  padding: 24rpx 0;
  text-align: center;
  color: #9aa1b3;
  font-size: 24rpx;
}
</style>
