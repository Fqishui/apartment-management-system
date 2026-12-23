<template>
  <view class="page-body">
    <!-- 缴费概况 -->
    <view class="summary">
      <view class="summary-row">
        <view class="summary-item">
          <text class="summary-label">待缴金额</text>
          <text class="summary-value">{{ formatAmount(summary.pendingAmount) }}</text>
          <text class="summary-sub">{{ summary.pendingCount || 0 }} 笔待缴</text>
        </view>
        <view class="summary-line" />
        <view class="summary-item">
          <text class="summary-label">逾期金额</text>
          <text class="summary-value summary-value--danger">{{ formatAmount(summary.overdueAmount) }}</text>
          <text class="summary-sub summary-sub--danger">{{ summary.overdueCount || 0 }} 笔已逾期</text>
        </view>
      </view>
      <view class="summary-foot">
        <text class="summary-paid">
          本年已缴 {{ formatAmount(summary.paidAmount) }} · {{ summary.paidCount || 0 }} 笔
        </text>
        <text class="summary-link" @click="goRecords">缴费记录 ›</text>
      </view>
    </view>

    <!-- 状态筛选 -->
    <view class="chip-row">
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

    <!-- 账单列表 -->
    <view v-for="bill in bills" :key="bill.id" class="bill-card" @click="openDetail(bill.id)">
      <view class="row-between">
        <view class="bill-head-left">
          <text class="bill-type">{{ bill.feeTypeName || bill.feeType }}</text>
          <text class="bill-period">所属期 {{ bill.period || '-' }}</text>
        </view>
        <status-tag
          :text="labelOf(billStatusMap, bill.billStatus)"
          :type="typeOf(billStatusMap, bill.billStatus)"
        />
      </view>

      <view class="bill-middle">
        <text class="bill-amount">{{ formatAmount(bill.amount) }}</text>
        <text v-if="bill.overdue" class="overdue-tag">已逾期</text>
      </view>

      <view class="bill-meta">
        <text class="bill-meta-text">房源 {{ bill.buildingName }} · {{ bill.roomNumber }}</text>
        <text class="bill-meta-text">截止日 {{ formatDate(bill.dueDate) }}</text>
      </view>

      <view class="bill-foot">
        <text class="bill-no">账单号 {{ bill.billNo }}</text>
        <button
          v-if="bill.billStatus === 'PENDING'"
          class="btn btn-primary bill-btn"
          :disabled="payingId === bill.id"
          @click.stop="payNow(bill)"
        >
          {{ payingId === bill.id ? '处理中…' : '立即缴费' }}
        </button>
        <text v-else class="bill-link">查看详情 ›</text>
      </view>
    </view>

    <list-skeleton v-if="loading && bills.length === 0" :rows="3" />
    <empty-block
      v-else-if="!loading && loadError"
      text="账单加载失败，检查网络后重试"
      icon="⚠️"
    >
      <view class="retry-btn" @click="reload">重新加载</view>
    </empty-block>
    <empty-block v-else-if="!loading && bills.length === 0" text="暂无账单，按时缴费更安心" icon="🧾" />
    <view v-if="loading && bills.length > 0" class="loading-text">加载中…</view>
    <view v-else-if="bills.length > 0 && bills.length >= total" class="loading-text">没有更多了</view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad, onShow, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import {
  pageBills,
  billSummary,
  payBill,
  confirmPayment,
  paymentOrderStatus,
  paymentChannel
} from '@/utils/api'
import { openAlipayCashier, pollOrderPaid } from '@/utils/alipay'
import { labelOf, typeOf } from '@/utils/dict'
import { formatDateTime, formatDate, makeRequestKey } from '@/utils/format'
import { billStatusMap, formatAmount } from './dict'

const bills = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 10
const loading = ref(false)
/** 首屏请求失败标记：展示重试态而不是空列表 */
const loadError = ref(false)
const summary = ref({})
const statusFilter = ref('')
const payingId = ref(null)

// 支付渠道：初始化时拉取一次，失败时按模拟支付展示文案
const payChannel = ref('MOCK')
const isAlipay = computed(() => payChannel.value === 'ALIPAY')

const statusFilters = [
  { label: '全部', value: '' },
  { label: '待缴', value: 'PENDING' },
  { label: '已缴', value: 'PAID' }
]

onLoad(() => {
  loadPayChannel()
})

onShow(() => {
  reload()
})

onPullDownRefresh(async () => {
  await reload()
  uni.stopPullDownRefresh()
})

onReachBottom(() => {
  if (bills.value.length < total.value && !loading.value) {
    pageNum.value += 1
    loadBills()
  }
})

function changeStatus(value) {
  statusFilter.value = value
  reload()
}

async function reload() {
  pageNum.value = 1
  bills.value = []
  total.value = 0
  await Promise.all([loadBills(), loadSummary()])
}

async function loadPayChannel() {
  try {
    const result = await paymentChannel()
    payChannel.value = result?.channel === 'ALIPAY' ? 'ALIPAY' : 'MOCK'
  } catch (e) {
    payChannel.value = 'MOCK'
  }
}

async function loadSummary() {
  try {
    summary.value = (await billSummary()) || {}
  } catch (e) {
    summary.value = {}
  }
}

async function loadBills() {
  if (loading.value) {
    return
  }
  loading.value = true
  try {
    const page = await pageBills({
      status: statusFilter.value || undefined,
      pageNum: pageNum.value,
      pageSize
    })
    loadError.value = false
    total.value = page.total || 0
    bills.value = pageNum.value === 1 ? page.list || [] : bills.value.concat(page.list || [])
  } catch (e) {
    // 首屏失败时展示重试态，请求层已有 toast 提示
    loadError.value = bills.value.length === 0
  } finally {
    loading.value = false
  }
}

