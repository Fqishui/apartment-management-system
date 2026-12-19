<template>
  <view class="page-body" v-if="application">
    <!-- 状态概要 -->
    <view class="summary">
      <view class="row-between">
        <text class="summary-title">{{ application.buildingName }} · {{ application.roomNumber }}</text>
        <status-tag
          :text="labelOf(applicationStatusMap, application.applicationStatus)"
          :type="typeOf(applicationStatusMap, application.applicationStatus)"
        />
      </view>
      <text class="summary-sub">{{ labelOf(applicationTypeMap, application.applicationType) }}</text>
      <view class="summary-meta">
        <text class="summary-meta-item">提交时间 {{ formatDateTime(application.submittedAt) }}</text>
        <text class="summary-meta-item">最近更新 {{ formatDateTime(application.updatedAt) }}</text>
      </view>
      <text class="summary-remark" v-if="application.remark">申请说明：{{ application.remark }}</text>
    </view>

    <!-- 审批进度 -->
    <view class="card">
      <view class="card-title">审批进度</view>
      <view v-if="approvals.length === 0" class="waiting">
        <text class="waiting-text">管理员正在处理你的申请，请耐心等待</text>
      </view>
      <view v-for="(item, index) in approvals" :key="item.id" class="timeline-item">
        <view class="timeline-dot" :class="dotClass(item.processResult)" />
        <view class="timeline-line" v-if="index < approvals.length - 1" />
        <view class="timeline-content">
          <view class="row-between">
            <text class="timeline-title">{{ stageText(item.processStage) }}</text>
            <text class="timeline-result" :class="resultClass(item.processResult)">
              {{ resultText(item.processResult) }}
            </text>
          </view>
          <text class="timeline-opinion">{{ item.opinion || '无处理意见' }}</text>
          <text class="timeline-time">{{ formatDateTime(item.processedAt) }}</text>
        </view>
      </view>
    </view>

    <!-- 关联入住信息 -->
    <view class="card" v-if="stay">
      <view class="card-title">关联入住</view>
      <view class="field">
        <text class="field-label">房源</text>
        <text class="field-value">{{ stay.buildingName }} · {{ stay.roomNumber }}</text>
      </view>
      <view class="divider" />
      <view class="field">
        <text class="field-label">入住时间</text>
        <text class="field-value">{{ formatDateTime(stay.actualCheckinAt) }}</text>
      </view>
      <view class="divider" />
      <view class="field">
        <text class="field-label">退房时间</text>
        <text class="field-value">{{ stay.actualCheckoutAt ? formatDateTime(stay.actualCheckoutAt) : '未退房' }}</text>
      </view>
      <view class="divider" />
      <view class="field">
        <text class="field-label">入住状态</text>
        <status-tag :text="labelOf(stayStatusMap, stay.stayStatus)" :type="typeOf(stayStatusMap, stay.stayStatus)" />
      </view>
      <view class="divider" />
      <view class="field">
        <text class="field-label">入住凭证</text>
        <status-tag :text="labelOf(voucherStatusMap, stay.voucherStatus)" :type="typeOf(voucherStatusMap, stay.voucherStatus)" />
      </view>
      <button v-if="stay.voucherStatus === 'VALID'" class="btn btn-ghost voucher-btn" @click="downloadVoucher(stay.id)">
        下载入住凭证
      </button>
    </view>
  </view>

  <view v-else class="loading-box">
    <text class="muted">{{ loadFailed ? '申请不存在或无权查看' : '加载中…' }}</text>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { applicationProgress, downloadVoucher } from '@/utils/api'
import {
  applicationStatusMap,
  applicationTypeMap,
  stayStatusMap,
  voucherStatusMap,
  labelOf,
  typeOf
} from '@/utils/dict'
import { formatDateTime } from '@/utils/format'

const application = ref(null)
const approvals = ref([])
const stay = ref(null)
const loadFailed = ref(false)

onLoad(async (options) => {
  try {
    const data = await applicationProgress(options.id)
    application.value = data.application
    approvals.value = data.approvals || []
    stay.value = data.stay || null
  } catch (e) {
    loadFailed.value = true
  }
})

function stageText(stage) {
  if (stage === 'REVIEW') return '管理员审核'
  if (stage === 'COMPLETE') return '退房办结'
  return stage || '处理记录'
}

function resultText(result) {
  if (result === 'APPROVED') return '已通过'
  if (result === 'REJECTED') return '已驳回'
  if (result === 'COMPLETED') return '已办结'
  return result || '-'
}

function resultClass(result) {
  if (result === 'APPROVED' || result === 'COMPLETED') return 'result-ok'
  if (result === 'REJECTED') return 'result-bad'
  return ''
}

function dotClass(result) {
  if (result === 'APPROVED' || result === 'COMPLETED') return 'dot-ok'
  if (result === 'REJECTED') return 'dot-bad'
  return 'dot-pending'
}
</script>

<style scoped>
.summary {
  background: linear-gradient(150deg, #2b6df6, #4f8bff);
  border-radius: 22rpx;
  padding: 30rpx;
  color: #ffffff;
  margin-bottom: 24rpx;
}

.summary-title {
  font-size: 32rpx;
  font-weight: 600;
}

.summary-sub {
  display: block;
  margin-top: 8rpx;
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.85);
}

.summary-meta {
  margin-top: 22rpx;
  padding-top: 20rpx;
  border-top: 1rpx solid rgba(255, 255, 255, 0.25);
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}

.summary-meta-item {
  font-size: 23rpx;
  color: rgba(255, 255, 255, 0.85);
}

.summary-remark {
  display: block;
  margin-top: 16rpx;
  font-size: 24rpx;
  color: #ffffff;
  line-height: 1.6;
}

.waiting {
  padding: 24rpx 0;
}

.waiting-text {
  font-size: 25rpx;
  color: #8a90a2;
}

.timeline-item {
  position: relative;
  padding-left: 44rpx;
  padding-bottom: 28rpx;
}

.timeline-item:last-child {
  padding-bottom: 0;
}

.timeline-dot {
  position: absolute;
  left: 6rpx;
  top: 8rpx;
  width: 18rpx;
  height: 18rpx;
  border-radius: 50%;
}

.dot-ok {
  background: #16a34a;
}

.dot-bad {
  background: #e5484d;
}

.dot-pending {
  background: #f59e0b;
}

.timeline-line {
  position: absolute;
  left: 14rpx;
  top: 30rpx;
  bottom: 4rpx;
  width: 2rpx;
  background: #eef0f5;
}

.timeline-content {
  background: #f8f9fc;
  border-radius: 14rpx;
  padding: 18rpx 20rpx;
}

.timeline-title {
  font-size: 26rpx;
  font-weight: 600;
}

.timeline-result {
  font-size: 23rpx;
  color: #8a90a2;
}

.result-ok {
  color: #16a34a;
}

.result-bad {
  color: #e5484d;
}

.timeline-opinion {
  display: block;
  margin-top: 10rpx;
  font-size: 24rpx;
  color: #5a6072;
  line-height: 1.6;
}

.timeline-time {
  display: block;
  margin-top: 8rpx;
  font-size: 22rpx;
  color: #9aa1b3;
}

.voucher-btn {
  margin-top: 24rpx;
}

.loading-box {
  padding: 120rpx 0;
  text-align: center;
}
</style>
