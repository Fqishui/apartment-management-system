<template>
  <view class="detail-page">
    <!-- 顶部图片轮播：按房间 id 取不同起点 -->
    <view class="gallery">
      <swiper class="gallery-swiper" circular @change="onImageChange">
        <swiper-item v-for="(img, index) in gallery" :key="index">
          <image class="gallery-img" :src="img" mode="aspectFill" />
        </swiper-item>
      </swiper>
      <view class="gallery-count">{{ activeImage + 1 }}/{{ gallery.length }}</view>
    </view>

    <view class="page-body">
      <!-- 标题、租金与三项指标 -->
      <view class="card">
        <view class="head-row">
          <text class="room-name">{{ room.buildingName }} · {{ room.roomNumber }}</text>
          <status-tag
            :text="labelOf(roomStatusMap, room.useStatus)"
            :type="typeOf(roomStatusMap, room.useStatus)"
          />
        </view>

        <view class="rent-row">
          <text class="rent-num">{{ roomRent(room) }}</text>
          <text class="rent-unit">元/月</text>
        </view>

        <view class="metrics">
          <view class="metric">
            <text class="metric-value">{{ roomArea(room) }} ㎡</text>
            <text class="metric-label">建筑面积</text>
          </view>
          <view class="metric-line" />
          <view class="metric">
            <text class="metric-value">{{ roomLayout(room) }}</text>
            <text class="metric-label">户型</text>
          </view>
          <view class="metric-line" />
          <view class="metric">
            <text class="metric-value">{{ roomFloor(room) }}</text>
            <text class="metric-label">楼层</text>
          </view>
        </view>
      </view>

      <!-- 房源简介：自然语言描述 -->
      <view class="card">
        <view class="card-title"><text>房源简介</text></view>
        <text v-for="(line, index) in intro" :key="index" class="intro-line">{{ line }}</text>
      </view>

      <!-- 配套设施 -->
      <view class="card">
        <view class="card-title">
          <text>配套设施</text>
          <text class="card-tip">以实际交付为准</text>
        </view>
        <view class="facility-grid">
          <view
            v-for="item in facilities"
            :key="item.label"
            class="facility"
            :class="item.available ? '' : 'facility-off'"
          >
            <view class="facility-icon">{{ item.icon }}</view>
            <text class="facility-label">{{ item.label }}</text>
          </view>
        </view>
      </view>

      <!-- 申请说明：remark 为原有提交字段 -->
      <view class="card">
        <view class="card-title"><text>申请说明</text></view>
        <textarea
          class="form-textarea"
          v-model="remark"
          maxlength="255"
          placeholder="可填写入住人数、期望入住时间等（选填）"
        />
        <text class="remark-count">{{ remark.length }}/255</text>
      </view>

      <view class="tips" v-if="auditStatus && auditStatus !== 'APPROVED'">
        <text class="tips-text">账号尚未通过审核，暂时无法提交入住申请，请联系物业。</text>
      </view>
      <view class="tips" v-else-if="room.useStatus !== 'VACANT'">
        <text class="tips-text">该房间当前不可申请，请选择其他空置房源。</text>
      </view>
    </view>

    <!-- 底部固定操作条 -->
    <view class="footer">
      <view class="footer-price">
        <text class="footer-num">{{ roomRent(room) }}</text>
        <text class="footer-unit">元/月</text>
      </view>
      <button
        class="btn"
        :class="canSubmit ? 'btn-primary' : 'btn-disabled'"
        :disabled="!canSubmit || submitting"
        @click="handleSubmit"
      >
        {{ submitting ? '提交中…' : '申请入住' }}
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
import {
  roomGallery,
  roomArea,
  roomRent,
  roomLayout,
  roomFloor,
  roomIntro,
  roomFacilities
} from '@/utils/room'

const room = ref({})
const remark = ref('')
const submitting = ref(false)
const auditStatus = ref('')
const activeImage = ref(0)

