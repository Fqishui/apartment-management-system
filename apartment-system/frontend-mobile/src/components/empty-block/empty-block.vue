<template>
  <view class="empty">
    <text class="empty-icon">{{ icon }}</text>
    <text class="empty-text">{{ text }}</text>
    <slot />
  </view>
</template>

<script setup>
// 空数据占位
defineProps({
  text: { type: String, default: '暂无数据' },
  icon: { type: String, default: '📭' }
})
</script>

<style scoped>
.empty {
  padding: 80rpx 0;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.empty-icon {
  font-size: 64rpx;
  margin-bottom: 16rpx;
  opacity: 0.7;
}

.empty-text {
  font-size: 26rpx;
  color: #9aa1b3;
}
</style>