function openDetail(id) {
  uni.navigateTo({ url: `/pages/bills/detail?id=${id}` })
}

function goRecords() {
  uni.navigateTo({ url: '/pages/bills/records' })
}

/** 缴费入口：先二次确认（提示文案随支付渠道变化），再依次下单与确认支付 */
function payNow(bill) {
  if (payingId.value) {
    return
  }
  const tip = isAlipay.value
    ? '将跳转支付宝收银台完成支付（沙箱环境不会产生真实扣款）'
    : '模拟支付，不会真实扣款。'
  uni.showModal({
    title: isAlipay.value ? '前往支付宝支付' : '确认缴费',
    content: `${tip}\n账单 ${bill.billNo}\n金额 ${formatAmount(bill.amount)}`,
    confirmText: '确认缴费',
    success: (res) => {
      if (res.confirm) {
        doPay(bill.id)
      }
    }
  })
}

async function doPay(id) {
  payingId.value = id
  uni.showLoading({ title: '支付处理中…', mask: true })
  let order = null
  let result = null
  try {
    order = await payBill(id, { requestKey: makeRequestKey('bill-pay'), terminal: 'H5' })
    // 后端返回收银台表单时走支付宝跳转，否则维持原有模拟支付流程
    if (!(order && order.payForm)) {
      result = await confirmPayment(order.orderNo)
    }
  } catch (e) {
    // 请求层已提示
  } finally {
    uni.hideLoading()
    payingId.value = null
  }
  if (order && order.payForm) {
    if (!openAlipayCashier(order.payForm)) {
      uni.showToast({ title: '浏览器拦截了新窗口，请允许弹出窗口后重试', icon: 'none' })
      return
    }
    uni.showToast({ title: '已打开支付宝收银台，支付完成后本页会自动刷新', icon: 'none' })
    pollOrderPaid(order.orderNo, paymentOrderStatus).then(async (paid) => {
      if (paid) {
        uni.showToast({ title: '支付成功', icon: 'success' })
        await reload()
      } else {
        uni.showToast({ title: '支付结果确认中，请稍后刷新页面查看', icon: 'none' })
      }
    })
    return
  }
  if (!result) {
    return
  }
  uni.showToast({ title: '缴费成功', icon: 'success' })
  await reload()
  uni.showModal({
    title: '缴费成功',
    content: `凭证号：${result.recordNo}\n缴费金额：${formatAmount(result.amount)}\n缴费时间：${formatDateTime(
      result.paidAt
    )}`,
    showCancel: false,
    confirmText: '知道了'
  })
}
</script>

<style scoped>
.summary {
  background: linear-gradient(150deg, #d9782f, #e8974c);
  border-radius: 24rpx;
  padding: 28rpx 30rpx 22rpx;
  margin-bottom: 24rpx;
  color: #ffffff;
  box-shadow: 0 10rpx 26rpx rgba(217, 120, 47, 0.24);
}

.summary-row {
  display: flex;
  align-items: center;
}

.summary-item {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.summary-line {
  width: 1rpx;
  height: 72rpx;
  background: rgba(255, 255, 255, 0.3);
  margin: 0 24rpx;
}

.summary-label {
  font-size: 23rpx;
  color: rgba(255, 255, 255, 0.85);
}

.summary-value {
  margin-top: 8rpx;
  font-size: 40rpx;
  font-weight: 700;
}

.summary-value--danger {
  color: #ffe1a8;
}

.summary-sub {
  margin-top: 6rpx;
  font-size: 21rpx;
  color: rgba(255, 255, 255, 0.8);
}

.summary-sub--danger {
  color: #ffe1a8;
}

.summary-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 22rpx;
  padding-top: 18rpx;
  border-top: 1rpx solid rgba(255, 255, 255, 0.24);
}

.summary-paid {
  font-size: 21rpx;
  color: rgba(255, 255, 255, 0.85);
}

.summary-link {
  font-size: 23rpx;
  color: #ffffff;
}

.chip-row {
  display: flex;
  gap: 16rpx;
  margin-bottom: 22rpx;
}

.bill-card {
  background: #ffffff;
  border-radius: 24rpx;
  padding: 26rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 8rpx 22rpx rgba(84, 58, 34, 0.05);
}

.bill-head-left {
  flex: 1;
  margin-right: 16rpx;
}

.bill-type {
  display: block;
  font-size: 30rpx;
  font-weight: 600;
}

.bill-period {
  display: block;
  margin-top: 6rpx;
  font-size: 22rpx;
  color: #8d8175;
}

.bill-middle {
  display: flex;
  align-items: center;
  margin-top: 18rpx;
}

.bill-amount {
  font-size: 40rpx;
  font-weight: 700;
  color: #e5484d;
}

.overdue-tag {
  margin-left: 14rpx;
  padding: 4rpx 14rpx;
  border-radius: 999rpx;
  background: #fdecec;
  color: #e5484d;
  font-size: 21rpx;
}

.bill-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 14rpx;
}

.bill-meta-text {
  font-size: 23rpx;
  color: #5a6072;
}

.bill-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 18rpx;
  padding-top: 16rpx;
  border-top: 1rpx solid #f4ece3;
}

.bill-no {
  font-size: 21rpx;
  color: #b3a696;
}

.bill-link {
  font-size: 24rpx;
  color: #d9782f;
}

.bill-btn {
  height: 60rpx;
  line-height: 60rpx;
  font-size: 24rpx;
  padding: 0 28rpx;
  border-radius: 999rpx;
}

.loading-text {
  text-align: center;
  color: #9aa1b3;
  font-size: 24rpx;
  padding: 24rpx 0;
}
</style>
