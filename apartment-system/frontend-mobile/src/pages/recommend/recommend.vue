<template>
  <view class="rec-page">
    <view class="hero">
      <text class="hero-title">智能推荐</text>
      <text class="hero-sub">按户型、面积、楼宇与房源描述计算匹配度</text>
    </view>

    <view class="body">
      <recommend-panel />
    </view>
  </view>
</template>

<script setup>
// 独立入口保留兼容：内容统一由 recommend-panel 组件提供，
// 找房页的「智能推荐」页签复用同一份组件
</script>

<style scoped>
.rec-page {
  min-height: calc(100vh - var(--window-top, 0px));
  background: #f7f4ef;
}

.hero {
  background: linear-gradient(150deg, #d9782f, #e8974c);
  padding: 40rpx 32rpx 48rpx;
  border-bottom-left-radius: 32rpx;
  border-bottom-right-radius: 32rpx;
}

.hero-title {
  display: block;
  color: #ffffff;
  font-size: 40rpx;
  font-weight: 700;
}

.hero-sub {
  display: block;
  margin-top: 10rpx;
  color: rgba(255, 255, 255, 0.88);
  font-size: 24rpx;
}

.body {
  padding: 24rpx 24rpx 48rpx;
  margin-top: -28rpx;
}
</style>
