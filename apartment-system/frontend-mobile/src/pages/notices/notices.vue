<template>
  <view class="page-body">
    <view class="header-text">
      <text class="header-title">公告通知</text>
      <text class="header-sub">已发布且在有效期内的社区公告</text>
    </view>

    <view v-for="item in notices" :key="item.id" class="notice-card" @click="openDetail(item.id)">
      <view class="row-between">
        <text class="notice-title">{{ item.title }}</text>
        <view class="unread" v-if="item.readFlag === 0">未读</view>
      </view>
      <text class="notice-preview">{{ preview(item.content) }}</text>
      <view class="notice-foot">
        <text class="notice-time">{{ formatDateTime(item.publishAt) }}</text>
        <text class="notice-publisher">{{ item.publisherName || '物业服务中心' }}</text>
      </view>
    </view>

    <empty-block v-if="!loading && notices.length === 0" text="暂无公告" icon="📢" />
    <view v-if="loading" class="loading-text">加载中…</view>
    <view v-else-if="notices.length > 0 && notices.length >= total" class="loading-text">没有更多了</view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import { pageNotices } from '@/utils/api'
import { formatDateTime } from '@/utils/format'

const notices = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 10
const loading = ref(false)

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

function preview(content) {
  if (!content) {
    return '点击查看公告详情'
  }
  const text = String(content).replace(/\s+/g, ' ')
  return text.length > 60 ? `${text.slice(0, 60)}…` : text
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
    total.value = page.total || 0
    notices.value = pageNum.value === 1 ? page.list || [] : notices.value.concat(page.list || [])
  } catch (e) {
    // 请求层已提示
  } finally {
    loading.value = false
  }
}

function openDetail(id) {
  uni.navigateTo({ url: `/pages/notices/detail?id=${id}` })
}
</script>

<style scoped>
.header-text {
  margin-bottom: 24rpx;
}

.header-title {
  display: block;
  font-size: 36rpx;
  font-weight: 700;
}

.header-sub {
  display: block;
  margin-top: 6rpx;
  font-size: 23rpx;
  color: #8a90a2;
}

.notice-card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 28rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 6rpx 20rpx rgba(31, 36, 48, 0.04);
}

.notice-title {
  flex: 1;
  font-size: 30rpx;
  font-weight: 600;
  line-height: 1.5;
  margin-right: 16rpx;
}

.unread {
  flex-shrink: 0;
  background: #fdecec;
  color: #e5484d;
  font-size: 20rpx;
  padding: 4rpx 14rpx;
  border-radius: 999rpx;
}

.notice-preview {
  display: block;
  margin-top: 14rpx;
  font-size: 25rpx;
  color: #6b7280;
  line-height: 1.7;
}

.notice-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 18rpx;
  padding-top: 16rpx;
  border-top: 1rpx solid #f2f4f8;
}

.notice-time {
  font-size: 22rpx;
  color: #9aa1b3;
}

.notice-publisher {
  font-size: 22rpx;
  color: #9aa1b3;
}

.loading-text {
  text-align: center;
  color: #9aa1b3;
  font-size: 24rpx;
  padding: 24rpx 0;
}
</style>
