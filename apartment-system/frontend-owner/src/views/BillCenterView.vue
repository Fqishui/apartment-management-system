<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">缴费中心</h2>
        <p class="page-desc">查看名下账单与逾期情况，在线完成模拟支付后即可获取缴费凭证。</p>
      </div>
      <el-button :icon="Refresh" :loading="loading" @click="loadAll">刷新</el-button>
    </div>

    <div class="stat-grid">
      <div class="stat-card">
        <span class="stat-label">待缴金额</span>
        <strong>{{ formatAmount(summary.pendingAmount) }}</strong>
        <span class="stat-note">共 {{ summary.pendingCount }} 笔待缴账单</span>
      </div>
      <div class="stat-card stat-danger">
        <span class="stat-label">逾期金额</span>
        <strong>{{ formatAmount(summary.overdueAmount) }}</strong>
        <span class="stat-note">共 {{ summary.overdueCount }} 笔账单已逾期</span>
      </div>
      <div class="stat-card stat-success">
        <span class="stat-label">本年已缴金额</span>
        <strong>{{ formatAmount(summary.paidAmount) }}</strong>
        <span class="stat-note">本年已缴 {{ summary.paidCount }} 笔</span>
      </div>
      <div class="stat-card stat-muted">
        <span class="stat-label">待缴笔数</span>
        <strong>{{ summary.pendingCount }}</strong>
        <span class="stat-note">其中逾期 {{ summary.overdueCount }} 笔</span>
      </div>
    </div>

    <div class="panel">
      <div class="toolbar">
        <el-select
          v-model="query.status"
          placeholder="全部状态"
          clearable
          style="width: 140px"
          @change="handleFilterChange"
        >
          <el-option label="全部状态" value="" />
          <el-option
            v-for="item in statusOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>

        <el-select
          v-model="query.feeType"
          placeholder="费用类型"
          clearable
          style="width: 140px"
          @change="handleFilterChange"
        >
          <el-option label="全部类型" value="" />
          <el-option
            v-for="item in feeTypeOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>

        <el-button :icon="Refresh" :loading="loading" @click="loadBills">刷新</el-button>
        <el-button @click="handleReset">重置</el-button>

        <span class="spacer"></span>
        <span class="muted">共 {{ total }} 条账单</span>
      </div>

      <el-table
        v-if="loading || bills.length > 0"
        v-loading="loading"
        :data="bills"
        stripe
        empty-text="暂无账单记录"
      >
        <el-table-column label="账单号" min-width="170">
          <template #default="{ row }">
            <div class="cell-main">{{ row.billNo || '-' }}</div>
          </template>
        </el-table-column>

        <el-table-column label="费用类型" width="110">
          <template #default="{ row }">{{ feeTypeLabel(row) }}</template>
        </el-table-column>

        <el-table-column label="房源" min-width="150">
          <template #default="{ row }">{{ roomLabel(row) }}</template>
        </el-table-column>

        <el-table-column label="所属期" width="100">
          <template #default="{ row }">{{ row.period || '-' }}</template>
        </el-table-column>

        <el-table-column label="应缴金额" width="120">
          <template #default="{ row }">
            <span class="amount">{{ formatAmount(row.amount) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="截止日期" width="120">
          <template #default="{ row }">{{ formatDate(row.dueDate) }}</template>
        </el-table-column>

        <el-table-column label="状态" width="150">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(billStatusMap, row.billStatus)" effect="light" size="small">
              {{ labelOf(billStatusMap, row.billStatus) }}
            </el-tag>
            <el-tag v-if="row.overdue" type="danger" effect="light" size="small" class="overdue-tag">
              已逾期
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="goDetail(row)">详情</el-button>
            <el-button
              v-if="row.billStatus === 'PENDING'"
              link
              type="warning"
              @click="openPay(row)"
            >
              立即缴费
            </el-button>
            <el-button
              v-else-if="row.billStatus === 'PAID'"
              link
              type="danger"
              @click="openRefund(row)"
            >
              申请退款
            </el-button>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-else description="暂无账单记录" :image-size="80">
        <template #default>
          <p class="muted">物业生成账单后会在此展示，可稍后刷新查看。</p>
        </template>
      </el-empty>

      <div class="pager">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @size-change="handlePageSizeChange"
          @current-change="loadBills"
        />
      </div>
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

      <div v-if="currentBill" class="summary-block">
        <div class="summary-row">
          <span>账单号</span>
          <strong>{{ currentBill.billNo || '-' }}</strong>
        </div>
        <div class="summary-row">
          <span>费用类型</span>
          <strong>{{ feeTypeLabel(currentBill) }} · {{ currentBill.period || '-' }}</strong>
        </div>
        <div class="summary-row">
          <span>房源</span>
          <strong>{{ roomLabel(currentBill) }}</strong>
        </div>
        <div class="summary-row">
          <span>截止日期</span>
          <strong>{{ formatDate(currentBill.dueDate) }}</strong>
        </div>
        <div class="summary-row summary-amount">
          <span>应缴金额</span>
          <strong>{{ formatAmount(currentBill.amount) }}</strong>
        </div>
      </div>

      <!-- 收款码支付：展示固定收款码，付款后点「我已完成支付」由系统核销 -->
      <div v-if="payChannel === 'MOCK' && currentBill" class="qr-block">
        <img class="qr-img" src="/images/pay/alipay-qr.jpg" alt="支付宝收款码" />
        <div class="qr-tip">请使用支付宝扫码支付 {{ formatAmount(currentBill.amount) }}</div>
        <div class="qr-sub">付款完成后点击下方「我已完成支付」，系统将核销本笔账单并生成凭证</div>
      </div>

      <template #footer>
        <el-button @click="payVisible = false">取消</el-button>
        <el-button type="primary" :loading="paying" @click="submitPay">
          {{ payChannel === 'MOCK' ? '我已完成支付' : '确认支付' }}
        </el-button>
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

      <div v-if="refundBill" class="summary-block">
        <div class="summary-row">
          <span>账单号</span>
          <strong>{{ refundBill.billNo || '-' }}</strong>
        </div>
        <div class="summary-row">
          <span>费用类型</span>
          <strong>{{ feeTypeLabel(refundBill) }} · {{ refundBill.period || '-' }}</strong>
        </div>
        <div class="summary-row">
          <span>房源</span>
          <strong>{{ roomLabel(refundBill) }}</strong>
        </div>
        <div class="summary-row summary-amount">
          <span>退款金额</span>
          <strong>{{ formatAmount(refundBill.amount) }}</strong>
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
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import {
  pageBills,
  billSummary,
  payBill,
  confirmPayment,
  paymentOrderStatus,
  paymentChannel,
  requestBillRefund
} from '@/api'
import {
  openAlipayCashier,
  rememberPendingOrder,
  takePendingOrder
} from '@/utils/alipay'
import { labelOf, tagTypeOf } from '@/utils/dict'
import { formatDate, formatDateTime } from '@/utils/format'

// 页面内字典：账单状态与费用类型，与后端枚举保持一致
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

const router = useRouter()

const loading = ref(false)
const bills = ref([])
const total = ref(0)
const summary = ref({
  pendingCount: 0,
  pendingAmount: 0,
  overdueCount: 0,
  overdueAmount: 0,
  paidCount: 0,
  paidAmount: 0
})

const query = reactive({
  status: '',
  feeType: '',
  pageNum: 1,
  pageSize: 10
})

const payVisible = ref(false)
const resultVisible = ref(false)
const paying = ref(false)
const currentBill = ref(null)
const paidResult = ref(null)

// 支付渠道：初始化时拉取一次，失败时按模拟支付展示文案
const payChannel = ref('MOCK')
const payDialogTitle = computed(() =>
  payChannel.value === 'ALIPAY' ? '前往支付宝支付' : '扫码支付'
)
const payAlertTitle = computed(() =>
  payChannel.value === 'ALIPAY'
    ? '将跳转支付宝收银台完成支付（沙箱环境不会产生真实扣款）'
    : '请使用支付宝扫描下方收款码完成付款'
)
const payAlertDesc = computed(() =>
  payChannel.value === 'ALIPAY'
    ? '确认后将打开支付宝收银台，请在收银台完成支付后返回本页查看结果。'
    : '扫码付款后点击「我已完成支付」，系统按模拟渠道核销（演示环境，不校验真实到账）。'
)

const refundVisible = ref(false)
const refunding = ref(false)
const refundBill = ref(null)
const refundFormRef = ref(null)
const refundForm = reactive({ reason: '' })

const refundRules = {
  reason: [
    { required: true, message: '请填写退款原因', trigger: 'blur' },
    { max: 200, message: '退款原因不能超过 200 字', trigger: 'blur' }
  ]
}

const statusOptions = Object.keys(billStatusMap).map((key) => ({
  value: key,
  label: billStatusMap[key].label
}))

const feeTypeOptions = Object.keys(feeTypeMap).map((key) => ({
  value: key,
  label: feeTypeMap[key]
}))

function feeTypeLabel(row) {
  return row?.feeTypeName || feeTypeMap[row?.feeType] || row?.feeType || '-'
}

function roomLabel(row) {
  const label = [row?.buildingName, row?.roomNumber].filter(Boolean).join(' · ')
  return label || '-'
}

function formatAmount(value) {
  const amount = Number(value)
  return Number.isFinite(amount) ? `¥${amount.toFixed(2)}` : '¥0.00'
}

async function loadBills() {
  loading.value = true
  try {
    const params = {
      pageNum: query.pageNum,
      pageSize: query.pageSize
    }
    if (query.status) params.status = query.status
    if (query.feeType) params.feeType = query.feeType

    const result = await pageBills(params)
    bills.value = Array.isArray(result?.list) ? result.list : []
    total.value = Number(result?.total || 0)
  } catch (e) {
    bills.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

async function loadSummary() {
  try {
    const result = await billSummary()
    summary.value = {
      pendingCount: Number(result?.pendingCount || 0),
      pendingAmount: result?.pendingAmount ?? 0,
      overdueCount: Number(result?.overdueCount || 0),
      overdueAmount: result?.overdueAmount ?? 0,
      paidCount: Number(result?.paidCount || 0),
      paidAmount: result?.paidAmount ?? 0
    }
  } catch (e) {
    // 请求拦截器已统一提示，概况数据保持默认值
  }
}

async function loadAll() {
  await Promise.all([loadBills(), loadSummary()])
}

function handleFilterChange() {
  query.pageNum = 1
  loadBills()
}

function handlePageSizeChange() {
  query.pageNum = 1
  loadBills()
}

function handleReset() {
  query.status = ''
  query.feeType = ''
  query.pageNum = 1
  loadAll()
}

function goDetail(row) {
  router.push(`/bills/${row.id}`)
}

function goPayments() {
  resultVisible.value = false
  router.push('/payments')
}

function openPay(row) {
  if (row.billStatus !== 'PENDING') {
    ElMessage.warning('该账单当前不可支付')
    return
  }
  currentBill.value = row
  payVisible.value = true
  resultVisible.value = false
}

async function submitPay() {
  if (!currentBill.value || paying.value) return

  const bill = currentBill.value
  if (bill.billStatus !== 'PENDING') {
    ElMessage.warning('该账单当前不可支付')
    payVisible.value = false
    await loadAll()
    return
  }

  paying.value = true
  try {
    const order = await payBill(bill.id, {
      requestKey: `pay-${bill.id}-${Date.now()}`,
      terminal: 'PC'
    })

    // 后端返回收银台表单时整页跳转支付宝，否则维持原有模拟支付流程
    if (order.payForm) {
      rememberPendingOrder(order.orderNo)
      if (!openAlipayCashier(order.payForm)) {
        ElMessage.warning('无法打开支付宝收银台，请稍后重试')
        return
      }
      payVisible.value = false
      ElMessage.info('正在跳转支付宝收银台，支付完成后会自动返回本页')
      return
    }

    const result = await confirmPayment(order.orderNo)

    paidResult.value = {
      recordNo: result?.recordNo || '-',
      billNo: bill.billNo || order?.billNo || '-',
      amount: result?.amount ?? order?.amount,
      paidAt: result?.paidAt
    }

    payVisible.value = false
    resultVisible.value = true
    ElMessage.success('缴费成功')
    await loadAll()
  } catch (e) {
    // 业务失败由请求拦截器统一提示
  } finally {
    paying.value = false
  }
}

function openRefund(row) {
  if (row.billStatus !== 'PAID') {
    ElMessage.warning('仅已缴账单可申请退款')
    return
  }
  refundBill.value = row
  refundForm.reason = ''
  refundVisible.value = true
  nextTick(() => refundFormRef.value?.clearValidate())
}

async function submitRefund() {
  if (!refundBill.value || refunding.value) return

  const valid = await refundFormRef.value.validate().catch(() => false)
  if (!valid) return

  const bill = refundBill.value
  refunding.value = true
  try {
    const result = await requestBillRefund(bill.id, {
      reason: refundForm.reason.trim(),
      requestKey: `refund-${bill.id}-${Date.now()}`
    })
    refundVisible.value = false
    ElMessage.success(`退款申请已提交，申请单号 ${result?.requestNo || '-'}`)
    await loadAll()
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

onMounted(async () => {
  loadPayChannel()
  await loadAll()
  await checkPendingOrder()
})

/** 从支付宝收银台跳回后，确认上一次支付是否已成功 */
async function checkPendingOrder() {
  const orderNo = takePendingOrder()
  if (!orderNo) {
    return
  }
  for (let i = 0; i < 3; i += 1) {
    try {
      const data = await paymentOrderStatus(orderNo)
      if (data && data.orderStatus === 'PAID') {
        ElMessage.success('支付成功，账单已更新')
        await loadAll()
        return
      }
    } catch (e) {
      // 查询失败时继续重试
    }
    await new Promise((resolve) => setTimeout(resolve, 2000))
  }
  ElMessage.info('支付结果确认中，请稍后刷新查看')
}
</script>

<style scoped>
.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 16px;
}

.stat-card {
  display: flex;
  min-height: 112px;
  flex-direction: column;
  gap: 8px;
  padding: 18px;
  border: 1px solid rgba(229, 234, 243, 0.86);
  border-radius: var(--card-radius);
  background: var(--surface-bg);
  box-shadow: 0 2px 12px rgba(20, 40, 90, 0.045);
}

.stat-label {
  color: var(--text-sub);
  font-size: 13px;
}

.stat-card strong {
  font-size: 26px;
  line-height: 1.1;
}

.stat-note {
  color: var(--text-sub);
  font-size: 12px;
}

.stat-danger strong {
  color: var(--el-color-danger);
}

.stat-success strong {
  color: var(--el-color-success);
}

.stat-muted strong {
  color: var(--text-main);
}

.amount {
  font-weight: 600;
}

.overdue-tag {
  margin-left: 6px;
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

/* 收款码支付区块 */
.qr-block {
  margin-top: 14px;
  padding: 16px;
  text-align: center;
  border: 1px dashed #e2d5c6;
  border-radius: 12px;
  background: #fdf9f4;
}

.qr-img {
  width: 188px;
  height: 188px;
  object-fit: contain;
  border-radius: 10px;
  background: #ffffff;
}

.qr-tip {
  margin-top: 10px;
  font-size: 14px;
  font-weight: 600;
  color: #8a5a2b;
}

.qr-sub {
  margin-top: 6px;
  font-size: 12px;
  color: #a2917f;
  line-height: 1.6;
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

.pager {
  overflow-x: auto;
}

@media (max-width: 1100px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 600px) {
  .stat-grid {
    gap: 10px;
  }

  .stat-card {
    padding: 14px;
  }
}
</style>
