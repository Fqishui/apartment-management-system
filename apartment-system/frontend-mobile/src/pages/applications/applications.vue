<template>
  <view class="apps-page">
    <!-- 顶部操作 -->
    <view class="top-bar">
      <view>
        <text class="top-title">我的申请</text>
        <text class="top-sub">入住与退房进度一站式查看</text>
      </view>
      <view class="checkout-btn" @click="openCheckout">申请退房</view>
    </view>

    <!-- 筛选：状态胶囊 / 类型胶囊 -->
    <view class="filter-card">
      <scroll-view scroll-x class="pill-scroll">
        <view class="pill-line">
          <view
            v-for="item in statusFilters"
            :key="item.value"
            class="pill"
            :class="statusFilter === item.value ? 'pill-active' : 'pill-normal'"
            @click="changeStatus(item.value)"
          >
            {{ item.label }}
          </view>
        </view>
      </scroll-view>

      <view class="pill-line pill-line--type">
        <view
          v-for="item in typeFilters"
          :key="item.value"
          class="pill pill--sm"
          :class="typeFilter === item.value ? 'pill-active' : 'pill-normal'"
          @click="changeType(item.value)"
        >
          {{ item.label }}
        </view>
      </view>
    </view>

    <view class="list-count" v-if="applications.length > 0">
      <text class="count-label">共</text>
      <text class="count-num">{{ total }}</text>
      <text class="count-label">条申请记录</text>
    </view>

    <!-- 申请列表：左侧房源图 + 右侧标签/标题/状态/时间 -->
    <view v-for="item in applications" :key="item.id" class="app-card" @click="openProgress(item.id)">
      <view class="card-main">
        <image class="app-thumb" :src="imageOf(item)" mode="aspectFill" />
        <view class="app-info">
          <view class="tag-line">
            <status-tag
              :text="labelOf(applicationTypeMap, item.applicationType)"
              :type="typeOf(applicationTypeMap, item.applicationType)"
            />
          </view>
          <text class="app-room">{{ item.buildingName }} · {{ item.roomNumber }}</text>
          <view class="info-foot">
            <status-tag
              :text="labelOf(applicationStatusMap, item.applicationStatus)"
              :type="typeOf(applicationStatusMap, item.applicationStatus)"
            />
            <text class="app-time">{{ formatDateTime(item.submittedAt) }}</text>
          </view>
        </view>
      </view>

      <view class="app-foot">
        <text class="app-remark">{{ item.remark ? `说明：${item.remark}` : '未填写申请说明' }}</text>
        <text class="app-link">查看进度 ›</text>
      </view>
    </view>

    <list-skeleton v-if="loading && applications.length === 0" :rows="3" />
    <empty-block
      v-else-if="!loading && loadError"
      text="申请记录加载失败，检查网络后重试"
      icon="⚠️"
    >
      <view class="retry-btn" @click="reload">重新加载</view>
    </empty-block>
    <empty-block v-else-if="!loading && applications.length === 0" text="暂无申请记录" icon="📄" />
    <view v-if="loading && applications.length > 0" class="loading-text">加载中…</view>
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
import { roomImageById } from '@/utils/room'

const applications = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 10
const loading = ref(false)
/** 首屏请求失败标记：展示重试态而不是空列表 */
const loadError = ref(false)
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

/** 房源图：按 roomId 稳定映射，退房申请等缺 roomId 时退回申请 id */
function imageOf(item) {
  return roomImageById(item.roomId || item.id)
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
    loadError.value = false
    total.value = page.total || 0
    applications.value =
      pageNum.value === 1 ? page.list || [] : applications.value.concat(page.list || [])
  } catch (e) {
    // 首屏失败时展示重试态，请求层已有 toast 提示
    loadError.value = applications.value.length === 0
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
.apps-page {
  /* 与房源页一致的暖白底色；扣除原生导航栏与底部 tabBar 高度 */
  min-height: calc(100vh - var(--window-top, 0px) - var(--window-bottom, 0px));
  background: #f8f4ef;
  padding: 24rpx 24rpx 48rpx;
}

/* ---------- 顶部操作 ---------- */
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
  color: #1f2430;
}

