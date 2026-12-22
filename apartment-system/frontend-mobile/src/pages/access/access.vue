<template>
  <view class="page-body">
    <view class="hero">
      <image class="hero-img" src="/static/life/access.jpg" mode="aspectFill" />
      <view class="hero-veil" />
      <view class="hero-inner">
        <text class="hero-eyebrow">ACCESS MANAGEMENT</text>
        <text class="hero-title">门禁授权</text>
        <text class="hero-sub">入住通过后由物业配置权限，有效期与入住保持一致</text>

        <view class="hero-stats">
          <view class="hero-stat">
            <text class="stat-num">{{ permissions.length }}</text>
            <text class="stat-label">授权记录</text>
          </view>
          <view class="hero-stat">
            <text class="stat-num is-valid">{{ validCount }}</text>
            <text class="stat-label">有效权限</text>
          </view>
          <view class="hero-stat">
            <text class="stat-num is-warm">{{ pendingCount }}</text>
            <text class="stat-label">待配置</text>
          </view>
        </view>
      </view>
    </view>

    <view v-for="item in permissions" :key="item.id" class="perm-card">
      <image class="card-cover" :src="coverOf(item)" mode="aspectFill" />

      <view class="perm-main">
        <view class="row-between">
          <text class="perm-area">{{ item.areaName || '门禁区域' }}</text>
          <status-tag
            :text="labelOf(permissionStatusMap, item.permissionStatus)"
            :type="typeOf(permissionStatusMap, item.permissionStatus)"
          />
        </view>

        <text class="perm-scope">{{ scopeText(item.accessScope) }}</text>

        <view class="perm-meta">
          <view class="perm-cell">
            <text class="perm-label">房源</text>
            <text class="perm-value">{{ item.buildingName }} · {{ item.roomNumber }}</text>
          </view>
          <view class="perm-cell">
            <text class="perm-label">生效</text>
            <text class="perm-value">{{ formatDateTime(item.effectiveAt) }}</text>
          </view>
          <view class="perm-cell">
            <text class="perm-label">失效</text>
            <text class="perm-value">{{ item.expireAt ? formatDateTime(item.expireAt) : '随入住结束' }}</text>
          </view>
        </view>
      </view>
    </view>

    <empty-block v-if="!loading && permissions.length === 0" text="暂无门禁授权记录" icon="🔐" />
    <view v-if="loading" class="loading-text">加载中…</view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { listPermissions } from '@/utils/api'
import { permissionStatusMap, labelOf, typeOf } from '@/utils/dict'
import { formatDateTime } from '@/utils/format'

const permissions = ref([])
const loading = ref(false)

const validCount = computed(() => permissions.value.filter(item => item.permissionStatus === 'VALID').length)
const pendingCount = computed(() => permissions.value.filter(item => item.permissionStatus === 'PENDING').length)

onShow(() => {
  loadPermissions()
})

/** 门禁卡配图：单元门读卡器与入户大堂交替 */
function coverOf(item) {
  const raw = Number(item && (item.stayId ?? item.id))
  const seed = Number.isFinite(raw) ? Math.abs(Math.trunc(raw)) : 0
  return seed % 2 === 0 ? '/static/life/access.jpg' : '/static/life/lobby.jpg'
}

/** 通行范围：后端以「楼栋-区域」编码存储，如 A-GATE、A-GARAGE */
function scopeText(value) {
  if (!value) return '通行范围待配置'
  const parts = String(value).split('-')
  const suffix = parts.length > 1 ? parts[parts.length - 1].toUpperCase() : ''
  const labels = {
    GATE: '单元门禁',
    GARAGE: '车库道闸',
    DOOR: '入户门禁',
    LOBBY: '大堂门禁',
    GYM: '健身房',
    POOL: '泳池'
  }
  return labels[suffix] || String(value)
}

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
/* 头图 */
.hero {
  position: relative;
  overflow: hidden;
  height: 310rpx;
  margin-bottom: 24rpx;
  border-radius: 24rpx;
  background: #2b3a47;
  box-shadow: 0 16rpx 32rpx rgba(28, 40, 52, 0.18);
}

.hero-img {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
}

.hero-veil {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: linear-gradient(100deg, rgba(18, 27, 35, 0.9) 0%, rgba(24, 36, 46, 0.64) 52%, rgba(24, 36, 46, 0.22) 100%);
}

.hero-inner {
  position: relative;
  display: flex;
  height: 100%;
  flex-direction: column;
  justify-content: center;
  padding: 0 32rpx;
}

.hero-eyebrow {
  font-size: 19rpx;
  font-weight: 700;
  letter-spacing: 3rpx;
  color: rgba(255, 255, 255, 0.68);
}

.hero-title {
  margin-top: 8rpx;
  color: #ffffff;
  font-size: 44rpx;
  font-weight: 700;
  letter-spacing: 1rpx;
}

.hero-sub {
  margin-top: 10rpx;
  color: rgba(255, 255, 255, 0.8);
  font-size: 23rpx;
  line-height: 1.6;
}

.hero-stats {
  display: flex;
  margin-top: 24rpx;
  gap: 44rpx;
}

.hero-stat {
  display: flex;
  flex-direction: column;
}

.stat-num {
  color: #ffffff;
  font-size: 36rpx;
  font-weight: 700;
  line-height: 1.2;
}

.stat-num.is-valid {
  color: #9fe3b8;
}

.stat-num.is-warm {
  color: #ffc689;
}

.stat-label {
  margin-top: 2rpx;
  color: rgba(255, 255, 255, 0.64);
  font-size: 19rpx;
}

/* 权限卡：顶部横向实景图 + 下方信息，避免小缩略图与内容高度不齐 */
.perm-card {
  overflow: hidden;
  margin-bottom: 18rpx;
  border-radius: 20rpx;
  background: #ffffff;
  box-shadow: 0 6rpx 20rpx rgba(31, 36, 48, 0.04);
}

.card-cover {
  display: block;
  width: 100%;
  height: 260rpx;
  background: #eceff4;
}

.perm-main {
  display: flex;
  min-width: 0;
  flex-direction: column;
  padding: 20rpx 22rpx 16rpx;
}

.perm-area {
  flex: 1;
  overflow: hidden;
  color: #1f2430;
  font-size: 30rpx;
  font-weight: 600;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.perm-scope {
  margin-top: 6rpx;
  color: #8a90a2;
  font-size: 22rpx;
}

.perm-meta {
  margin-top: 14rpx;
  padding-top: 12rpx;
  border-top: 1rpx solid #f2f4f8;
}

.perm-cell {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 4rpx 0;
}

.perm-label {
  flex-shrink: 0;
  color: #9aa1b3;
  font-size: 21rpx;
}

.perm-value {
  overflow: hidden;
  margin-left: 16rpx;
  color: #1f2430;
  font-size: 22rpx;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.loading-text {
  padding: 24rpx 0;
  text-align: center;
  color: #9aa1b3;
  font-size: 24rpx;
}
</style>
