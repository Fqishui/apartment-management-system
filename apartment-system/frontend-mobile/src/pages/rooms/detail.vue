<template>
  <view class="detail-page">
    <view class="hero">
      <text class="hero-title">{{ room.buildingName }} · {{ room.roomNumber }}</text>
      <view class="hero-tags">
        <status-tag :text="labelOf(roomStatusMap, room.useStatus)" :type="typeOf(roomStatusMap, room.useStatus)" />
      </view>
    </view>

    <view class="page-body">
      <view class="card">
        <view class="card-title">房源信息</view>
        <view class="field">
          <text class="field-label">所属楼宇</text>
          <text class="field-value">{{ room.buildingName || '-' }}</text>
        </view>
        <view class="divider" />
        <view class="field">
          <text class="field-label">房间号</text>
          <text class="field-value">{{ room.roomNumber || '-' }}</text>
        </view>
        <view class="divider" />
        <view class="field">
          <text class="field-label">户型</text>
          <text class="field-value">{{ room.layoutDesc || '待完善' }}</text>
        </view>
        <view class="divider" />
        <view class="field">
          <text class="field-label">房源说明</text>
          <text class="field-value">{{ room.publicDesc || '暂无说明' }}</text>
        </view>
      </view>

      <view class="card">
        <view class="card-title">申请说明</view>
        <textarea
          class="form-textarea"
          v-model="remark"
          maxlength="255"
          placeholder="可填写入住人数、期望入住时间等（选填）"
        />
        <text class="remark-count">{{ remark.length }}/255</text>
      </view>

      <view class="tips" v-if="auditStatus && auditStatus !== 'APPROVED'">
        <text class="tips-text">账号尚未通过审核，暂时无法提交入住申请，请联系管理员。</text>
      </view>
      <view class="tips" v-else-if="room.useStatus !== 'VACANT'">
        <text class="tips-text">该房间当前不可申请，请选择其他空置房源。</text>
      </view>
    </view>

    <!-- 底部操作栏 -->
    <view class="footer">
      <button
        class="btn"
        :class="canSubmit ? 'btn-primary' : 'btn-disabled'"
        :disabled="!canSubmit || submitting"
        @click="handleSubmit"
      >
        {{ submitting ? '提交中…' : '提交入住申请' }}
      </button>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { submitCheckIn, getProfile } from '@/utils/api'
import { roomStatusMap, labelOf, typeOf } from '@/utils/dict'
import { makeRequestKey } from '@/utils/format'

const room = ref({})
const remark = ref('')
const submitting = ref(false)
const auditStatus = ref('')

const canSubmit = computed(
  () => room.value.useStatus === 'VACANT' && (!auditStatus.value || auditStatus.value === 'APPROVED')
)

onLoad(async (options) => {
  try {
    room.value = JSON.parse(decodeURIComponent(options.room || '{}'))
  } catch (e) {
    room.value = {}
  }
  try {
    const profile = await getProfile()
    auditStatus.value = profile.auditStatus
  } catch (e) {
    // 忽略：仅用于按钮提示
  }
})

async function handleSubmit() {
  if (!canSubmit.value || submitting.value) {
    return
  }
  submitting.value = true
  try {
    // requestKey 防止重复提交产生多条申请
    await submitCheckIn({
      roomId: room.value.id,
      remark: remark.value.trim() || undefined,
      requestKey: makeRequestKey('checkin')
    })
    uni.showModal({
      title: '提交成功',
      content: '入住申请已提交，等待管理员审批，可在「申请」中查看进度。',
      showCancel: false,
      success: () => {
        uni.switchTab({ url: '/pages/applications/applications' })
      }
    })
  } catch (e) {
    // 请求层已提示
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.detail-page {
  /* 扣除顶部原生导航栏高度，避免整页被撑出 44px 出现多余滚动 */
  min-height: calc(100vh - var(--window-top, 0px));
  background: #f5f6fa;
  padding-bottom: 160rpx;
}

.hero {
  background: linear-gradient(150deg, #2b6df6, #4f8bff);
  padding: 40rpx 32rpx 56rpx;
  color: #ffffff;
  border-bottom-left-radius: 32rpx;
  border-bottom-right-radius: 32rpx;
}

.hero-title {
  display: block;
  font-size: 40rpx;
  font-weight: 700;
}

.hero-tags {
  margin-top: 18rpx;
}

.remark-count {
  display: block;
  text-align: right;
  font-size: 22rpx;
  color: #b6bccb;
  margin-top: 8rpx;
}

.tips {
  background: #fff7e8;
  border-radius: 16rpx;
  padding: 24rpx 28rpx;
}

.tips-text {
  font-size: 24rpx;
  color: #b45309;
  line-height: 1.7;
}

.footer {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  background: #ffffff;
  padding: 20rpx 32rpx calc(20rpx + env(safe-area-inset-bottom));
  box-shadow: 0 -6rpx 20rpx rgba(31, 36, 48, 0.06);
}
</style>
