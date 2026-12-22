<template>
  <view class="page-body">
    <view v-for="item in records" :key="item.recordNo" class="record-card">
      <view class="row-between">
        <view class="record-left">
          <text class="record-type">{{ item.feeTypeName || item.feeType }}</text>
          <text class="record-period">所属期 {{ item.period || '-' }}</text>
        </view>
        <text class="record-amount">{{ formatAmount(item.amount) }}</text>
      </view>

      <view class="record-meta">
        <view class="record-cell">
          <text class="record-label">凭证号</text>
          <text class="record-value">{{ item.recordNo || '-' }}</text>
        </view>
        <view class="record-cell">
          <text class="record-label">账单号</text>
          <text class="record-value">{{ item.billNo || '-' }}</text>
        </view>
        <view class="record-cell">
          <text class="record-label">缴费方式</text>
          <status-tag
            :text="labelOf(payMethodMap, item.payMethod)"
            :type="typeOf(payMethodMap, item.payMethod)"
          />
        </view>
        <view class="record-cell">
          <text class="record-label">缴费时间</text>
          <text class="record-value">{{ formatDateTime(item.paidAt) }}</text>
        </view>
      </view>
    </view>

    <empty-block v-if="!loading && records.length === 0" text="暂无缴费记录" icon="🧾" />
    <view v-if="loading" class="loading-text">加载中…</view>
    <view v-else-if="records.length > 0 && records.length >= total" class="loading-text">
      没有更多了
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow, onReachBottom } from '@dcloudio/uni-app'
import { pagePayments } from '@/utils/api'
import { labelOf, typeOf } from '@/utils/dict'
import { formatDateTime } from '@/utils/format'
import { payMethodMap, formatAmount } from './dict'

const records = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 10
const loading = ref(false)

onShow(() => {
  reload()
})

onReachBottom(() => {
  if (records.value.length < total.value && !loading.value) {
    pageNum.value += 1
    loadRecords()
  }
})

async function reload() {
  pageNum.value = 1
  records.value = []
  total.value = 0
  await loadRecords()
}

async function loadRecords() {
  if (loading.value) {
    return
  }
  loading.value = true
  try {
    const page = await pagePayments({ pageNum: pageNum.value, pageSize })
    total.value = page.total || 0
    records.value =
      pageNum.value === 1 ? page.list || [] : records.value.concat(page.list || [])
  } catch (e) {
    // 请求层已提示
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.record-card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 26rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 6rpx 20rpx rgba(31, 36, 48, 0.04);
}

.record-left {
  flex: 1;
  margin-right: 16rpx;
}

.record-type {
  display: block;
  font-size: 30rpx;
  font-weight: 600;
}

.record-period {
  display: block;
  margin-top: 6rpx;
  font-size: 22rpx;
  color: #8a90a2;
}

.record-amount {
  font-size: 36rpx;
  font-weight: 700;
  color: #16a34a;
}

.record-meta {
  margin-top: 18rpx;
  padding-top: 16rpx;
  border-top: 1rpx solid #f2f4f8;
}

.record-cell {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8rpx 0;
}

.record-label {
  font-size: 23rpx;
  color: #8a90a2;
  flex-shrink: 0;
  margin-right: 20rpx;
}

.record-value {
  font-size: 24rpx;
  color: #1f2430;
  text-align: right;
  word-break: break-all;
}

.loading-text {
  text-align: center;
  color: #9aa1b3;
  font-size: 24rpx;
  padding: 24rpx 0;
}
</style>
