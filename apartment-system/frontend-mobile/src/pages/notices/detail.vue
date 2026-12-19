<template>
  <view class="page-body" v-if="notice">
    <view class="card">
      <text class="detail-title">{{ notice.title }}</text>
      <view class="detail-meta">
        <text class="detail-meta-item">{{ notice.publisherName || '物业服务中心' }}</text>
        <text class="detail-meta-item">{{ formatDateTime(notice.publishAt) }}</text>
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

onLoad(async (options) => {
  try {
    notice.value = await noticeDetail(options.id)
  } catch (e) {
    loadFailed.value = true
  }
})
</script>

<style scoped>
.detail-title {
  display: block;
  font-size: 36rpx;
  font-weight: 700;
  line-height: 1.5;
}

.detail-meta {
  display: flex;
  gap: 24rpx;
  margin-top: 16rpx;
}

.detail-meta-item {
  font-size: 22rpx;
  color: #9aa1b3;
}

.detail-content {
  display: block;
  font-size: 28rpx;
  color: #333a4a;
  line-height: 1.9;
  white-space: pre-wrap;
}

.validity {
  margin-top: 28rpx;
  padding-top: 20rpx;
  border-top: 1rpx dashed #eef0f5;
}

.validity-text {
  font-size: 22rpx;
  color: #9aa1b3;
}

.loading-box {
  padding: 120rpx 0;
  text-align: center;
}
</style>
