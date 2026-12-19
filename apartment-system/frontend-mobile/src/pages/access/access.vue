<template>
  <view class="page-body">
    <view class="banner">
      <text class="banner-title">门禁授权</text>
      <text class="banner-text">入住通过后，管理员按门禁区域为你配置权限，凭证有效期与入住保持一致。</text>
    </view>

    <view v-for="item in permissions" :key="item.id" class="perm-card">
      <view class="row-between">
        <text class="perm-area">{{ item.areaName || '门禁区域' }}</text>
        <status-tag
          :text="labelOf(permissionStatusMap, item.permissionStatus)"
          :type="typeOf(permissionStatusMap, item.permissionStatus)"
        />
      </view>
      <text class="perm-scope">{{ item.accessScope || '通行范围待配置' }}</text>
      <view class="perm-meta">
        <view class="perm-cell">
          <text class="perm-label">房源</text>
          <text class="perm-value">{{ item.buildingName }} · {{ item.roomNumber }}</text>
        </view>
        <view class="perm-cell">
          <text class="perm-label">生效时间</text>
          <text class="perm-value">{{ formatDateTime(item.effectiveAt) }}</text>
        </view>
        <view class="perm-cell">
          <text class="perm-label">失效时间</text>
          <text class="perm-value">{{ item.expireAt ? formatDateTime(item.expireAt) : '随入住结束' }}</text>
        </view>
      </view>
    </view>

    <empty-block v-if="!loading && permissions.length === 0" text="暂无门禁授权记录" icon="🔐" />
    <view v-if="loading" class="loading-text">加载中…</view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { listPermissions } from '@/utils/api'
import { permissionStatusMap, labelOf, typeOf } from '@/utils/dict'
import { formatDateTime } from '@/utils/format'

const permissions = ref([])
const loading = ref(false)

onShow(() => {
  loadPermissions()
})

async function loadPermissions() {
  loading.value = true
  try {
    permissions.value = await listPermissions()
  } catch (e) {
    permissions.value = []
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.banner {
  background: linear-gradient(150deg, #2b6df6, #4f8bff);
  border-radius: 20rpx;
  padding: 28rpx 30rpx;
  margin-bottom: 24rpx;
  color: #ffffff;
}

.banner-title {
  display: block;
  font-size: 32rpx;
  font-weight: 700;
}

.banner-text {
  display: block;
  margin-top: 12rpx;
  font-size: 23rpx;
  line-height: 1.7;
  color: rgba(255, 255, 255, 0.85);
}

.perm-card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 26rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 6rpx 20rpx rgba(31, 36, 48, 0.04);
}

.perm-area {
  font-size: 30rpx;
  font-weight: 600;
}

.perm-scope {
  display: block;
  margin-top: 8rpx;
  font-size: 24rpx;
  color: #8a90a2;
}

.perm-meta {
  margin-top: 20rpx;
  padding-top: 20rpx;
  border-top: 1rpx solid #f2f4f8;
}

.perm-cell {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8rpx 0;
}

.perm-label {
  font-size: 23rpx;
  color: #9aa1b3;
}

.perm-value {
  font-size: 24rpx;
  color: #1f2430;
}

.loading-text {
  text-align: center;
  color: #9aa1b3;
  font-size: 24rpx;
  padding: 24rpx 0;
}
</style>
