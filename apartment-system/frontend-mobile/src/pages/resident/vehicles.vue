<template>
  <view class="page-body">
    <view class="banner">
      <text class="banner-title">车辆登记</text>
      <text class="banner-text">登记车牌后由物业确认，确认后可按社区规定进出。</text>
      <view class="banner-btn" @click="openForm">＋ 新增登记</view>
    </view>

    <view v-for="item in vehicles" :key="item.id" class="record-card">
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
.banner {
  background: linear-gradient(150deg, #2b6df6, #4f8bff);
  border-radius: 20rpx;
  padding: 28rpx 30rpx;
  margin-bottom: 24rpx;
  color: #ffffff;
  position: relative;
}

.banner-title {
  display: block;
  font-size: 32rpx;
  font-weight: 700;
}

.banner-text {
  display: block;
  margin-top: 10rpx;
  font-size: 23rpx;
  color: rgba(255, 255, 255, 0.85);
  line-height: 1.6;
  padding-right: 150rpx;
}

.banner-btn {
  position: absolute;
  right: 26rpx;
  bottom: 28rpx;
  background: rgba(255, 255, 255, 0.22);
  border: 1rpx solid rgba(255, 255, 255, 0.5);
  color: #ffffff;
  font-size: 24rpx;
  padding: 10rpx 20rpx;
  border-radius: 999rpx;
}

.record-card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 26rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 6rpx 20rpx rgba(31, 36, 48, 0.04);
}

.plate {
  font-size: 32rpx;
  font-weight: 700;
  letter-spacing: 2rpx;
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
  background: #f6f7fb;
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
