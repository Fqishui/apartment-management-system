<template>
  <text class="status-tag" :class="`status-tag--${type}`">{{ text }}</text>
</template>

<script setup>
// 状态标签：统一各页面的状态呈现
defineProps({
  text: { type: String, default: '-' },
  type: { type: String, default: 'info' }
})
</script>

<style scoped>
.status-tag {
  display: inline-block;
  padding: 6rpx 18rpx;
  border-radius: 999rpx;
  font-size: 22rpx;
  line-height: 1.5;
}

.status-tag--success {
  background: #e8f7ee;
  color: #16a34a;
}

.status-tag--warning {
  background: #fff4e5;
  color: #d97706;
}

.status-tag--danger {
  background: #fdecec;
  color: #e5484d;
}

.status-tag--primary {
  background: #fdf1e6;
  color: #c96a22;
}

.status-tag--info {
  background: #f3ede6;
  color: #6e6255;
}
</style>
