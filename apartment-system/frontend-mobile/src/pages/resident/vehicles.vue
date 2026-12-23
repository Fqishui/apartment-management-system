<template>
  <view class="page-body">
    <view class="hero">
      <image class="hero-img" src="/static/life/vehicle.jpg" mode="aspectFill" />
      <view class="hero-veil" />
      <view class="hero-inner">
        <text class="hero-eyebrow">VEHICLE SERVICES</text>
        <text class="hero-title">车辆登记</text>
        <text class="hero-sub">登记车牌后由物业确认，确认后可按社区规定进出</text>
        <view class="hero-btn" @click="openForm">＋ 新增登记</view>
      </view>
    </view>

    <view v-for="item in vehicles" :key="item.id" class="record-card">
      <image class="card-cover" src="/static/life/vehicle.jpg" mode="aspectFill" />

      <view class="card-main">
        <view class="row-between">
          <text class="plate">{{ item.plateNumber }}</text>
          <status-tag :text="labelOf(recordStatusMap, item.recordStatus)" :type="typeOf(recordStatusMap, item.recordStatus)" />
        </view>
        <view class="field">
          <text class="field-label">车辆类型</text>
          <text class="field-value">{{ item.vehicleType || '未填写' }}</text>
        </view>
        <view class="field">
          <text class="field-label">登记时间</text>
          <text class="field-value">{{ formatDateTime(item.createdAt) }}</text>
        </view>
        <view class="record-foot">
          <text class="record-room">{{ item.buildingName }} · {{ item.roomNumber }}</text>
          <text v-if="item.recordStatus === 'SUBMITTED'" class="cancel-link" @click="handleCancel(item)">取消登记</text>
        </view>
      </view>
    </view>

    <empty-block v-if="!loading && vehicles.length === 0" text="暂无车辆登记" icon="🚗" />
    <view v-if="loading" class="loading-text">加载中…</view>

    <!-- 新增弹层 -->
    <view v-if="formVisible" class="mask" @click="closeForm">
      <view class="sheet" @click.stop>
        <view class="sheet-head">
          <text class="sheet-title">新增车辆登记</text>
          <text class="sheet-close" @click="closeForm">×</text>
        </view>

        <view v-if="activeStays.length === 0" class="sheet-empty">
          <text class="muted">暂无入住中的记录，需先完成入住才能登记车辆。</text>
        </view>

        <view v-else>
          <view class="form-item">
            <text class="form-label">关联入住</text>
            <picker mode="selector" :range="stayLabels" :value="stayIndex" @change="onStayChange">
              <view class="picker-box">
                <text class="picker-text">{{ stayLabels[stayIndex] }}</text>
                <text class="picker-arrow">▾</text>
              </view>
            </picker>
          </view>

          <view class="form-item">
            <text class="form-label">车牌号</text>
            <input class="form-input" v-model="form.plateNumber" placeholder="如 京A12345" maxlength="10" />
          </view>

          <view class="form-item">
            <text class="form-label">车辆类型</text>
            <picker mode="selector" :range="typeOptions" :value="typeIndex" @change="onTypeChange">
              <view class="picker-box">
                <text class="picker-text">{{ typeOptions[typeIndex] }}</text>
                <text class="picker-arrow">▾</text>
              </view>
            </picker>
          </view>

          <button class="btn btn-primary" :disabled="submitting" @click="handleSubmit">
            {{ submitting ? '提交中…' : '提交登记' }}
          </button>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { listVehicles, submitVehicle, cancelVehicle, listStays } from '@/utils/api'
import { recordStatusMap, labelOf, typeOf } from '@/utils/dict'
import { formatDateTime } from '@/utils/format'

const vehicles = ref([])
const loading = ref(false)
const formVisible = ref(false)
const submitting = ref(false)
const activeStays = ref([])
const stayIndex = ref(0)

const typeOptions = ['小型汽车', '新能源车', 'SUV', '商务车', '其他']
const typeIndex = ref(0)

const form = reactive({ plateNumber: '' })

const stayLabels = computed(() =>
  activeStays.value.map((item) => `${item.buildingName} · ${item.roomNumber}`)
)

onShow(() => {
  loadVehicles()
})

async function loadVehicles() {
  loading.value = true
  try {
    vehicles.value = await listVehicles()
  } catch (e) {
    vehicles.value = []
  } finally {
    loading.value = false
  }
}

async function openForm() {
  form.plateNumber = ''
  typeIndex.value = 0
  stayIndex.value = 0
  formVisible.value = true
  try {
    activeStays.value = await listStays({ stayStatus: 'ACTIVE' })
  } catch (e) {
    activeStays.value = []
  }
}

