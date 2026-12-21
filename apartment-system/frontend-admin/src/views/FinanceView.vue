<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">财务监管</h2>
        <p class="page-desc">
          管理员只读监管，不直接开单：账单由公寓运营人员生成与收款，本页仅汇总应收、实收、待缴与逾期情况并查询明细
        </p>
      </div>
      <el-button :icon="Refresh" :loading="overviewLoading" @click="loadAll">刷新</el-button>
    </div>

    <div class="stat-grid">
      <StatCard
        label="应收总额"
        :value="money(overview.totalReceivable)"
        icon="Wallet"
        hint="不含已作废账单"
      />
      <StatCard
        label="实收总额"
        :value="money(overview.totalReceived)"
        icon="Money"
        tone="green"
        hint="已缴账单金额合计"
      />
      <StatCard
        label="待缴金额"
        :value="money(overview.pendingAmount)"
        icon="AlarmClock"
        tone="orange"
        :hint="`待缴 ${overview.pendingCount || 0} 笔`"
      />
      <StatCard
        label="逾期金额"
        :value="money(overview.overdueAmount)"
        icon="Warning"
        tone="purple"
        :hint="`逾期 ${overview.overdueCount || 0} 笔`"
      />
      <StatCard
        label="本月实收"
        :value="money(overview.monthReceived)"
        icon="TrendCharts"
        hint="按缴费时间统计当月"
      />
    </div>

    <div class="panel">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="账单查询" name="bill">
          <div class="toolbar">
            <el-input
              v-model="billQuery.keyword"
              placeholder="账单号 / 业主 / 房号"
              clearable
              style="width: 220px"
              @keyup.enter="searchBill"
              @clear="searchBill"
            />
            <el-select v-model="billQuery.status" placeholder="账单状态" clearable style="width: 130px" @change="searchBill">
              <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-select v-model="billQuery.feeType" placeholder="费用类型" clearable style="width: 130px" @change="searchBill">
              <el-option v-for="item in feeTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-date-picker
              v-model="billQuery.period"
              type="month"
              placeholder="所属期"
              value-format="YYYY-MM"
              style="width: 140px"
              @change="searchBill"
            />
            <el-button type="primary" :icon="Search" @click="searchBill">查询</el-button>
            <el-button :icon="RefreshLeft" @click="resetBill">重置</el-button>
            <div class="spacer"></div>
            <span class="muted">共 {{ billTotal }} 条账单</span>
          </div>

          <el-table v-loading="billLoading" :data="bills" stripe>
            <el-table-column label="账单号" min-width="160" prop="billNo" />
            <el-table-column label="业主" width="120">
              <template #default="{ row }">{{ row.ownerName || '-' }}</template>
            </el-table-column>
            <el-table-column label="房源" min-width="150">
              <template #default="{ row }">{{ row.buildingName }} · {{ row.roomNumber }}</template>
            </el-table-column>
            <el-table-column label="类型" width="110">
              <template #default="{ row }">
                <el-tag :type="tagTypeOf(feeTypeMap, row.feeType)" effect="plain" size="small">
                  {{ row.feeTypeName || labelOf(feeTypeMap, row.feeType) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="所属期" width="110" prop="period" />
            <el-table-column label="金额" width="130" align="right">
              <template #default="{ row }">{{ money(row.amount) }}</template>
            </el-table-column>
            <el-table-column label="截止日" width="120">
              <template #default="{ row }">{{ row.dueDate || '-' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="170">
              <template #default="{ row }">
                <el-tag :type="tagTypeOf(billStatusMap, row.billStatus)" effect="light" size="small">
                  {{ labelOf(billStatusMap, row.billStatus) }}
                </el-tag>
                <el-tag v-if="row.overdue" type="danger" effect="plain" size="small" class="overdue-tag">逾期</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="来源" width="120">
              <template #default="{ row }">{{ labelOf(sourceMap, row.source) }}</template>
            </el-table-column>
            <el-table-column label="缴费时间" width="170">
              <template #default="{ row }">{{ formatTime(row.paidAt) }}</template>
            </el-table-column>
            <template #empty>
              <el-empty description="暂无账单数据" />
            </template>
          </el-table>

          <div class="pager">
            <el-pagination
              v-model:current-page="billQuery.pageNum"
              v-model:page-size="billQuery.pageSize"
              :total="billTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
              @current-change="loadBills"
              @size-change="searchBill"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="缴费流水" name="payment">
          <div class="toolbar">
            <el-input
              v-model="paymentQuery.keyword"
              placeholder="凭证号 / 账单号 / 业主 / 房号"
              clearable
              style="width: 240px"
              @keyup.enter="searchPayment"
              @clear="searchPayment"
            />
            <el-button type="primary" :icon="Search" @click="searchPayment">查询</el-button>
            <el-button :icon="RefreshLeft" @click="resetPayment">重置</el-button>
            <div class="spacer"></div>
            <span class="muted">共 {{ paymentTotal }} 条流水</span>
          </div>

          <el-table v-loading="paymentLoading" :data="payments" stripe show-summary :summary-method="paymentSummary">
            <el-table-column label="凭证号" min-width="170" prop="recordNo" />
            <el-table-column label="账单号" min-width="160" prop="billNo" />
            <el-table-column label="业主" width="120">
              <template #default="{ row }">{{ row.ownerName || '-' }}</template>
            </el-table-column>
            <el-table-column label="房源" min-width="150">
              <template #default="{ row }">{{ row.buildingName }} · {{ row.roomNumber }}</template>
            </el-table-column>
            <el-table-column label="类型" width="110">
              <template #default="{ row }">
                <el-tag :type="tagTypeOf(feeTypeMap, row.feeType)" effect="plain" size="small">
                  {{ row.feeTypeName || labelOf(feeTypeMap, row.feeType) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="金额" width="130" align="right" prop="amount">
              <template #default="{ row }">{{ money(row.amount) }}</template>
            </el-table-column>
            <el-table-column label="缴费方式" width="120">
              <template #default="{ row }">{{ labelOf(payMethodMap, row.payMethod) }}</template>
            </el-table-column>
            <el-table-column label="缴费时间" width="170">
              <template #default="{ row }">{{ formatTime(row.paidAt) }}</template>
            </el-table-column>
            <template #empty>
              <el-empty description="暂无缴费流水" />
            </template>
          </el-table>

          <div class="pager">
            <el-pagination
              v-model:current-page="paymentQuery.pageNum"
              v-model:page-size="paymentQuery.pageSize"
              :total="paymentTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
              @current-change="loadPayments"
              @size-change="searchPayment"
            />
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { Search, RefreshLeft, Refresh } from '@element-plus/icons-vue'
import StatCard from '@/components/StatCard.vue'
import { financeOverview, pageFinanceBills, pageFinancePayments } from '@/api'
import { labelOf, tagTypeOf, optionsOf } from '@/utils/dict'

// 收费模块字典：与后端枚举保持一致
const feeTypeMap = {
  RENT: { label: '房租', type: 'primary' },
  PROPERTY: { label: '物业费', type: 'success' },
  WATER: { label: '水费', type: 'warning' },
  ELECTRIC: { label: '电费', type: 'warning' },
  PARKING: { label: '停车费', type: 'info' }
}

const billStatusMap = {
  PENDING: { label: '待缴', type: 'warning' },
  PAID: { label: '已缴', type: 'success' },
  CANCELLED: { label: '已取消', type: 'info' }
}

const sourceMap = {
  AUTO: '系统生成',
  MANUAL: '手工补单'
}

const payMethodMap = {
  MOCK: '模拟支付',
  OFFLINE: '线下收款'
}

const feeTypeOptions = optionsOf(feeTypeMap)
const statusOptions = optionsOf(billStatusMap)

const activeTab = ref('bill')

const overviewLoading = ref(false)
const overview = reactive({})

const billLoading = ref(false)
const bills = ref([])
const billTotal = ref(0)
const billQuery = reactive({
  keyword: '',
  status: '',
  feeType: '',
  period: '',
  pageNum: 1,
  pageSize: 10
})

const paymentLoading = ref(false)
const payments = ref([])
const paymentTotal = ref(0)
const paymentQuery = reactive({
  keyword: '',
  pageNum: 1,
  pageSize: 10
})

const pagePaymentTotal = computed(() =>
  payments.value.reduce((sum, item) => sum + Number(item.amount || 0), 0)
)

function money(value) {
  return `¥${Number(value || 0).toFixed(2)}`
}

function formatTime(value) {
  if (!value) {
    return '-'
  }
  return String(value).replace('T', ' ').slice(0, 19)
}

function paymentSummary({ columns }) {
  return columns.map((column, index) => {
    if (index === 0) {
      return '本页合计'
    }
    if (column.property === 'amount') {
      return money(pagePaymentTotal.value)
    }
    return ''
  })
}

async function loadOverview() {
  overviewLoading.value = true
  try {
    const data = await financeOverview()
    Object.assign(overview, data || {})
  } catch (e) {
    // 请求层已统一提示
  } finally {
    overviewLoading.value = false
  }
}

async function loadBills() {
  billLoading.value = true
  try {
    const data = await pageFinanceBills({ ...billQuery })
    bills.value = data.list || []
    billTotal.value = data.total || 0
  } catch (e) {
    // 请求层已统一提示
  } finally {
    billLoading.value = false
  }
}

function searchBill() {
  billQuery.pageNum = 1
  loadBills()
}

function resetBill() {
  billQuery.keyword = ''
  billQuery.status = ''
  billQuery.feeType = ''
  billQuery.period = ''
  searchBill()
}

async function loadPayments() {
  paymentLoading.value = true
  try {
    const data = await pageFinancePayments({ ...paymentQuery })
    payments.value = data.list || []
    paymentTotal.value = data.total || 0
  } catch (e) {
    // 请求层已统一提示
  } finally {
    paymentLoading.value = false
  }
}

function searchPayment() {
  paymentQuery.pageNum = 1
  loadPayments()
}

function resetPayment() {
  paymentQuery.keyword = ''
  searchPayment()
}

function loadAll() {
  loadOverview()
  loadBills()
  loadPayments()
}

onMounted(loadAll)
</script>

<style scoped>
.stat-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 16px;
  margin-bottom: 16px;
}

.overdue-tag {
  margin-left: 6px;
}

@media (max-width: 1400px) {
  .stat-grid {
    grid-template-columns: repeat(3, 1fr);
  }
}

@media (max-width: 900px) {
  .stat-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
