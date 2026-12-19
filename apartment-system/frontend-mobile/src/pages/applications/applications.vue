<template>
  <view class="page-body">
    <!-- 顶部操作 -->
    <view class="top-bar">
      <view>
        <text class="top-title">我的申请</text>
        <text class="top-sub">入住与退房进度一站式查看</text>
      </view>
      <view class="checkout-btn" @click="openCheckout">申请退房</view>
    </view>

    <!-- 状态筛选 -->
    <scroll-view scroll-x class="status-scroll">
      <view class="status-row">
        <view
          v-for="item in statusFilters"
          :key="item.value"
          class="chip"
          :class="statusFilter === item.value ? 'chip-active' : 'chip-normal'"
          @click="changeStatus(item.value)"
        >
          {{ item.label }}
        </view>
      </view>
    </scroll-view>

    <!-- 类型筛选 -->
    <view class="type-row">
      <text
        v-for="item in typeFilters"
        :key="item.value"
        class="type-item"
        :class="typeFilter === item.value ? 'type-active' : ''"
        @click="changeType(item.value)"
      >
        {{ item.label }}
      </text>
    </view>

    <!-- 申请列表 -->
    <view v-for="item in applications" :key="item.id" class="app-card" @click="openProgress(item.id)">
      <view class="row-between">
        <view class="row">
          <status-tag
            :text="labelOf(applicationTypeMap, item.applicationType)"
            :type="typeOf(applicationTypeMap, item.applicationType)"
          />
          <text class="app-room">{{ item.buildingName }} · {{ item.roomNumber }}</text>
        </view>
        <status-tag
          :text="labelOf(applicationStatusMap, item.applicationStatus)"
          :type="typeOf(applicationStatusMap, item.applicationStatus)"
        />
      </view>
      <text class="app-remark" v-if="item.remark">说明：{{ item.remark }}</text>
      <view class="app-foot">
        <text class="app-time">提交于 {{ formatDateTime(item.submittedAt) }}</text>
        <text class="app-link">查看进度 ›</text>
      </view>
    </view>

    <empty-block v-if="!loading && applications.length === 0" text="暂无申请记录" icon="📄" />
    <view v-if="loading" class="loading-text">加载中…</view>
    <view v-else-if="applications.length > 0 && applications.length >= total" class="loading-text">
      没有更多了
    </view>

    <!-- 退房申请弹层 -->
    <view v-if="checkoutVisible" class="mask" @click="closeCheckout">
      <view class="sheet" @click.stop>
        <view class="sheet-head">
          <text class="sheet-title">申请退房</text>
          <text class="sheet-close" @click="closeCheckout">×</text>
        </view>

        <view v-if="activeStays.length === 0" class="sheet-empty">
          <text class="muted">当前没有入住中的记录，无需申请退房。</text>
        </view>

        <view v-else>
          <text class="form-label">选择入住记录</text>
          <view
            v-for="stay in activeStays"
            :key="stay.id"
            class="stay-option"
            :class="selectedStayId === stay.id ? 'stay-option--active' : ''"
            @click="selectedStayId = stay.id"
          >
            <view>
              <text class="stay-option-title">{{ stay.buildingName }} · {{ stay.roomNumber }}</text>
              <text class="stay-option-sub">入住时间 {{ formatDateTime(stay.actualCheckinAt) }}</text>
            </view>
            <view class="radio" :class="selectedStayId === stay.id ? 'radio--on' : ''" />
          </view>

          <text class="form-label">退房说明</text>
          <textarea class="form-textarea" v-model="checkoutRemark" maxlength="255" placeholder="如预计退房时间、退房原因（选填）" />

          <button class="btn btn-primary sheet-submit" :disabled="submitting" @click="submitCheckout">
            {{ submitting ? '提交中…' : '提交退房申请' }}
          </button>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import { pageApplications, listStays, submitCheckOut } from '@/utils/api'
import {
  applicationStatusMap,
  applicationTypeMap,
  labelOf,
  typeOf
} from '@/utils/dict'
import { formatDateTime, makeRequestKey } from '@/utils/format'

const applications = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 10
const loading = ref(false)
const statusFilter = ref('')
const typeFilter = ref('')

const checkoutVisible = ref(false)
const activeStays = ref([])
const selectedStayId = ref(null)
const checkoutRemark = ref('')
const submitting = ref(false)

const statusFilters = [
  { label: '全部', value: '' },
  { label: '审批中', value: 'SUBMITTED' },
  { label: '已通过', value: 'APPROVED' },
  { label: '已驳回', value: 'REJECTED' },
  { label: '已办结', value: 'COMPLETED' }
]

const typeFilters = [
  { label: '全部类型', value: '' },
  { label: '入住申请', value: 'CHECK_IN' },
  { label: '退房申请', value: 'CHECK_OUT' }
]

onShow(() => {
  reload()
})

onPullDownRefresh(async () => {
  await reload()
  uni.stopPullDownRefresh()
})

onReachBottom(() => {
  if (applications.value.length < total.value && !loading.value) {
    pageNum.value += 1
    loadApplications()
  }
})

function changeStatus(value) {
  statusFilter.value = value
  reload()
}

