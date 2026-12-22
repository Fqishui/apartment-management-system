<template>
  <view class="page-body" v-if="notice">
    <view class="cover">
      <image class="cover-img" :src="coverOf(notice)" mode="aspectFill" />
      <view class="cover-veil" />
      <view class="cover-body">
        <text class="cover-tag">物业公告</text>
        <text class="cover-title">{{ notice.title }}</text>
      </view>
    </view>

    <view class="card">
      <view class="meta-row">
        <text class="meta-item">{{ notice.publisherName || '物业服务中心' }}</text>
        <text class="meta-dot">·</text>
        <text class="meta-item">{{ formatDateTime(notice.publishAt) }}</text>
      </view>

      <view class="divider" />

      <text class="detail-content">{{ notice.content || '暂无正文内容' }}</text>

      <view class="validity" v-if="notice.expireAt">
        <text class="validity-text">有效期至 {{ formatDateTime(notice.expireAt) }}</text>
      </view>
    </view>
  </view>

  <view v-else class="loading-box">
    <text class="muted">{{ loadFailed ? '公告不存在或已下线' : '加载中…' }}</text>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { noticeDetail } from '@/utils/api'
import { formatDateTime } from '@/utils/format'

const notice = ref(null)
const loadFailed = ref(false)

/** 与列表页保持一致：按公告 id 稳定分配两张公告栏实景图 */
function coverOf(item) {
  const raw = Number(item && item.id)
  const id = Number.isFinite(raw) ? Math.abs(Math.trunc(raw)) : 0
  return `/static/life/notice-${id % 2 === 0 ? 2 : 1}.jpg`
}

onLoad(async (options) => {
  try {
    notice.value = await noticeDetail(options.id)
  } catch (e) {
    loadFailed.value = true
  }
})
</script>

<style scoped>
.cover {
  position: relative;
  overflow: hidden;
  height: 320rpx;
  margin: -24rpx -24rpx 20rpx;
  background: #d8ccbe;
}

.cover-img {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
}

.cover-veil {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: linear-gradient(180deg, rgba(18, 14, 10, 0.08) 26%, rgba(18, 14, 10, 0.8) 100%);
}

.cover-body {
  position: absolute;
  right: 32rpx;
  bottom: 28rpx;
  left: 32rpx;
}

.cover-tag {
  display: inline-block;
  padding: 4rpx 16rpx;
  border-radius: 999rpx;
  background: rgba(255, 255, 255, 0.2);
  color: #ffffff;
  font-size: 19rpx;
  font-weight: 600;
}

.cover-title {
  display: -webkit-box;
  overflow: hidden;
  margin-top: 12rpx;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  color: #ffffff;
  font-size: 36rpx;
  font-weight: 700;
  line-height: 1.45;
}

.meta-row {
  display: flex;
  align-items: center;
}

.meta-item {
  color: #8a90a2;
  font-size: 22rpx;
}

.meta-dot {
  margin: 0 10rpx;
  color: #c4c9d6;
  font-size: 22rpx;
}

.divider {
  height: 1rpx;
  margin: 20rpx 0;
  background: #f1f3f8;
}

.detail-content {
  display: block;
  color: #333a4a;
  font-size: 28rpx;
  line-height: 1.9;
  white-space: pre-wrap;
}

.validity {
  margin-top: 28rpx;
  padding: 18rpx 20rpx;
  border-radius: 14rpx;
  background: #fdf7f0;
}

.validity-text {
  color: #9a7c60;
  font-size: 22rpx;
}

.loading-box {
  padding: 120rpx 0;
  text-align: center;
}
</style>