function closeForm() {
  formVisible.value = false
}

function onStayChange(event) {
  stayIndex.value = Number(event.detail.value)
}

function onTypeChange(event) {
  typeIndex.value = Number(event.detail.value)
}

async function handleSubmit() {
  if (submitting.value) {
    return
  }
  if (!activeStays.value.length) {
    return
  }
  if (!/^[\u4e00-\u9fa5A-Za-z0-9]{5,10}$/.test(form.plateNumber.trim())) {
    uni.showToast({ title: '请填写正确的车牌号', icon: 'none' })
    return
  }
  submitting.value = true
  try {
    await submitVehicle({
      stayId: activeStays.value[stayIndex.value].id,
      plateNumber: form.plateNumber.trim(),
      vehicleType: typeOptions[typeIndex.value]
    })
    formVisible.value = false
    uni.showToast({ title: '登记已提交', icon: 'success' })
    await loadVehicles()
  } catch (e) {
    // 请求层已提示
  } finally {
    submitting.value = false
  }
}

function handleCancel(item) {
  uni.showModal({
    title: '取消登记',
    content: `确认取消车牌「${item.plateNumber}」的登记？`,
    success: async (res) => {
      if (!res.confirm) {
        return
      }
      try {
        await cancelVehicle(item.id)
        uni.showToast({ title: '已取消', icon: 'success' })
        await loadVehicles()
      } catch (e) {
        // 请求层已提示
      }
    }
  })
}
</script>

<style scoped>
.hero {
  position: relative;
  overflow: hidden;
  height: 290rpx;
  margin-bottom: 24rpx;
  border-radius: 24rpx;
  background: #2f353d;
  box-shadow: 0 16rpx 32rpx rgba(30, 36, 44, 0.2);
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
  background: linear-gradient(100deg, rgba(16, 20, 25, 0.9) 0%, rgba(24, 29, 35, 0.64) 52%, rgba(24, 29, 35, 0.22) 100%);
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
  color: rgba(255, 255, 255, 0.68);
  font-size: 19rpx;
  font-weight: 700;
  letter-spacing: 3rpx;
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

.hero-btn {
  align-self: flex-start;
  margin-top: 20rpx;
  padding: 10rpx 24rpx;
  border: 1rpx solid rgba(255, 255, 255, 0.5);
  border-radius: 999rpx;
  background: rgba(255, 255, 255, 0.2);
  color: #ffffff;
  font-size: 24rpx;
}

.record-card {
  overflow: hidden;
  margin-bottom: 20rpx;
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

.card-main {
  display: flex;
  min-width: 0;
  flex-direction: column;
  padding: 20rpx 22rpx 16rpx;
}

/* 车牌：深色牌面 + 等宽字 */
.plate {
  overflow: hidden;
  margin-right: 16rpx;
  padding: 4rpx 14rpx;
  border: 1rpx solid #2c3a4c;
  border-radius: 10rpx;
  background: linear-gradient(160deg, #263343, #1b2430);
  color: #f6f9ff;
  font-size: 26rpx;
  font-weight: 700;
  letter-spacing: 2rpx;
  line-height: 1.5;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.record-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16rpx;
  padding-top: 16rpx;
  border-top: 1rpx solid #f2f4f8;
}

.record-room {
  font-size: 23rpx;
  color: #9aa1b3;
}

.cancel-link {
  font-size: 24rpx;
  color: #e5484d;
}

.loading-text {
  text-align: center;
  color: #9aa1b3;
  font-size: 24rpx;
  padding: 24rpx 0;
}

.mask {
  position: fixed;
  inset: 0;
  background: rgba(17, 24, 39, 0.45);
  z-index: 90;
  display: flex;
  align-items: flex-end;
}

.sheet {
  width: 100%;
  background: #ffffff;
  border-top-left-radius: 28rpx;
  border-top-right-radius: 28rpx;
  padding: 32rpx 32rpx calc(32rpx + env(safe-area-inset-bottom));
}

.sheet-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24rpx;
}

.sheet-title {
  font-size: 32rpx;
  font-weight: 600;
}

.sheet-close {
  font-size: 44rpx;
  color: #b6bccb;
  line-height: 1;
}

.sheet-empty {
  padding: 40rpx 0;
  text-align: center;
}

.picker-box {
  height: 84rpx;
  background: #f8f3ed;
  border-radius: 14rpx;
  padding: 0 24rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.picker-text {
  font-size: 27rpx;
  color: #1f2430;
}

.picker-arrow {
  color: #9aa1b3;
  font-size: 22rpx;
}
</style>
