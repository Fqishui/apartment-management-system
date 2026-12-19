<script>
import { ensureLogin } from '@/utils/auth'

export default {
  onLaunch() {
    // 启动时校验登录态，未登录直接回登录页
    ensureLogin()
  }
}
</script>

<style>
/* 全局基础样式：统一底色、字体与盒模型 */
page {
  background-color: #f5f6fa;
  color: #1f2430;
  font-size: 28rpx;
  font-family: -apple-system, BlinkMacSystemFont, 'Helvetica Neue', 'PingFang SC',
    'Microsoft YaHei', sans-serif;
}

view,
text,
input,
textarea,
button {
  box-sizing: border-box;
}

button::after {
  border: none;
}

/* ---------- 通用布局类 ---------- */
.page-body {
  padding: 24rpx;
  padding-bottom: 48rpx;
}

.card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 28rpx;
  margin-bottom: 24rpx;
  box-shadow: 0 6rpx 20rpx rgba(31, 36, 48, 0.04);
}

.card-title {
  font-size: 30rpx;
  font-weight: 600;
  margin-bottom: 18rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.row {
  display: flex;
  align-items: center;
}

.row-between {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.muted {
  color: #8a90a2;
  font-size: 24rpx;
}

.value {
  color: #1f2430;
  font-size: 26rpx;
}

.field {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 14rpx 0;
  font-size: 26rpx;
}

.field-label {
  color: #8a90a2;
  flex-shrink: 0;
  margin-right: 24rpx;
}

.field-value {
  color: #1f2430;
  text-align: right;
  flex: 1;
  word-break: break-all;
}

.divider {
  height: 1rpx;
  background: #eef0f5;
  margin: 16rpx 0;
}

/* ---------- 按钮 ---------- */
.btn {
  height: 88rpx;
  line-height: 88rpx;
  border-radius: 16rpx;
  font-size: 30rpx;
  text-align: center;
  padding: 0 28rpx;
}

.btn-primary {
  background: linear-gradient(135deg, #2b6df6, #4f8bff);
  color: #ffffff;
  box-shadow: 0 8rpx 20rpx rgba(43, 109, 246, 0.24);
}

.btn-ghost {
  background: #eef3ff;
  color: #2b6df6;
}

.btn-plain {
  background: #f4f5f9;
  color: #4a5163;
}

.btn-danger {
  background: #fff1f1;
  color: #e5484d;
}

.btn-disabled {
  background: #dfe3ec;
  color: #9aa1b3;
  box-shadow: none;
}

/* ---------- 表单 ---------- */
.form-item {
  margin-bottom: 26rpx;
}

.form-label {
  font-size: 26rpx;
  color: #5a6072;
  margin-bottom: 12rpx;
  display: block;
}

.form-input {
  height: 84rpx;
  background: #f6f7fb;
  border-radius: 14rpx;
  padding: 0 24rpx;
  font-size: 28rpx;
}

.form-textarea {
  width: 100%;
  min-height: 160rpx;
  background: #f6f7fb;
  border-radius: 14rpx;
  padding: 20rpx 24rpx;
  font-size: 28rpx;
}

/* ---------- 标签 ---------- */
.chip {
  display: inline-block;
  padding: 8rpx 20rpx;
  border-radius: 999rpx;
  font-size: 22rpx;
  margin-right: 12rpx;
}

.chip-active {
  background: #2b6df6;
  color: #ffffff;
}

.chip-normal {
  background: #f0f2f7;
  color: #616879;
}
</style>
