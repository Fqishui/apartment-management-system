<template>
  <view class="room-skeleton">
    <view class="sk-thumb sk-block" />
    <view class="sk-body">
      <view class="sk-line sk-line--title sk-block" />
      <view class="sk-line sk-line--meta sk-block" />
      <view class="sk-line sk-line--desc sk-block" />
      <view class="sk-foot">
        <view class="sk-chip sk-block" />
        <view class="sk-chip sk-block" />
        <view class="sk-btn sk-block" />
      </view>
    </view>
  </view>
</template>

<script setup>
// 房源卡片骨架屏：列表首屏加载时占位，避免白屏与布局跳动
</script>

<style scoped>
.room-skeleton {
  background: #ffffff;
  border-radius: 24rpx;
  overflow: hidden;
  margin-bottom: 24rpx;
  box-shadow: 0 10rpx 26rpx rgba(84, 58, 34, 0.06);
}

.sk-thumb {
  width: 100%;
  padding-top: 62.5%;
}

.sk-body {
  padding: 24rpx 26rpx 22rpx;
}

.sk-line {
  height: 28rpx;
  border-radius: 8rpx;
}

.sk-line--title {
  width: 46%;
  height: 34rpx;
}

.sk-line--meta {
  width: 30%;
  margin-top: 16rpx;
}

.sk-line--desc {
  width: 78%;
  margin-top: 18rpx;
  height: 24rpx;
}

.sk-foot {
  display: flex;
  align-items: center;
  gap: 14rpx;
  margin-top: 24rpx;
  padding-top: 18rpx;
  border-top: 1rpx solid #f4ece3;
}

.sk-chip {
  width: 96rpx;
  height: 34rpx;
  border-radius: 8rpx;
}

.sk-btn {
  width: 120rpx;
  height: 52rpx;
  border-radius: 999rpx;
  margin-left: auto;
}

/* 统一的浅杏色微光扫过效果 */
.sk-block {
  background: linear-gradient(90deg, #f3ece4 25%, #fbf6f0 37%, #f3ece4 63%);
  background-size: 400% 100%;
  animation: sk-shimmer 1.4s ease infinite;
}

@keyframes sk-shimmer {
  0% {
    background-position: 100% 50%;
  }

  100% {
    background-position: 0 50%;
  }
}
</style>
