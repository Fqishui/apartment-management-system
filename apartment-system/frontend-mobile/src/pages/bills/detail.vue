<template>
  <view class="page-body" v-if="bill">
    <!-- 账单概况 -->
    <view class="summary">
      <view class="row-between">
        <view class="summary-left">
          <text class="summary-type">{{ bill.feeTypeName || bill.feeType }}</text>
          <text class="summary-period">所属期 {{ bill.period || '-' }}</text>
        </view>
        <status-tag
          :text="labelOf(billStatusMap, bill.billStatus)"
          :type="typeOf(billStatusMap, bill.billStatus)"
        />
      </view>
      <text class="summary-amount">{{ formatAmount(bill.amount) }}</text>
      <view class="summary-meta">
        <text class="summary-meta-item">截止日 {{ formatDate(bill.dueDate) }}</text>
        <text v-if="bill.overdue" class="summary-overdue">已逾期</text>
      </view>
    </view>

    <!-- 账单信息 -->
    <view class="card">
      <view class="card-title">账单信息</view>
      <view class="field">
        <text class="field-label">账单号</text>
        <text class="field-value">{{ bill.billNo || '-' }}</text>
      </view>
      <view class="divider" />
      <view class="field">
        <text class="field-label">费用类型</text>
        <text class="field-value">{{ bill.feeTypeName || bill.feeType || '-' }}</text>
      </view>
      <view class="divider" />
      <view class="field">
        <text class="field-label">所属期</text>
        <text class="field-value">{{ bill.period || '-' }}</text>
      </view>
      <view class="divider" />
      <view class="field">
        <text class="field-label">应缴金额</text>
        <text class="field-value field-value--amount">{{ formatAmount(bill.amount) }}</text>
      </view>
      <view class="divider" />
      <view class="field">
        <text class="field-label">截止日期</text>
        <text class="field-value">{{ formatDate(bill.dueDate) }}</text>
      </view>
      <view class="divider" />
      <view class="field">
        <text class="field-label">账单状态</text>
        <text class="field-value">{{ labelOf(billStatusMap, bill.billStatus) }}</text>
      </view>
      <view class="divider" />
      <view class="field">
        <text class="field-label">房源</text>
        <text class="field-value">{{ bill.buildingName }} · {{ bill.roomNumber }}</text>
      </view>
      <view class="divider" />
      <view class="field">
        <text class="field-label">生成时间</text>
        <text class="field-value">{{ formatDateTime(bill.createdAt) }}</text>
      </view>
      <view v-if="bill.paidAt">
        <view class="divider" />
        <view class="field">
          <text class="field-label">缴费时间</text>
          <text class="field-value">{{ formatDateTime(bill.paidAt) }}</text>
        </view>
      </view>
      <view v-if="bill.refundedAt">
        <view class="divider" />
        <view class="field">
          <text class="field-label">退款时间</text>
          <text class="field-value">{{ formatDateTime(bill.refundedAt) }}</text>
        </view>
      </view>
      <view v-if="bill.remark">
        <view class="divider" />
        <view class="field">
          <text class="field-label">备注</text>
          <text class="field-value">{{ bill.remark }}</text>
        </view>
      </view>
    </view>

    <!-- 操作 -->
    <button
      v-if="bill.billStatus === 'PENDING'"
      class="btn btn-primary pay-btn"
      :disabled="paying"
      @click="payNow"
    >
      {{ paying ? '处理中…' : '立即缴费' }}
    </button>
    <button class="btn btn-plain pay-btn" @click="goRecords">查看缴费记录</button>
    <text class="pay-tip">缴费为模拟支付，仅用于演示，不会真实扣款。</text>
  </view>

  <view v-else-if="loading" class="loading-text">加载中…</view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { billDetail, payBill, confirmPayment } from '@/utils/api'
import { labelOf, typeOf } from '@/utils/dict'
import { formatDateTime, formatDate, makeRequestKey } from '@/utils/format'
import { billStatusMap, formatAmount } from './dict'

const billId = ref(null)
const bill = ref(null)
const loading = ref(false)
const paying = ref(false)

onLoad((options) => {
  billId.value = options.id || null
})

onShow(() => {
  if (billId.value) {
    loadDetail()
  }
})

async function loadDetail() {
  loading.value = true
  try {
    bill.value = await billDetail(billId.value)
  } catch (e) {
    // 请求层已提示
  } finally {
    loading.value = false
  }
}

function payNow() {
  if (paying.value || !bill.value) {
    return
  }
  uni.showModal({
    title: '确认缴费',
    content: `模拟支付，不会真实扣款。\n账单 ${bill.value.billNo}\n金额 ${formatAmount(bill.value.amount)}`,
    confirmText: '确认缴费',
    success: (res) => {
      if (res.confirm) {
        doPay()
      }
    }
  })
}

async function doPay() {
  paying.value = true
  uni.showLoading({ title: '支付处理中…', mask: true })
  let result = null
  try {
    const order = await payBill(bill.value.id, { requestKey: makeRequestKey('bill-pay') })
    result = await confirmPayment(order.orderNo)
  } catch (e) {
    // 请求层已提示
  } finally {
    uni.hideLoading()
    paying.value = false
  }
  if (!result) {
    return
  }
  uni.showToast({ title: '缴费成功', icon: 'success' })
  await loadDetail()
  uni.showModal({
    title: '缴费成功',
    content: `凭证号：${result.recordNo}\n缴费金额：${formatAmount(result.amount)}\n缴费时间：${formatDateTime(
      result.paidAt
    )}`,
    showCancel: false,
    confirmText: '知道了'
  })
}

function goRecords() {
  uni.navigateTo({ url: '/pages/bills/records' })
}
</script>

<style scoped>
.summary {
  background: linear-gradient(150deg, #2b6df6, #4f8bff);
  border-radius: 20rpx;
  padding: 28rpx 30rpx;
  margin-bottom: 24rpx;
  color: #ffffff;
  box-shadow: 0 10rpx 26rpx rgba(43, 109, 246, 0.22);
}

.summary-left {
  flex: 1;
  margin-right: 16rpx;
}

.summary-type {
  display: block;
  font-size: 32rpx;
  font-weight: 700;
}

.summary-period {
  display: block;
  margin-top: 8rpx;
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.85);
}

.summary-amount {
  display: block;
  margin-top: 22rpx;
  font-size: 56rpx;
  font-weight: 700;
}

.summary-meta {
  display: flex;
  align-items: center;
  margin-top: 12rpx;
}

.summary-meta-item {
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.85);
}

.summary-overdue {
  margin-left: 14rpx;
  padding: 4rpx 14rpx;
  border-radius: 999rpx;
  background: rgba(255, 255, 255, 0.22);
  color: #ffe1a8;
  font-size: 21rpx;
}

.field-value--amount {
  color: #e5484d;
  font-weight: 600;
}

.pay-btn {
  margin-top: 20rpx;
}

.pay-tip {
  display: block;
  margin-top: 18rpx;
  text-align: center;
  font-size: 21rpx;
  color: #b6bccb;
}

.loading-text {
  text-align: center;
  color: #9aa1b3;
  font-size: 24rpx;
  padding: 60rpx 0;
}
</style>
