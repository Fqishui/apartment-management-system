<template>
  <view class="page-body">
    <view class="banner">
      <text class="banner-title">访客预约</text>
      <text class="banner-text">提交后由物业确认，访客凭预约信息到访登记。</text>
      <view class="banner-btn" @click="openForm">＋ 新增预约</view>
    </view>

    <view v-for="item in visitors" :key="item.id" class="record-card">
      <view class="row-between">
        <text class="record-title">{{ item.visitorName }}</text>
        <status-tag :text="labelOf(recordStatusMap, item.recordStatus)" :type="typeOf(recordStatusMap, item.recordStatus)" />
      </view>
      <view class="field">
        <text class="field-label">联系电话</text>
        <text class="field-value">{{ item.visitorPhone }}</text>
      </view>
      <view class="field">
        <text class="field-label">到访时间</text>
        <text class="field-value">{{ formatDateTime(item.expectedArriveAt) }}</text>
      </view>
      <view class="field">
        <text class="field-label">来访事由</text>
        <text class="field-value">{{ item.visitReason || '-' }}</text>
      </view>
      <view class="record-foot">
        <text class="record-room">{{ item.buildingName }} · {{ item.roomNumber }}</text>
        <text v-if="item.recordStatus === 'SUBMITTED'" class="cancel-link" @click="handleCancel(item)">取消预约</text>
      </view>
    </view>

    <empty-block v-if="!loading && visitors.length === 0" text="暂无访客预约" icon="👥" />
    <view v-if="loading" class="loading-text">加载中…</view>

    <!-- 新增弹层 -->
    <view v-if="formVisible" class="mask" @click="closeForm">
      <view class="sheet" @click.stop>
        <view class="sheet-head">
          <text class="sheet-title">新增访客预约</text>
          <text class="sheet-close" @click="closeForm">×</text>
        </view>

        <view v-if="activeStays.length === 0" class="sheet-empty">
          <text class="muted">暂无入住中的记录，需先完成入住才能预约访客。</text>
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
            <text class="form-label">访客姓名</text>
            <input class="form-input" v-model="form.visitorName" placeholder="请输入访客姓名" maxlength="50" />
          </view>

          <view class="form-item">
            <text class="form-label">访客电话</text>
            <input class="form-input" v-model="form.visitorPhone" type="number" placeholder="11 位手机号" maxlength="11" />
          </view>

          <view class="form-item">
            <text class="form-label">预计到访</text>
            <view class="picker-row">
              <picker mode="date" :value="form.date" @change="onDateChange">
                <view class="picker-box picker-half">
                  <text class="picker-text">{{ form.date }}</text>
                </view>
              </picker>
              <picker mode="time" :value="form.time" @change="onTimeChange">
                <view class="picker-box picker-half">
                  <text class="picker-text">{{ form.time }}</text>
                </view>
              </picker>
            </view>
          </view>

          <view class="form-item">
            <text class="form-label">来访事由</text>
            <textarea class="form-textarea" v-model="form.visitReason" maxlength="255" placeholder="如探亲、送快递（选填）" />
          </view>

          <button class="btn btn-primary" :disabled="submitting" @click="handleSubmit">
            {{ submitting ? '提交中…' : '提交预约' }}
          </button>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { listVisitors, submitVisitor, cancelVisitor, listStays } from '@/utils/api'
import { recordStatusMap, labelOf, typeOf } from '@/utils/dict'
import { formatDateTime, nowText } from '@/utils/format'

const visitors = ref([])
const loading = ref(false)
const formVisible = ref(false)
const submitting = ref(false)
const activeStays = ref([])
const stayIndex = ref(0)

const form = reactive({
  visitorName: '',
  visitorPhone: '',
  date: '',
  time: '09:00',
  visitReason: ''
})

const stayLabels = computed(() =>
  activeStays.value.map((item) => `${item.buildingName} · ${item.roomNumber}`)
)

onShow(() => {
  loadVisitors()
})

async function loadVisitors() {
  loading.value = true
  try {
    visitors.value = await listVisitors()
  } catch (e) {
    visitors.value = []
  } finally {
    loading.value = false
  }
}

async function openForm() {
  const now = nowText()
  form.date = now.slice(0, 10)
  form.time = now.slice(11)
  form.visitorName = ''
  form.visitorPhone = ''
  form.visitReason = ''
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

function onDateChange(event) {
  form.date = event.detail.value
}

function onTimeChange(event) {
  form.time = event.detail.value
}

async function handleSubmit() {
  if (submitting.value) {
    return
  }
  if (!activeStays.value.length) {
    return
  }
  if (!form.visitorName.trim()) {
    uni.showToast({ title: '请填写访客姓名', icon: 'none' })
    return
  }
  if (!/^1[3-9]\d{9}$/.test(form.visitorPhone)) {
    uni.showToast({ title: '请填写正确的手机号', icon: 'none' })
    return
  }
  submitting.value = true
  try {
    await submitVisitor({
      stayId: activeStays.value[stayIndex.value].id,
      visitorName: form.visitorName.trim(),
      visitorPhone: form.visitorPhone,
      expectedArriveAt: `${form.date} ${form.time}:00`,
      visitReason: form.visitReason.trim() || undefined
    })
    formVisible.value = false
    uni.showToast({ title: '预约已提交', icon: 'success' })
    await loadVisitors()
  } catch (e) {
    // 请求层已提示
  } finally {
    submitting.value = false
  }
}

function handleCancel(item) {
  uni.showModal({
    title: '取消预约',
    content: `确认取消访客「${item.visitorName}」的预约？`,
    success: async (res) => {
      if (!res.confirm) {
        return
      }
      try {
        await cancelVisitor(item.id)
        uni.showToast({ title: '已取消', icon: 'success' })
        await loadVisitors()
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
  padding-right: 160rpx;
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

.record-title {
  font-size: 30rpx;
  font-weight: 600;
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
  max-height: 86vh;
  overflow-y: auto;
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

.picker-row {
  display: flex;
  gap: 16rpx;
}

.picker-half {
  flex: 1;
}
</style>
