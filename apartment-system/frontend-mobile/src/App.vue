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
/* 全局基础样式：统一底色、字体与盒模型（暖色主题，与业主 PC 端一致） */
page {
  background-color: #f7f4ef;
  color: #2b241c;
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
  border-radius: 24rpx;
  padding: 28rpx;
  margin-bottom: 24rpx;
  box-shadow: 0 8rpx 22rpx rgba(84, 58, 34, 0.05);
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
  color: #8d8175;
  font-size: 24rpx;
}

.value {
  color: #2b241c;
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
  color: #8d8175;
  flex-shrink: 0;
  margin-right: 24rpx;
}

.field-value {
  color: #2b241c;
  text-align: right;
  flex: 1;
  word-break: break-all;
}

.divider {
  height: 1rpx;
  background: #f1e8de;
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
  background: linear-gradient(135deg, #e08a45, #d9782f);
  color: #ffffff;
  box-shadow: 0 8rpx 20rpx rgba(217, 120, 47, 0.26);
}

.btn-ghost {
  background: #fdf1e6;
  color: #c96a22;
}

.btn-plain {
  background: #f3ede6;
  color: #5b5147;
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
  color: #6e6255;
  margin-bottom: 12rpx;
  display: block;
}

.form-input {
  height: 84rpx;
  background: #f8f3ed;
  border-radius: 14rpx;
  padding: 0 24rpx;
  font-size: 28rpx;
}

.form-textarea {
  width: 100%;
  min-height: 160rpx;
  background: #f8f3ed;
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
  background: linear-gradient(135deg, #e08a45, #d9782f);
  color: #ffffff;
}

.chip-normal {
  background: #f3ede6;
  color: #6e6255;
}

/* 列表加载失败时的重试按钮，配合 empty-block 的默认插槽使用 */
.retry-btn {
  margin-top: 24rpx;
  padding: 14rpx 36rpx;
  border-radius: 999rpx;
  background: #fdf1e6;
  color: #c96a22;
  font-size: 25rpx;
  font-weight: 600;
}
</style>
