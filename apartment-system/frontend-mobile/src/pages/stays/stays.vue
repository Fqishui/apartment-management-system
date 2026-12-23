<template>
  <view class="page-body">
    <view class="chip-row">
      <view
        v-for="item in filters"
        :key="item.value"
        class="chip"
        :class="filter === item.value ? 'chip-active' : 'chip-normal'"
        @click="changeFilter(item.value)"
      >
        {{ item.label }}
      </view>
    </view>

    <view v-for="stay in stays" :key="stay.id" class="stay-card">
      <view class="row-between">
        <view>
          <text class="stay-title">{{ stay.buildingName }} · {{ stay.roomNumber }}</text>
          <text class="stay-sub">入住时间 {{ formatDateTime(stay.actualCheckinAt) }}</text>
        </view>
        <view class="stay-head-right">
          <text v-if="pendingCheckout[stay.id]" class="pending-tag">退房待办结</text>
          <status-tag :text="labelOf(stayStatusMap, stay.stayStatus)" :type="typeOf(stayStatusMap, stay.stayStatus)" />
        </view>
      </view>

      <text v-if="pendingCheckout[stay.id]" class="checkout-hint">
        退房申请已通过，等待物业办结后入住状态才会更新
      </text>

      <view class="stay-grid">
        <view class="stay-cell">
          <text class="stay-cell-label">退房时间</text>
          <text class="stay-cell-value">{{ stay.actualCheckoutAt ? formatDateTime(stay.actualCheckoutAt) : '未退房' }}</text>
        </view>
        <view class="stay-cell">
          <text class="stay-cell-label">入住凭证</text>
          <status-tag
            :text="labelOf(voucherStatusMap, stay.voucherStatus)"
            :type="typeOf(voucherStatusMap, stay.voucherStatus)"
          />
        </view>
      </view>

      <view class="stay-actions">
        <button
          v-if="stay.voucherStatus === 'VALID'"
          class="btn btn-ghost stay-btn"
          @click="handleDownload(stay)"
        >
          下载入住凭证
        </button>
        <button
          v-if="stay.stayStatus === 'ACTIVE'"
          class="btn stay-btn"
          :class="pendingCheckout[stay.id] ? 'btn-disabled' : 'btn-plain'"
          :disabled="!!pendingCheckout[stay.id]"
          @click="goCheckout"
        >
          {{ pendingCheckout[stay.id] ? '退房办理中' : '申请退房' }}
        </button>
        <button class="btn btn-plain stay-btn" @click="goAccess">门禁授权</button>
      </view>
    </view>

    <empty-block v-if="!loading && stays.length === 0" text="暂无入住记录" icon="🛏️" />
    <view v-if="loading" class="loading-text">加载中…</view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { listStays, pageApplications, downloadVoucher } from '@/utils/api'
import { stayStatusMap, voucherStatusMap, labelOf, typeOf } from '@/utils/dict'
import { formatDateTime } from '@/utils/format'

const stays = ref([])
const filter = ref('')
const loading = ref(false)
/** 入住记录 id -> 是否存在“已通过但未办结”的退房申请 */
const pendingCheckout = ref({})

const filters = [
  { label: '全部', value: '' },
  { label: '入住中', value: 'ACTIVE' },
  { label: '已退房', value: 'CLOSED' }
]

onShow(() => {
  loadStays()
  loadPendingCheckout()
})

/** 查询已通过但尚未办结的退房申请，用于提示“退房待办结” */
async function loadPendingCheckout() {
  try {
    const result = await pageApplications({
      applicationType: 'CHECK_OUT',
      applicationStatus: 'APPROVED',
      pageNum: 1,
      pageSize: 50
    })
    const map = {}
    ;(result.list || []).forEach((item) => {
      if (item.relatedStayId) {
        map[item.relatedStayId] = true
      }
    })
    pendingCheckout.value = map
  } catch (e) {
    pendingCheckout.value = {}
  }
}

function changeFilter(value) {
  filter.value = value
  loadStays()
}

async function loadStays() {
  loading.value = true
  try {
    stays.value = await listStays({ stayStatus: filter.value || undefined })
  } catch (e) {
    stays.value = []
  } finally {
    loading.value = false
  }
}

async function handleDownload(stay) {
  try {
    uni.showLoading({ title: '正在生成凭证' })
    await downloadVoucher(stay.id)
    uni.hideLoading()
    uni.showToast({ title: '凭证已下载', icon: 'success' })
  } catch (e) {
    uni.hideLoading()
  }
}

function goCheckout() {
  uni.navigateTo({ url: '/pages/applications/applications' })
}

function goAccess() {
  uni.navigateTo({ url: '/pages/access/access' })
}
</script>

<style scoped>
.chip-row {
  display: flex;
  gap: 16rpx;
  margin-bottom: 22rpx;
}

.chip {
  flex: 1;
  text-align: center;
  padding: 14rpx 0;
  border-radius: 12rpx;
}

.stay-card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 26rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 6rpx 20rpx rgba(31, 36, 48, 0.04);
}

.stay-title {
  display: block;
  font-size: 30rpx;
  font-weight: 600;
}

.stay-sub {
  display: block;
  margin-top: 8rpx;
  font-size: 23rpx;
  color: #8a90a2;
}

.stay-head-right {
  display: flex;
  align-items: center;
}

.pending-tag {
  margin-right: 12rpx;
  padding: 6rpx 16rpx;
  border-radius: 999rpx;
  font-size: 21rpx;
  color: #d97706;
  background: #fff6e6;
}

.checkout-hint {
  display: block;
  margin-top: 14rpx;
  padding: 12rpx 18rpx;
  border-radius: 12rpx;
  font-size: 22rpx;
  color: #b45309;
  background: #fff8ec;
}

.stay-grid {
  display: flex;
  margin-top: 20rpx;
  padding: 20rpx 0;
  border-top: 1rpx solid #f2f4f8;
  border-bottom: 1rpx solid #f2f4f8;
}

.stay-cell {
  flex: 1;
}

.stay-cell-label {
  display: block;
  font-size: 22rpx;
  color: #9aa1b3;
  margin-bottom: 8rpx;
}

.stay-cell-value {
  font-size: 25rpx;
  color: #1f2430;
}

.stay-actions {
  display: flex;
  gap: 16rpx;
  margin-top: 20rpx;
}

.stay-btn {
  flex: 1;
  height: 74rpx;
  line-height: 74rpx;
  font-size: 25rpx;
}

.loading-text {
  text-align: center;
  color: #9aa1b3;
  font-size: 24rpx;
  padding: 24rpx 0;
}
</style>
