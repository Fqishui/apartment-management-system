<template>
  <view class="page-body">
    <view class="hero">
      <image class="hero-img" src="/static/life/visitor.jpg" mode="aspectFill" />
      <view class="hero-veil" />
      <view class="hero-inner">
        <text class="hero-eyebrow">VISITOR SERVICES</text>
        <text class="hero-title">访客预约</text>
        <text class="hero-sub">提交后由物业确认，访客凭预约信息到岗亭登记</text>
        <view class="hero-btn" @click="openForm">＋ 新增预约</view>
      </view>
    </view>

    <view v-for="item in visitors" :key="item.id" class="record-card">
      <image class="card-cover" src="/static/life/visitor.jpg" mode="aspectFill" />

      <view class="card-main">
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
.hero {
  position: relative;
  overflow: hidden;
  height: 290rpx;
  margin-bottom: 24rpx;
  border-radius: 24rpx;
  background: #3a4436;
  box-shadow: 0 16rpx 32rpx rgba(34, 42, 30, 0.18);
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
  background: linear-gradient(100deg, rgba(22, 28, 20, 0.9) 0%, rgba(30, 38, 26, 0.62) 52%, rgba(30, 38, 26, 0.22) 100%);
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

.record-title {
  flex: 1;
  overflow: hidden;
  margin-right: 16rpx;
  color: #1f2430;
  font-size: 30rpx;
  font-weight: 600;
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

.picker-row {
  display: flex;
  gap: 16rpx;
}

.picker-half {
  flex: 1;
}
</style>