const gallery = computed(() => roomGallery(room.value))
const intro = computed(() => roomIntro(room.value))
const facilities = computed(() => roomFacilities(room.value))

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

// 轮播切换时更新右下角计数
function onImageChange(event) {
  activeImage.value = event.detail.current
}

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
      content: '入住申请已提交，等待物业审批，可在「申请」中查看进度。',
      showCancel: false,
      success: () => {
        uni.navigateTo({ url: '/pages/applications/applications' })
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
  /* 扣除顶部原生导航栏高度，避免整页被撑出多余滚动 */
  min-height: calc(100vh - var(--window-top, 0px));
  background: #f7f4ef;
  padding-bottom: 180rpx;
}

/* ---------- 顶部轮播 ---------- */
.gallery {
  position: relative;
  height: 500rpx;
  background: #f0ebe4;
}

.gallery-swiper {
  height: 500rpx;
}

.gallery-img {
  width: 100%;
  height: 500rpx;
}

.gallery-count {
  position: absolute;
  right: 24rpx;
  bottom: 24rpx;
  padding: 8rpx 20rpx;
  border-radius: 999rpx;
  background: rgba(17, 24, 39, 0.5);
  color: #ffffff;
  font-size: 22rpx;
  line-height: 1.4;
}

/* ---------- 标题与指标 ---------- */
.head-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.room-name {
  font-size: 36rpx;
  font-weight: 700;
  color: #2b241c;
}

.rent-row {
  display: flex;
  align-items: baseline;
  margin-top: 16rpx;
}

.rent-num {
  font-size: 56rpx;
  font-weight: 700;
  color: #d9782f;
  line-height: 1.1;
}

.rent-unit {
  font-size: 24rpx;
  color: #d9782f;
  margin-left: 6rpx;
}

.metrics {
  display: flex;
  align-items: center;
  margin-top: 24rpx;
  padding-top: 22rpx;
  border-top: 1rpx solid #f4ece3;
}

.metric {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.metric-line {
  width: 1rpx;
  height: 56rpx;
  background: #f1e8de;
}

.metric-value {
  font-size: 28rpx;
  font-weight: 600;
  color: #2b241c;
  text-align: center;
}

.metric-label {
  margin-top: 8rpx;
  font-size: 22rpx;
  color: #8d8175;
}

/* ---------- 简介 ---------- */
.intro-line {
  display: block;
  font-size: 26rpx;
  color: #5b5147;
  line-height: 1.85;
  margin-bottom: 8rpx;
}

.intro-line:last-child {
  margin-bottom: 0;
}

/* ---------- 设施网格 ---------- */
.card-tip {
  font-size: 22rpx;
  color: #b3a696;
  font-weight: 400;
}

.facility-grid {
  display: flex;
  flex-wrap: wrap;
}

.facility {
  width: 25%;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 14rpx 0;
}

.facility-icon {
  width: 76rpx;
  height: 76rpx;
  border-radius: 22rpx;
  background: #fdf6ee;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 34rpx;
}

.facility-label {
  margin-top: 10rpx;
  font-size: 22rpx;
  color: #6e6255;
}

.facility-off {
  opacity: 0.35;
}

.remark-count {
  display: block;
  text-align: right;
  font-size: 22rpx;
  color: #b3a696;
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

/* ---------- 底部操作条 ---------- */
.footer {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  align-items: center;
  background: #ffffff;
  padding: 18rpx 28rpx calc(18rpx + env(safe-area-inset-bottom));
  box-shadow: 0 -6rpx 20rpx rgba(84, 58, 34, 0.07);
}

.footer-price {
  flex-shrink: 0;
  display: flex;
  align-items: baseline;
  margin-right: 24rpx;
}

.footer-num {
  font-size: 42rpx;
  font-weight: 700;
  color: #d9782f;
}

.footer-unit {
  font-size: 22rpx;
  color: #d9782f;
  margin-left: 4rpx;
}

.footer .btn {
  flex: 1;
}
</style>