function changeType(value) {
  typeFilter.value = value
  reload()
}

async function reload() {
  pageNum.value = 1
  applications.value = []
  total.value = 0
  await loadApplications()
}

async function loadApplications() {
  if (loading.value) {
    return
  }
  loading.value = true
  try {
    const page = await pageApplications({
      applicationStatus: statusFilter.value || undefined,
      applicationType: typeFilter.value || undefined,
      pageNum: pageNum.value,
      pageSize
    })
    total.value = page.total || 0
    applications.value =
      pageNum.value === 1 ? page.list || [] : applications.value.concat(page.list || [])
  } catch (e) {
    // 请求层已提示
  } finally {
    loading.value = false
  }
}

function openProgress(id) {
  uni.navigateTo({ url: `/pages/applications/progress?id=${id}` })
}

async function openCheckout() {
  checkoutVisible.value = true
  checkoutRemark.value = ''
  selectedStayId.value = null
  try {
    activeStays.value = await listStays({ stayStatus: 'ACTIVE' })
    if (activeStays.value.length === 1) {
      selectedStayId.value = activeStays.value[0].id
    }
  } catch (e) {
    activeStays.value = []
  }
}

function closeCheckout() {
  checkoutVisible.value = false
}

async function submitCheckout() {
  if (submitting.value) {
    return
  }
  if (!selectedStayId.value) {
    uni.showToast({ title: '请选择入住记录', icon: 'none' })
    return
  }
  submitting.value = true
  try {
    await submitCheckOut({
      stayId: selectedStayId.value,
      remark: checkoutRemark.value.trim() || undefined,
      requestKey: makeRequestKey('checkout')
    })
    checkoutVisible.value = false
    uni.showToast({ title: '退房申请已提交', icon: 'success' })
    await reload()
  } catch (e) {
    // 请求层已提示
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24rpx;
}

.top-title {
  display: block;
  font-size: 36rpx;
  font-weight: 700;
}

.top-sub {
  display: block;
  margin-top: 6rpx;
  font-size: 23rpx;
  color: #8a90a2;
}

.checkout-btn {
  background: #eef3ff;
  color: #2b6df6;
  font-size: 25rpx;
  padding: 14rpx 24rpx;
  border-radius: 999rpx;
}

.status-scroll {
  white-space: nowrap;
  margin-bottom: 12rpx;
}

.status-row {
  display: flex;
  gap: 16rpx;
  padding-bottom: 8rpx;
}

.status-row .chip {
  padding: 12rpx 28rpx;
  margin-right: 0;
}

.type-row {
  display: flex;
  gap: 32rpx;
  margin: 8rpx 4rpx 20rpx;
}

.type-item {
  font-size: 25rpx;
  color: #8a90a2;
  padding-bottom: 8rpx;
  border-bottom: 4rpx solid transparent;
}

.type-active {
  color: #2b6df6;
  font-weight: 600;
  border-bottom-color: #2b6df6;
}

.app-card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 26rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 6rpx 20rpx rgba(31, 36, 48, 0.04);
}

.app-room {
  font-size: 28rpx;
  font-weight: 600;
  margin-left: 12rpx;
}

.app-remark {
  display: block;
  margin-top: 16rpx;
  font-size: 24rpx;
  color: #5a6072;
  line-height: 1.6;
}

.app-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 18rpx;
  padding-top: 16rpx;
  border-top: 1rpx solid #f2f4f8;
}

.app-time {
  font-size: 22rpx;
  color: #9aa1b3;
}

.app-link {
  font-size: 24rpx;
  color: #2b6df6;
}

.loading-text {
  text-align: center;
  color: #9aa1b3;
  font-size: 24rpx;
  padding: 24rpx 0;
}

/* 弹层 */
.mask {
  position: fixed;
  inset: 0;
  background: rgba(17, 24, 39, 0.45);
  /* 高于 H5 底部 tabBar（z-index 998），避免弹窗被底部栏遮挡 */
  z-index: 1000;
  display: flex;
  align-items: flex-end;
}

.sheet {
  width: 100%;
  background: #ffffff;
  border-top-left-radius: 28rpx;
  border-top-right-radius: 28rpx;
  padding: 32rpx 32rpx calc(32rpx + env(safe-area-inset-bottom));
  max-height: 82vh;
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

.stay-option {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border: 2rpx solid #eef0f5;
  border-radius: 16rpx;
  padding: 20rpx 24rpx;
  margin-bottom: 16rpx;
}

.stay-option--active {
  border-color: #2b6df6;
  background: #f7faff;
}

.stay-option-title {
  display: block;
  font-size: 27rpx;
  font-weight: 600;
}

.stay-option-sub {
  display: block;
  margin-top: 6rpx;
  font-size: 22rpx;
  color: #8a90a2;
}

.radio {
  width: 34rpx;
  height: 34rpx;
  border-radius: 50%;
  border: 2rpx solid #d7dbe4;
}

.radio--on {
  border-color: #2b6df6;
  background: radial-gradient(circle, #2b6df6 0%, #2b6df6 45%, #ffffff 48%);
}

.sheet-submit {
  margin-top: 12rpx;
}
</style>
