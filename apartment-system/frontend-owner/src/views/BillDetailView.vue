<template>
  <div class="page">
    <div class="page-head">
      <div>
        <el-button link :icon="ArrowLeft" class="back-btn" @click="goBack">返回缴费中心</el-button>
        <h2 class="page-title">账单详情</h2>
        <p class="page-desc">查看账单金额、截止日期与缴费状态，待缴账单可直接完成模拟支付。</p>
      </div>
      <div class="head-actions">
        <el-button
          v-if="bill && bill.billStatus === 'PENDING'"
          type="primary"
          :icon="Wallet"
          @click="openPay"
        >
          立即缴费
        </el-button>
        <el-button
          v-else-if="bill && bill.billStatus === 'PAID'"
          type="warning"
          :icon="RefreshLeft"
          @click="openRefund"
        >
          申请退款
        </el-button>
      </div>
    </div>

    <div v-loading="loading" class="panel">
      <template v-if="bill">
        <div class="detail-head">
          <div>
            <h3 class="detail-title">{{ bill.billNo || '账单' }}</h3>
            <p class="muted">所属期 {{ bill.period || '-' }} · 来源 {{ sourceLabel(bill.source) }}</p>
          </div>
          <div class="status-line">
            <el-tag :type="tagTypeOf(billStatusMap, bill.billStatus)" effect="light">
              {{ labelOf(billStatusMap, bill.billStatus) }}
            </el-tag>
            <el-tag v-if="bill.overdue" type="danger" effect="light">已逾期</el-tag>
          </div>
        </div>

        <div class="amount-block">
          <span class="amount-label">应缴金额</span>
          <strong class="amount-value">{{ formatAmount(bill.amount) }}</strong>
          <span class="muted">截止日期 {{ formatDate(bill.dueDate) }}</span>
        </div>

        <div class="info-grid">
          <div class="info-item">
            <span class="info-label">账单号</span>
            <span class="info-value">{{ bill.billNo || '-' }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">费用类型</span>
            <span class="info-value">{{ feeTypeLabel(bill) }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">房源</span>
            <span class="info-value">{{ roomLabel(bill) }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">所属期</span>
            <span class="info-value">{{ bill.period || '-' }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">截止日期</span>
            <span class="info-value">{{ formatDate(bill.dueDate) }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">来源</span>
            <span class="info-value">{{ sourceLabel(bill.source) }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">缴费时间</span>
            <span class="info-value">{{ formatDateTime(bill.paidAt) }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">账单状态</span>
            <span class="info-value">{{ labelOf(billStatusMap, bill.billStatus) }}</span>
          </div>
          <div class="info-item info-item-full">
            <span class="info-label">备注</span>
            <span class="info-value">{{ bill.remark || '-' }}</span>
          </div>
        </div>

        <div v-if="bill.billStatus === 'PAID'" class="state-strip state-paid">
          <el-icon><CircleCheckFilled /></el-icon>
          <div>
            <strong>已缴清</strong>
            <p>缴费时间：{{ formatDateTime(bill.paidAt) }}</p>
          </div>
        </div>

        <div v-else-if="bill.billStatus === 'REFUNDING'" class="state-strip state-refunding">
          <el-icon><Clock /></el-icon>
          <div>
            <strong>退款审核中</strong>
            <p>
              退款申请已提交，等待物业服务人员审核。申请时间：{{ formatDateTime(refundInfo.appliedAt) }}
            </p>
          </div>
        </div>

        <div v-else-if="bill.billStatus === 'REFUNDED'" class="state-strip state-refunded">
          <el-icon><CircleCheckFilled /></el-icon>
          <div>
            <strong>已退款</strong>
            <p>
              退款时间：{{ formatDateTime(refundInfo.refundedAt) }} · 退款凭证号：{{ refundInfo.refundNo }}
            </p>
          </div>
        </div>

        <div v-else-if="bill.billStatus === 'CANCELLED'" class="state-strip state-cancelled">
          <el-icon><CircleCloseFilled /></el-icon>
          <div>
            <strong>账单已取消</strong>
            <p>该账单已作废，无需缴费。如有疑问请联系物业服务中心。</p>
          </div>
        </div>

        <div v-else class="state-strip state-pending">
          <el-icon><WarningFilled /></el-icon>
          <div>
            <strong>待缴{{ bill.overdue ? '（已逾期）' : '' }}</strong>
            <p>请在截止日期前完成缴费，点击右上角「立即缴费」可发起模拟支付。</p>
          </div>
        </div>
      </template>

      <el-empty
        v-else-if="!loading"
        description="账单不存在或已被删除"
        :image-size="80"
      >
        <el-button @click="goBack">返回缴费中心</el-button>
      </el-empty>
    </div>

    <el-dialog v-model="payVisible" :title="payDialogTitle" width="480px">
      <el-alert
        type="warning"
        :closable="false"
        show-icon
        :title="payAlertTitle"
        :description="payAlertDesc"
        class="pay-alert"
      />

      <div v-if="bill" class="summary-block">
        <div class="summary-row">
          <span>账单号</span>
          <strong>{{ bill.billNo || '-' }}</strong>
        </div>
        <div class="summary-row">
          <span>费用类型</span>
          <strong>{{ feeTypeLabel(bill) }} · {{ bill.period || '-' }}</strong>
        </div>
        <div class="summary-row">
          <span>房源</span>
          <strong>{{ roomLabel(bill) }}</strong>
        </div>
        <div class="summary-row">
          <span>截止日期</span>
          <strong>{{ formatDate(bill.dueDate) }}</strong>
        </div>
        <div class="summary-row summary-amount">
          <span>应缴金额</span>
          <strong>{{ formatAmount(bill.amount) }}</strong>
        </div>
      </div>

      <template #footer>
        <el-button @click="payVisible = false">取消</el-button>
        <el-button type="primary" :loading="paying" @click="submitPay">确认支付</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="refundVisible" title="申请退款" width="480px">
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="提交后需物业服务人员审核"
        description="审核通过后款项原路退回，可在缴费记录的「退款记录」中查看进度。"
        class="pay-alert"
      />

      <div v-if="bill" class="summary-block">
        <div class="summary-row">
          <span>账单号</span>
          <strong>{{ bill.billNo || '-' }}</strong>
        </div>
        <div class="summary-row">
          <span>费用类型</span>
          <strong>{{ feeTypeLabel(bill) }} · {{ bill.period || '-' }}</strong>
        </div>
        <div class="summary-row summary-amount">
          <span>退款金额</span>
          <strong>{{ formatAmount(bill.amount) }}</strong>
        </div>
      </div>

      <el-form
        ref="refundFormRef"
        :model="refundForm"
        :rules="refundRules"
        label-width="84px"
        class="refund-form"
      >
        <el-form-item label="退款原因" prop="reason">
          <el-input
            v-model="refundForm.reason"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            placeholder="请说明退款原因，如 重复缴费、金额有误等"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="refundVisible = false">取消</el-button>
        <el-button type="primary" :loading="refunding" @click="submitRefund">提交申请</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="resultVisible" title="缴费成功" width="460px">
      <div class="result-block">
        <el-icon class="result-icon"><CircleCheckFilled /></el-icon>
        <div>
          <div class="result-title">本次缴费已完成</div>
          <p class="muted">缴费凭证已生成，可在缴费记录中查看并打印。</p>
        </div>
      </div>

      <div v-if="paidResult" class="summary-block">
        <div class="summary-row">
          <span>凭证号</span>
          <strong>{{ paidResult.recordNo || '-' }}</strong>
        </div>
        <div class="summary-row">
          <span>账单号</span>
          <strong>{{ paidResult.billNo || '-' }}</strong>
        </div>
        <div class="summary-row">
          <span>缴费金额</span>
          <strong>{{ formatAmount(paidResult.amount) }}</strong>
        </div>
        <div class="summary-row">
          <span>缴费时间</span>
          <strong>{{ formatDateTime(paidResult.paidAt) }}</strong>
        </div>
      </div>

      <template #footer>
        <el-button @click="resultVisible = false">关闭</el-button>
        <el-button type="primary" @click="goPayments">查看缴费记录</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, RefreshLeft, Wallet } from '@element-plus/icons-vue'
import {
  billDetail,
  payBill,
  confirmPayment,
  paymentOrderStatus,
  paymentChannel,
  pageRefunds,
  requestBillRefund
} from '@/api'
import { openAlipayCashier, pollOrderPaid } from '@/utils/alipay'
import { labelOf, tagTypeOf } from '@/utils/dict'
import { formatDate, formatDateTime } from '@/utils/format'

// 页面内字典：账单状态、费用类型与账单来源
const billStatusMap = {
  PENDING: { label: '待缴', type: 'warning' },
  PAID: { label: '已缴', type: 'success' },
  CANCELLED: { label: '已取消', type: 'info' },
  REFUNDING: { label: '退款审核中', type: 'warning' },
  REFUNDED: { label: '已退款', type: 'info' }
}

const feeTypeMap = {
  RENT: '房租',
  PROPERTY: '物业费',
  DEPOSIT: '押金',
  WATER: '水费',
  ELECTRIC: '电费',
  PARKING: '停车费'
}

const sourceMap = {
  AUTO: '系统生成',
  MANUAL: '手工创建'
}

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const bill = ref(null)
const payVisible = ref(false)
const paying = ref(false)
const resultVisible = ref(false)
const paidResult = ref(null)

// 支付渠道：初始化时拉取一次，失败时按模拟支付展示文案
const payChannel = ref('MOCK')
const payDialogTitle = computed(() =>
  payChannel.value === 'ALIPAY' ? '前往支付宝支付' : '确认缴费'
)
const payAlertTitle = computed(() =>
  payChannel.value === 'ALIPAY'
    ? '将跳转支付宝收银台完成支付（沙箱环境不会产生真实扣款）'
    : '模拟支付，不会发起真实扣款'
)
const payAlertDesc = computed(() =>
  payChannel.value === 'ALIPAY'
    ? '确认后将打开支付宝收银台，请在收银台完成支付后返回本页查看结果。'
    : '本次为演示环境的模拟支付，确认后仅更新账单状态并生成缴费凭证。'
)

const refundVisible = ref(false)
const refunding = ref(false)
const refundRecord = ref(null)
const refundFormRef = ref(null)
const refundForm = reactive({ reason: '' })

const refundRules = {
  reason: [
    { required: true, message: '请填写退款原因', trigger: 'blur' },
    { max: 200, message: '退款原因不能超过 200 字', trigger: 'blur' }
  ]
}

// 退款时间与凭证号来自退款记录，取不到时统一展示占位符
const refundInfo = computed(() => ({
  appliedAt: refundRecord.value?.appliedAt || '',
  refundedAt: refundRecord.value?.refundedAt || '',
  refundNo: refundRecord.value?.refundNo || '-'
}))

function feeTypeLabel(row) {
  return row?.feeTypeName || feeTypeMap[row?.feeType] || row?.feeType || '-'
}

function roomLabel(row) {
  const label = [row?.buildingName, row?.roomNumber].filter(Boolean).join(' · ')
  return label || '-'
}

function sourceLabel(value) {
  return sourceMap[value] || value || '-'
}

function formatAmount(value) {
  const amount = Number(value)
  return Number.isFinite(amount) ? `¥${amount.toFixed(2)}` : '¥0.00'
}

async function loadBill() {
  loading.value = true
  try {
    const result = await billDetail(route.params.id)
    bill.value = result && typeof result === 'object' ? result : null
  } catch (e) {
    bill.value = null
  } finally {
    loading.value = false
  }
  if (bill.value && (bill.value.billStatus === 'REFUNDING' || bill.value.billStatus === 'REFUNDED')) {
    await loadRefundRecord()
  }
}

async function loadRefundRecord() {
  refundRecord.value = null
  try {
    const data = await pageRefunds({ pageNum: 1, pageSize: 100 })
    const list = Array.isArray(data?.list) ? data.list : []
    const billNo = bill.value?.billNo
    refundRecord.value = list.find((item) => item.billNo && item.billNo === billNo) || null
  } catch (e) {
    // 退款记录查询失败不影响账单详情展示
  }
}

function goBack() {
  router.push('/bills')
}

function goPayments() {
  resultVisible.value = false
  router.push('/payments')
}

function openPay() {
  if (!bill.value || bill.value.billStatus !== 'PENDING') {
    ElMessage.warning('该账单当前不可支付')
    return
  }
  payVisible.value = true
}

async function submitPay() {
  if (!bill.value || paying.value) return

  if (bill.value.billStatus !== 'PENDING') {
    ElMessage.warning('该账单当前不可支付')
    payVisible.value = false
    await loadBill()
    return
  }

  const current = bill.value
  paying.value = true
  try {
    const order = await payBill(current.id, {
      requestKey: `pay-${current.id}-${Date.now()}`,
      terminal: 'PC'
    })

    // 后端返回收银台表单时走支付宝跳转，否则维持原有模拟支付流程
    if (order.payForm) {
      if (!openAlipayCashier(order.payForm)) {
        ElMessage.warning('浏览器拦截了新窗口，请允许弹出窗口后重试')
        return
      }
      payVisible.value = false
      ElMessage.info('已打开支付宝收银台，支付完成后本页会自动刷新')
      pollOrderPaid(order.orderNo, paymentOrderStatus).then(async (paid) => {
        if (paid) {
          ElMessage.success('支付成功')
          await loadBill()
        } else {
          ElMessage.warning('支付结果确认中，请稍后刷新页面查看')
        }
      })
      return
    }

    const result = await confirmPayment(order.orderNo)

    paidResult.value = {
      recordNo: result?.recordNo || '-',
      billNo: current.billNo || order?.billNo || '-',
      amount: result?.amount ?? order?.amount,
      paidAt: result?.paidAt
    }

    payVisible.value = false
    resultVisible.value = true
    ElMessage.success('缴费成功')
    await loadBill()
  } catch (e) {
    // 业务失败由请求拦截器统一提示
  } finally {
    paying.value = false
  }
}

function openRefund() {
  if (!bill.value || bill.value.billStatus !== 'PAID') {
    ElMessage.warning('仅已缴账单可申请退款')
    return
  }
  refundForm.reason = ''
  refundVisible.value = true
  nextTick(() => refundFormRef.value?.clearValidate())
}

async function submitRefund() {
  if (!bill.value || refunding.value) return

  const valid = await refundFormRef.value.validate().catch(() => false)
  if (!valid) return

  const current = bill.value
  refunding.value = true
  try {
    const result = await requestBillRefund(current.id, {
      reason: refundForm.reason.trim(),
      requestKey: `refund-${current.id}-${Date.now()}`
    })
    refundVisible.value = false
    ElMessage.success(`退款申请已提交，申请单号 ${result?.requestNo || '-'}`)
    await loadBill()
  } catch (e) {
    // 业务失败由请求拦截器统一提示
  } finally {
    refunding.value = false
  }
}

async function loadPayChannel() {
  try {
    const result = await paymentChannel()
    payChannel.value = result?.channel === 'ALIPAY' ? 'ALIPAY' : 'MOCK'
  } catch (e) {
    payChannel.value = 'MOCK'
  }
}

onMounted(() => {
  loadPayChannel()
  loadBill()
})
</script>

<style scoped>
.back-btn {
  margin-bottom: 8px;
  padding-left: 0;
}

.detail-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding-bottom: 16px;
  border-bottom: 1px solid #f0f2f6;
}

.detail-title {
  margin: 0 0 6px;
  font-size: 18px;
  font-weight: 650;
}

.detail-head .muted {
  margin: 0;
}

.status-line {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.amount-block {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 12px;
  margin: 18px 0;
  padding: 16px 18px;
  border-radius: 10px;
  background: #f7f9fd;
}

.amount-label {
  color: var(--text-sub);
  font-size: 13px;
}

.amount-value {
  color: var(--brand-deep);
  font-size: 28px;
  line-height: 1.1;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px 24px;
}

.info-item {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 10px 0;
  border-bottom: 1px dashed #eef1f6;
}

.info-item-full {
  grid-column: 1 / -1;
}

.info-label {
  flex: 0 0 84px;
  color: var(--text-sub);
  font-size: 13px;
}

.info-value {
  min-width: 0;
  color: var(--text-main);
  font-size: 13px;
  font-weight: 550;
  text-align: right;
  overflow-wrap: anywhere;
}

.state-strip {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin-top: 20px;
  padding: 14px 16px;
  border-radius: 10px;
  font-size: 13px;
}

.state-strip .el-icon {
  flex: 0 0 auto;
  margin-top: 2px;
  font-size: 18px;
}

.state-strip strong {
  font-size: 14px;
}

.state-strip p {
  margin: 4px 0 0;
  color: var(--text-sub);
  line-height: 1.7;
}

.state-paid {
  background: var(--el-color-success-light-9);
  color: var(--el-color-success);
}

.state-cancelled {
  background: var(--el-fill-color-light);
  color: var(--text-sub);
}

.state-pending {
  background: var(--el-color-warning-light-9);
  color: var(--el-color-warning);
}

.state-refunding {
  background: var(--el-color-warning-light-9);
  color: var(--el-color-warning);
}

.state-refunded {
  background: var(--el-color-info-light-9);
  color: var(--text-sub);
}

.pay-alert {
  margin-bottom: 16px;
}

.refund-form {
  margin-top: 16px;
}

.summary-block {
  padding: 14px 16px;
  border: 1px solid #e6ecf7;
  border-radius: 10px;
  background: #f7f9fd;
}

.summary-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 7px 0;
  color: var(--text-sub);
  font-size: 13px;
}

.summary-row strong {
  color: var(--text-main);
  font-weight: 600;
}

.summary-amount {
  margin-top: 4px;
  padding-top: 12px;
  border-top: 1px dashed #dfe6f2;
}

.summary-amount strong {
  color: var(--el-color-danger);
  font-size: 20px;
}

.result-block {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 16px;
}

.result-icon {
  color: var(--el-color-success);
  font-size: 34px;
}

.result-title {
  margin-bottom: 4px;
  font-size: 16px;
  font-weight: 600;
}

.result-block p {
  margin: 0;
}

@media (max-width: 760px) {
  .detail-head {
    flex-direction: column;
  }

  .info-grid {
    grid-template-columns: 1fr;
  }

  .info-item-full {
    grid-column: auto;
  }

  .info-value {
    text-align: left;
  }
}
</style>
