<template>
  <view class="page-body">
    <view class="tips">
      <text class="tips-title">注册说明</text>
      <text class="tips-text">注册后需管理员审核身份，审核通过即可提交入住申请。</text>
    </view>

    <view class="card">
      <view class="form-item">
        <text class="form-label">账号</text>
        <input class="form-input" v-model="form.username" placeholder="4-20 位字母、数字或下划线" maxlength="20" />
      </view>
      <view class="form-item">
        <text class="form-label">密码</text>
        <input class="form-input" v-model="form.password" password placeholder="6-32 位" maxlength="32" />
      </view>
      <view class="form-item">
        <text class="form-label">确认密码</text>
        <input class="form-input" v-model="form.confirmPassword" password placeholder="请再次输入密码" maxlength="32" />
      </view>
      <view class="form-item">
        <text class="form-label">显示名称</text>
        <input class="form-input" v-model="form.displayName" placeholder="如在社区中展示的称呼" maxlength="50" />
      </view>
      <view class="form-item">
        <text class="form-label">真实姓名</text>
        <input class="form-input" v-model="form.realName" placeholder="与身份证一致的姓名" maxlength="50" />
      </view>
      <view class="form-item">
        <text class="form-label">手机号</text>
        <input class="form-input" v-model="form.phone" type="number" placeholder="11 位手机号" maxlength="11" />
      </view>
    </view>

    <button class="btn btn-primary" :loading="submitting" :disabled="submitting" @click="handleSubmit">
      {{ submitting ? '提交中…' : '提交注册' }}
    </button>
    <view class="back-row">
      <text class="link" @click="backLogin">已有账号，返回登录</text>
    </view>
  </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { register } from '@/utils/api'

const submitting = ref(false)
const form = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  displayName: '',
  realName: '',
  phone: ''
})

function toast(title) {
  uni.showToast({ title, icon: 'none' })
}

function backLogin() {
  uni.reLaunch({ url: '/pages/login/login' })
}

async function handleSubmit() {
  if (submitting.value) {
    return
  }
  if (!/^[a-zA-Z0-9_]{4,20}$/.test(form.username.trim())) {
    toast('账号为 4-20 位字母、数字或下划线')
    return
  }
  if (form.password.length < 6 || form.password.length > 32) {
    toast('密码长度为 6-32 位')
    return
  }
  if (form.password !== form.confirmPassword) {
    toast('两次输入的密码不一致')
    return
  }
  if (!form.displayName.trim() || !form.realName.trim()) {
    toast('请填写显示名称与真实姓名')
    return
  }
  if (!/^1[3-9]\d{9}$/.test(form.phone)) {
    toast('请填写正确的手机号')
    return
  }

  submitting.value = true
  try {
    await register({
      username: form.username.trim(),
      password: form.password,
      displayName: form.displayName.trim(),
      realName: form.realName.trim(),
      phone: form.phone
    })
    uni.showModal({
      title: '注册成功',
      content: '账号已提交，需管理员审核通过后才能提交入住申请。现在去登录？',
      confirmText: '去登录',
      showCancel: false,
      success: () => backLogin()
    })
  } catch (e) {
    // 请求层已提示
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.tips {
  background: #eaf1ff;
  border-radius: 18rpx;
  padding: 24rpx 28rpx;
  margin-bottom: 24rpx;
}

.tips-title {
  display: block;
  color: #2b6df6;
  font-size: 26rpx;
  font-weight: 600;
  margin-bottom: 8rpx;
}

.tips-text {
  font-size: 24rpx;
  color: #5a6072;
  line-height: 1.7;
}

.back-row {
  margin-top: 28rpx;
  text-align: center;
}

.link {
  color: #2b6df6;
  font-size: 26rpx;
}
</style>
