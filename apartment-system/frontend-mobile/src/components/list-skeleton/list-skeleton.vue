<template>
  <view class="list-skeleton">
    <view v-for="n in rows" :key="n" class="sk-card">
      <view class="sk-head">
        <view class="sk-line sk-line--title sk-block" />
        <view class="sk-line sk-line--tag sk-block" />
      </view>
      <view class="sk-line sk-line--body sk-block" />
      <view class="sk-line sk-line--sub sk-block" />
      <view class="sk-foot">
        <view class="sk-line sk-line--label sk-block" />
        <view class="sk-pill sk-block" />
      </view>
    </view>
  </view>
</template>

<script setup>
// 文字型列表骨架屏：账单、申请、公告等列表首屏加载时占位
defineProps({
  rows: { type: Number, default: 3 }
})
</script>

<style scoped>
.sk-card {
  background: #ffffff;
  border-radius: 24rpx;
  padding: 26rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 8rpx 22rpx rgba(84, 58, 34, 0.05);
}

.sk-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.sk-line {
  height: 26rpx;
  border-radius: 8rpx;
}

.sk-line--title {
  width: 42%;
  height: 32rpx;
}

.sk-line--tag {
  width: 96rpx;
  height: 32rpx;
  border-radius: 999rpx;
}

.sk-line--body {
  width: 62%;
  margin-top: 20rpx;
}

.sk-line--sub {
  width: 34%;
  margin-top: 16rpx;
  height: 22rpx;
}

.sk-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 22rpx;
  padding-top: 18rpx;
  border-top: 1rpx solid #f4ece3;
}

.sk-line--label {
  width: 30%;
  height: 22rpx;
}

.sk-pill {
  width: 140rpx;
  height: 56rpx;
  border-radius: 999rpx;
}

/* 与房源骨架屏一致的浅杏色微光扫过效果 */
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
