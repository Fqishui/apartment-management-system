<template>
  <view class="login-page">
    <!-- 顶部品牌区 -->
    <view class="hero" :style="{ paddingTop: statusBarHeight + 56 + 'px' }">
      <view class="hero-logo">🏠</view>
      <text class="hero-title">住宅公寓服务</text>
      <text class="hero-sub">入住申请 · 门禁凭证 · 社区公告</text>
    </view>

    <view class="login-card">
      <text class="login-title">业主登录</text>

      <view class="form-item">
        <text class="form-label">账号</text>
        <input
          class="form-input"
          v-model="form.username"
          placeholder="请输入登录账号"
          placeholder-class="ph"
          maxlength="20"
        />
      </view>

      <view class="form-item">
        <text class="form-label">密码</text>
        <input
          class="form-input"
          v-model="form.password"
          password
          placeholder="请输入密码"
          placeholder-class="ph"
          maxlength="32"
        />
      </view>

      <button class="btn btn-primary login-btn" :loading="loading" :disabled="loading" @click="handleLogin">
        {{ loading ? '登录中…' : '登 录' }}
      </button>

      <view class="link-row">
        <text class="muted">还没有账号？</text>
        <text class="link" @click="toRegister">立即注册</text>
      </view>
    </view>

    <view class="demo">
      <text class="demo-title">演示账号</text>
      <text class="demo-text">张伟：zhangwei / 123456（已入住 A 栋 101）</text>
      <text class="demo-text">李娜：lina / 123456（有待审批申请）</text>
    </view>
  </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { login } from '@/utils/api'
import { setAuth, updateUser } from '@/utils/auth'

const statusBarHeight = ref(20)
const loading = ref(false)
const form = reactive({ username: '', password: '' })

onLoad(() => {
  const info = uni.getSystemInfoSync()
  statusBarHeight.value = info.statusBarHeight || 20
})

function toast(title) {
  uni.showToast({ title, icon: 'none' })
}

async function handleLogin() {
  if (loading.value) {
    return
  }
  if (!form.username.trim()) {
    toast('请输入账号')
    return
  }
  if (!form.password) {
    toast('请输入密码')
    return
  }
  loading.value = true
  try {
    // role 固定传 OWNER，后端会校验登录入口与角色是否匹配
    const data = await login({
      username: form.username.trim(),
      password: form.password,
      role: 'OWNER'
    })
    if (data.role !== 'OWNER') {
      toast('该账号不是业主账号')
      return
    }
    setAuth(data)
    if (data.auditStatus !== 'APPROVED') {
      uni.showModal({
        title: '账号待审核',
        content: data.auditTip || '账号尚未通过物业审核，可先浏览房源，暂不能提交入住申请。',
        showCancel: false,
        success: () => {
          uni.reLaunch({ url: '/pages/index/index' })
        }
      })
      return
    }
    updateUser({ displayName: data.displayName })
    uni.reLaunch({ url: '/pages/index/index' })
  } catch (e) {
    // 请求层已提示错误信息
  } finally {
    loading.value = false
  }
}

function toRegister() {
  uni.navigateTo({ url: '/pages/register/register' })
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  background: linear-gradient(160deg, #2b6df6 0%, #4f8bff 38%, #f5f6fa 38%, #f5f6fa 100%);
  padding-bottom: 60rpx;
}

.hero {
  padding: 0 44rpx 56rpx;
  color: #ffffff;
}

.hero-logo {
  font-size: 64rpx;
  margin-bottom: 10rpx;
}

.hero-title {
  display: block;
  font-size: 46rpx;
  font-weight: 700;
  letter-spacing: 2rpx;
}

.hero-sub {
  display: block;
  margin-top: 12rpx;
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.82);
}

.login-card {
  margin: 0 32rpx;
  background: #ffffff;
  border-radius: 24rpx;
  padding: 40rpx 36rpx 32rpx;
  box-shadow: 0 16rpx 40rpx rgba(20, 40, 90, 0.12);
}

.login-title {
  display: block;
  font-size: 34rpx;
  font-weight: 600;
  margin-bottom: 32rpx;
}

.ph {
  color: #b6bccb;
}

.login-btn {
  margin-top: 12rpx;
}

.link-row {
  margin-top: 28rpx;
  text-align: center;
}

.link {
  color: #2b6df6;
  font-size: 26rpx;
}

.demo {
  margin: 32rpx 44rpx 0;
  padding: 24rpx 28rpx;
  background: rgba(255, 255, 255, 0.72);
  border-radius: 18rpx;
  display: flex;
  flex-direction: column;
}

.demo-title {
  font-size: 24rpx;
  color: #5a6072;
  font-weight: 600;
  margin-bottom: 8rpx;
}

.demo-text {
  font-size: 22rpx;
  color: #8a90a2;
  line-height: 1.8;
}
</style>