.top-sub {
  display: block;
  margin-top: 6rpx;
  font-size: 23rpx;
  color: #8a90a2;
}

.checkout-btn {
  background: #fff1e3;
  color: #ea580c;
  font-size: 25rpx;
  padding: 14rpx 24rpx;
  border-radius: 999rpx;
}

/* ---------- 筛选胶囊 ---------- */
.filter-card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 20rpx 0 16rpx;
  box-shadow: 0 6rpx 20rpx rgba(120, 90, 60, 0.06);
}

.pill-scroll {
  white-space: nowrap;
}

.pill-line {
  display: flex;
  /* 内容宽度自适应，保证横向可滑动时胶囊不被压缩 */
  width: max-content;
  gap: 14rpx;
  padding: 4rpx 20rpx;
}

.pill-line--type {
  margin-top: 12rpx;
}

.pill {
  flex-shrink: 0;
  padding: 12rpx 28rpx;
  border-radius: 999rpx;
  font-size: 24rpx;
  line-height: 1.4;
}

.pill--sm {
  padding: 10rpx 24rpx;
  font-size: 23rpx;
}

.pill-active {
  background: linear-gradient(135deg, #e08a45, #d9782f);
  color: #ffffff;
  box-shadow: 0 6rpx 16rpx rgba(249, 115, 22, 0.22);
}

.pill-normal {
  background: #f4efe8;
  color: #6b6155;
}

/* ---------- 数量提示 ---------- */
.list-count {
  display: flex;
  align-items: baseline;
  margin: 22rpx 4rpx 14rpx;
}

.count-label {
  font-size: 24rpx;
  color: #8a90a2;
}

.count-num {
  font-size: 30rpx;
  font-weight: 700;
  color: #d9782f;
  margin: 0 6rpx;
}

/* ---------- 申请卡片 ---------- */
.app-card {
  background: #ffffff;
  border-radius: 22rpx;
  padding: 24rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 8rpx 24rpx rgba(120, 90, 60, 0.07);
}

.card-main {
  display: flex;
  align-items: flex-start;
}

.app-thumb {
  flex-shrink: 0;
  width: 96rpx;
  height: 96rpx;
  border-radius: 16rpx;
  background: #f0ece6;
}

.app-info {
  flex: 1;
  min-width: 0;
  margin-left: 20rpx;
}

.tag-line {
  display: flex;
  align-items: center;
}

.app-room {
  display: block;
  margin-top: 10rpx;
  font-size: 30rpx;
  font-weight: 700;
  color: #1f2430;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.info-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 12rpx;
}

.app-time {
  font-size: 22rpx;
  color: #9a9188;
}

.app-foot {
  display: flex;
  align-items: center;
  margin-top: 18rpx;
  padding-top: 16rpx;
  border-top: 1rpx solid #f3ece3;
}

.app-remark {
  flex: 1;
  min-width: 0;
  font-size: 23rpx;
  color: #8a90a2;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.app-link {
  flex-shrink: 0;
  margin-left: 16rpx;
  font-size: 24rpx;
  color: #ea580c;
}

.loading-text {
  text-align: center;
  color: #9a9188;
  font-size: 24rpx;
  padding: 24rpx 0;
}

/* ---------- 弹层 ---------- */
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
  border: 2rpx solid #f1eae1;
  border-radius: 16rpx;
  padding: 20rpx 24rpx;
  margin-bottom: 16rpx;
}

.stay-option--active {
  border-color: #d9782f;
  background: #fdf6ee;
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
  border-color: #d9782f;
  background: radial-gradient(circle, #d9782f 0%, #d9782f 45%, #ffffff 48%);
}

.sheet-submit {
  margin-top: 12rpx;
}
</style>
