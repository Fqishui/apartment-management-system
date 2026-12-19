<template>
  <view class="page-body">
    <view class="card">
      <view class="card-title">基本信息</view>
      <view class="form-item">
        <text class="form-label">账号</text>
        <view class="readonly">{{ profile.username || '-' }}</view>
      </view>
      <view class="form-item">
        <text class="form-label">显示名称</text>
        <input class="form-input" v-model="form.displayName" maxlength="50" placeholder="社区中展示的名称" />
      </view>
      <view class="form-item">
        <text class="form-label">真实姓名</text>
        <input class="form-input" v-model="form.realName" maxlength="50" placeholder="与证件一致的姓名" />
      </view>
      <view class="form-item">
        <text class="form-label">手机号</text>
        <input class="form-input" v-model="form.phone" type="number" maxlength="11" placeholder="11 位手机号" />
      </view>
      <view class="field">
        <text class="field-label">审核状态</text>
        <status-tag
          :text="labelOf(auditStatusMap, profile.auditStatus)"
          :type="typeOf(auditStatusMap, profile.auditStatus)"
        />
      </view>
      <button class="btn btn-primary" :disabled="savingProfile" @click="saveProfile">
        {{ savingProfile ? '保存中…' : '保存基本信息' }}
      </button>
    </view>
  </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getProfile, updateProfile } from '@/utils/api'
import { updateUser } from '@/utils/auth'
import { auditStatusMap, labelOf, typeOf } from '@/utils/dict'

const profile = ref({})
const savingProfile = ref(false)

const form = reactive({ displayName: '', realName: '', phone: '' })

onLoad(async () => {
  await loadProfile()
})

async function loadProfile() {
  try {
    profile.value = await getProfile()
    form.displayName = profile.value.displayName || ''
    form.realName = profile.value.realName || ''
    form.phone = profile.value.phone || ''
  } catch (e) {
    // 请求层已提示
  }
}

async function saveProfile() {
  if (savingProfile.value) {
    return
  }
  if (!form.displayName.trim() || !form.realName.trim()) {
    uni.showToast({ title: '请填写显示名称与真实姓名', icon: 'none' })
    return
  }
  if (!/^1[3-9]\d{9}$/.test(form.phone)) {
    uni.showToast({ title: '请填写正确的手机号', icon: 'none' })
    return
  }
  savingProfile.value = true
  try {
    await updateProfile({
      displayName: form.displayName.trim(),
      realName: form.realName.trim(),
      phone: form.phone
    })
    updateUser({ displayName: form.displayName.trim() })
    uni.showToast({ title: '资料已更新', icon: 'success' })
    await loadProfile()
  } catch (e) {
    // 请求层已提示
  } finally {
    savingProfile.value = false
  }
}
</script>

<style scoped>
.readonly {
  height: 84rpx;
  line-height: 84rpx;
  background: #f2f4f8;
  border-radius: 14rpx;
  padding: 0 24rpx;
  font-size: 28rpx;
  color: #8a90a2;
}
</style>
