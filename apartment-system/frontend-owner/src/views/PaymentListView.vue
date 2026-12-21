<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">缴费记录</h2>
        <p class="page-desc">查看历史缴费流水，打开凭证后可直接打印用于留存。</p>
      </div>
      <el-button :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
    </div>

    <div class="panel">
      <div class="toolbar">
        <span class="muted">共 {{ total }} 条缴费记录</span>
        <span class="spacer"></span>
        <span class="muted">模拟支付与线下收款均记录在此</span>
      </div>

      <el-table
        v-if="loading || records.length > 0"
        v-loading="loading"
        :data="records"
        stripe
        empty-text="暂无缴费记录"
      >
        <el-table-column label="凭证号" min-width="170">
          <template #default="{ row }">
            <div class="cell-main">{{ row.recordNo || '-' }}</div>
          </template>
        </el-table-column>

        <el-table-column label="账单号" min-width="160">
          <template #default="{ row }">{{ row.billNo || '-' }}</template>
        </el-table-column>

        <el-table-column label="费用类型" width="110">
          <template #default="{ row }">{{ feeTypeLabel(row) }}</template>
        </el-table-column>

        <el-table-column label="所属期" width="100">
          <template #default="{ row }">{{ row.period || '-' }}</template>
        </el-table-column>

        <el-table-column label="缴费金额" width="120">
          <template #default="{ row }">
            <span class="amount">{{ formatAmount(row.amount) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="缴费方式" width="120">
          <template #default="{ row }">
            <el-tag :type="row.payMethod === 'OFFLINE' ? 'info' : 'success'" effect="light" size="small">
              {{ payMethodLabel(row.payMethod) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="缴费时间" width="170">
          <template #default="{ row }">{{ formatDateTime(row.paidAt) }}</template>
        </el-table-column>

        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openReceipt(row)">查看凭证</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-else description="暂无缴费记录" :image-size="80">
        <template #default>
          <p class="muted">完成账单缴费后，缴费流水会在此展示。</p>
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
          @current-change="load"
        />
      </div>
    </div>

    <el-dialog v-model="receiptVisible" title="缴费凭证" width="520px">
      <div v-loading="receiptLoading" class="receipt-wrap">
        <div v-if="receipt" class="receipt-print">
          <h3 class="receipt-title">缴费凭证</h3>
          <p class="receipt-sub">住宅公寓服务 · 业主服务平台</p>

          <div class="receipt-row">
            <span>业主</span>
            <strong>{{ receipt.ownerName || '-' }}</strong>
          </div>
          <div class="receipt-row">
            <span>房源</span>
            <strong>{{ roomLabel(receipt) }}</strong>
          </div>
          <div class="receipt-row">
            <span>账单号</span>
            <strong>{{ receipt.billNo || '-' }}</strong>
          </div>
          <div class="receipt-row">
            <span>费用类型</span>
            <strong>{{ feeTypeLabel(receipt) }} · {{ receipt.period || '-' }}</strong>
          </div>
          <div class="receipt-row">
            <span>缴费方式</span>
            <strong>{{ payMethodLabel(receipt.payMethod) }}</strong>
          </div>
          <div class="receipt-row">
            <span>缴费时间</span>
            <strong>{{ formatDateTime(receipt.paidAt) }}</strong>
          </div>

          <div class="receipt-amount">
            <span>实缴金额</span>
            <strong>{{ formatAmount(receipt.amount) }}</strong>
          </div>

          <div class="receipt-footer">
            <span>凭证号：{{ receipt.recordNo || '-' }}</span>
            <span>（模拟凭证，仅供演示使用）</span>
          </div>
        </div>

        <el-empty
          v-else-if="!receiptLoading"
          description="凭证加载失败，请关闭后重试"
          :image-size="70"
        />
      </div>

      <template #footer>
        <el-button @click="receiptVisible = false">关闭</el-button>
        <el-button type="primary" :icon="Printer" :disabled="!receipt" @click="handlePrint">
          打印
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh, Printer } from '@element-plus/icons-vue'
import { pagePayments, paymentReceipt } from '@/api'
import { formatDateTime } from '@/utils/format'

// 页面内字典：费用类型与缴费方式
const feeTypeMap = {
  RENT: '房租',
  PROPERTY: '物业费',
  WATER: '水费',
  ELECTRIC: '电费',
  PARKING: '停车费'
}

const payMethodMap = {
  MOCK: '模拟支付',
  OFFLINE: '线下'
}

const loading = ref(false)
const records = ref([])
const total = ref(0)

const receiptVisible = ref(false)
const receiptLoading = ref(false)
const receipt = ref(null)

const query = reactive({
  pageNum: 1,
  pageSize: 10
})

function feeTypeLabel(row) {
  return row?.feeTypeName || feeTypeMap[row?.feeType] || row?.feeType || '-'
}

function payMethodLabel(value) {
  return payMethodMap[value] || value || '-'
}

function roomLabel(row) {
  const label = [row?.buildingName, row?.roomNumber].filter(Boolean).join(' · ')
  return label || '-'
}

function formatAmount(value) {
  const amount = Number(value)
  return Number.isFinite(amount) ? `¥${amount.toFixed(2)}` : '¥0.00'
}

async function load() {
  loading.value = true
  try {
    const result = await pagePayments({
      pageNum: query.pageNum,
      pageSize: query.pageSize
    })
    records.value = Array.isArray(result?.list) ? result.list : []
    total.value = Number(result?.total || 0)
  } catch (e) {
    records.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function handlePageSizeChange() {
  query.pageNum = 1
  load()
}

async function openReceipt(row) {
  receipt.value = null
  receiptVisible.value = true
  receiptLoading.value = true

  try {
    const result = await paymentReceipt(row.recordNo)
    receipt.value = result && typeof result === 'object' ? result : null
  } catch (e) {
    receipt.value = null
  } finally {
    receiptLoading.value = false
  }
}

function handlePrint() {
  if (!receipt.value) {
    ElMessage.warning('凭证尚未加载完成')
    return
  }
  window.print()
}

onMounted(load)
</script>

<style scoped>
.amount {
  font-weight: 600;
}

.receipt-wrap {
  min-height: 220px;
}

.receipt-print {
  padding: 22px 24px;
  border: 1px solid #e6ecf7;
  border-radius: 10px;
  background: #fff;
}

.receipt-title {
  margin: 0;
  font-size: 20px;
  font-weight: 700;
  text-align: center;
  letter-spacing: 2px;
}

.receipt-sub {
  margin: 6px 0 18px;
  color: var(--text-sub);
  font-size: 12px;
  text-align: center;
  letter-spacing: 1px;
}

.receipt-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 9px 0;
  border-bottom: 1px dashed #eef1f6;
  font-size: 13px;
}

.receipt-row span {
  color: var(--text-sub);
}

.receipt-row strong {
  color: var(--text-main);
  font-weight: 600;
  text-align: right;
  overflow-wrap: anywhere;
}

.receipt-amount {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 16px;
  margin-top: 14px;
  padding: 12px 14px;
  border-radius: 8px;
  background: #f7f9fd;
  font-size: 13px;
}

.receipt-amount span {
  color: var(--text-sub);
}

.receipt-amount strong {
  color: var(--brand-deep);
  font-size: 22px;
}

.receipt-footer {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 16px;
  color: var(--text-sub);
  font-size: 12px;
}

@media print {
  :global(body > *) {
    visibility: hidden;
  }

  .receipt-print,
  .receipt-print * {
    visibility: visible;
  }

  .receipt-print {
    position: fixed;
    top: 0;
    left: 0;
    width: 100%;
    padding: 0;
    border: 0;
    border-radius: 0;
  }
}
</style>
