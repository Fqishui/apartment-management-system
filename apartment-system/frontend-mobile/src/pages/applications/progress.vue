<template>
  <view class="progress-page" v-if="application">
    <!-- 房源概要 -->
    <view class="room-card">
      <view class="room-main">
        <image class="room-thumb" :src="imageOf(application)" mode="aspectFill" />
        <view class="room-info">
          <text class="room-name">{{ application.buildingName }} · {{ application.roomNumber }}</text>
          <view class="room-tags">
            <status-tag
              :text="labelOf(applicationTypeMap, application.applicationType)"
              :type="typeOf(applicationTypeMap, application.applicationType)"
            />
            <view class="room-head">
              <status-tag
                :text="labelOf(applicationStatusMap, application.applicationStatus)"
                :type="typeOf(applicationStatusMap, application.applicationStatus)"
              />
            </view>
          </view>
          <view class="room-code">
            <text class="code-label">申请编号</text>
            <text class="code-num">#{{ application.id }}</text>
          </view>
        </view>
      </view>

      <view class="room-remark" v-if="application.remark">
        <text class="room-remark-text">申请说明：{{ application.remark }}</text>
      </view>

      <view class="room-meta">
        <text class="room-meta-item">提交 {{ formatDateTime(application.submittedAt) }}</text>
        <text class="room-meta-dot">·</text>
        <text class="room-meta-item">更新 {{ formatDateTime(application.updatedAt) }}</text>
      </view>
    </view>

    <!-- 审批进度 -->
    <view class="card progress-card">
      <view class="card-title">
        <text>审批进度</text>
        <text class="card-tip" v-if="approvals.length > 0">{{ approvals.length }} 条处理记录</text>
      </view>

      <view v-if="approvals.length === 0" class="waiting">
        <text class="waiting-text">物业正在处理你的申请，请耐心等待</text>
      </view>

      <view v-for="(item, index) in approvals" :key="item.id" class="timeline-item">
        <view class="timeline-rail">
          <view class="timeline-dot" :class="dotClass(item.processResult)">
            <text class="timeline-icon">{{ resultIcon(item.processResult) }}</text>
          </view>
          <view class="timeline-line" v-if="index < approvals.length - 1" />
        </view>

        <view class="timeline-body">
          <view class="timeline-head">
            <text class="timeline-stage">{{ stageText(item.processStage) }}</text>
            <text class="timeline-result" :class="resultClass(item.processResult)">
              {{ resultText(item.processResult) }}
            </text>
          </view>

          <view class="timeline-quote">
            <text class="quote-text">{{ item.opinion || '暂无处理意见' }}</text>
          </view>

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
import { roomImageById } from '@/utils/room'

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

/** 房源缩略图：按 roomId 稳定映射，缺失时退回申请 id */
function imageOf(item) {
  return roomImageById((item && (item.roomId || item.id)) || 0)
}

function stageText(stage) {
  if (stage === 'REVIEW') return '物业审核'
  if (stage === 'COMPLETE') return '退房办结'
  return stage || '处理记录'
}

function resultText(result) {
  if (result === 'APPROVED') return '已通过'
  if (result === 'REJECTED') return '已驳回'
  if (result === 'COMPLETED') return '已办结'
  return result || '-'
}

function resultIcon(result) {
  if (result === 'APPROVED' || result === 'COMPLETED') return '✓'
  if (result === 'REJECTED') return '✕'
  return '…'
}

function resultClass(result) {
  if (result === 'APPROVED' || result === 'COMPLETED') return 'result-ok'
  if (result === 'REJECTED') return 'result-bad'
  return 'result-pending'
}

function dotClass(result) {
  if (result === 'APPROVED' || result === 'COMPLETED') return 'dot-ok'
  if (result === 'REJECTED') return 'dot-bad'
  return 'dot-pending'
}
</script>

<style scoped>
.progress-page {
  /* 与房源页一致的暖白底色；扣除原生导航栏高度 */
  min-height: calc(100vh - var(--window-top, 0px) - var(--window-bottom, 0px));
  background: #f8f4ef;
  padding: 24rpx 24rpx 48rpx;
}

/* ---------- 房源概要卡 ---------- */
.room-card {
  background: #ffffff;
  border-radius: 22rpx;
  padding: 24rpx;
  margin-bottom: 24rpx;
  box-shadow: 0 8rpx 24rpx rgba(120, 90, 60, 0.07);
}

.room-main {
  display: flex;
  align-items: flex-start;
}

.room-thumb {
  flex-shrink: 0;
  width: 140rpx;
  height: 140rpx;
  border-radius: 18rpx;
  background: #f0ece6;
}

.room-info {
  flex: 1;
  min-width: 0;
  margin-left: 22rpx;
}

.room-name {
  display: block;
  font-size: 32rpx;
  font-weight: 700;
  color: #1f2430;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.room-tags {
  display: flex;
  align-items: center;
  margin-top: 12rpx;
}

.room-head {
  display: flex;
  align-items: center;
  margin-left: 12rpx;
}

.room-code {
  display: flex;
  align-items: baseline;
  margin-top: 14rpx;
}

.code-label {
  font-size: 22rpx;
  color: #8a90a2;
  margin-right: 8rpx;
}

.code-num {
  font-size: 28rpx;
  font-weight: 700;
  color: #d9782f;
}

.room-remark {
  margin-top: 20rpx;
  padding: 16rpx 20rpx;
  background: #faf6f1;
  border-radius: 14rpx;
}

.room-remark-text {
  font-size: 24rpx;
  color: #5a6072;
  line-height: 1.6;
}

.room-meta {
  display: flex;
  align-items: center;
  margin-top: 18rpx;
  padding-top: 16rpx;
  border-top: 1rpx solid #f3ece3;
}

.room-meta-item {
  font-size: 22rpx;
  color: #9a9188;
}

.room-meta-dot {
  margin: 0 10rpx;
  color: #d6cec3;
  font-size: 22rpx;
}

/* ---------- 审批进度 ---------- */
.progress-card {
  box-shadow: 0 8rpx 24rpx rgba(120, 90, 60, 0.07);
}

.card-tip {
  font-size: 22rpx;
  color: #b6bccb;
  font-weight: 400;
}

.waiting {
  padding: 24rpx 0;
}

.waiting-text {
  font-size: 25rpx;
  color: #8a90a2;
}

.timeline-item {
  display: flex;
  align-items: stretch;
}

.timeline-rail {
  width: 44rpx;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.timeline-dot {
  width: 38rpx;
  height: 38rpx;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #ffffff;
  font-size: 22rpx;
  line-height: 1;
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

.timeline-icon {
  font-size: 20rpx;
  color: #ffffff;
  line-height: 1;
}

.timeline-line {
  flex: 1;
  width: 2rpx;
  background: #f0e8de;
  margin: 8rpx 0;
}

.timeline-body {
  flex: 1;
  min-width: 0;
  margin-left: 18rpx;
  padding-bottom: 28rpx;
}

.timeline-item:last-child .timeline-body {
  padding-bottom: 0;
}

.timeline-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.timeline-stage {
  font-size: 27rpx;
  font-weight: 600;
  color: #1f2430;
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

.result-pending {
  color: #d97706;
}

.timeline-quote {
  margin-top: 12rpx;
  padding: 14rpx 18rpx;
  background: #f6f5f3;
  border-radius: 12rpx;
}

.quote-text {
  font-size: 24rpx;
  color: #5a6072;
  line-height: 1.6;
}

.timeline-time {
  display: block;
  margin-top: 10rpx;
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
