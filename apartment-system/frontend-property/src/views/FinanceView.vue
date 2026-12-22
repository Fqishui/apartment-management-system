<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">收费业务</h2>
        <p class="page-desc">维护收费标准、按所属期批量开单，登记线下收款、查阅缴费流水，并审核业主提交的退费申请</p>
      </div>
    </div>

    <div class="panel">
      <el-tabs v-model="activeTab">
        <!-- 收费标准 -->
        <el-tab-pane label="收费标准" name="rule">
          <div class="toolbar">
            <span class="muted">共 {{ rules.length }} 条标准</span>
            <div class="spacer"></div>
            <el-button type="primary" :icon="Plus" @click="openRule()">新增标准</el-button>
          </div>

          <el-table v-loading="ruleLoading" :data="rules" stripe>
            <el-table-column label="类型" width="110">
              <template #default="{ row }">{{ row.feeTypeName || labelOf(feeTypeMap, row.feeType) }}</template>
            </el-table-column>
            <el-table-column label="名称" prop="name" min-width="160" />
            <el-table-column label="适用范围" min-width="200">
              <template #default="{ row }">
                <el-tag :type="tagTypeOf(scopeTypeMap, row.scopeType)" effect="plain" size="small">
                  {{ labelOf(scopeTypeMap, row.scopeType) }}
                </el-tag>
                <span class="scope-text">{{ scopeText(row) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="单价" width="130">
              <template #default="{ row }">
                {{ money(row.unitPrice) }}
                <span v-if="row.calcMode === 'BY_AREA'" class="muted"> /㎡</span>
              </template>
            </el-table-column>
            <el-table-column label="计费方式" width="110">
              <template #default="{ row }">{{ labelOf(calcModeMap, row.calcMode || 'FIXED') }}</template>
            </el-table-column>
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <el-switch
                  :model-value="row.enabled === true"
                  :loading="ruleToggling === row.id"
                  @change="(val) => toggleRule(row, val)"
                />
              </template>
            </el-table-column>
            <el-table-column label="备注" min-width="180">
              <template #default="{ row }">{{ row.remark || '-' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openRule(row)">编辑</el-button>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="还没有收费标准" />
            </template>
          </el-table>
        </el-tab-pane>

        <!-- 账单管理 -->
        <el-tab-pane label="账单管理" name="bill">
          <div class="toolbar">
            <el-input
              v-model="billQuery.keyword"
              placeholder="账单号 / 业主 / 房源"
              clearable
              style="width: 200px"
              @keyup.enter="searchBill"
              @clear="searchBill"
            />
            <el-select v-model="billQuery.status" placeholder="账单状态" clearable style="width: 130px" @change="searchBill">
              <el-option v-for="item in billStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-select v-model="billQuery.feeType" placeholder="费用类型" clearable style="width: 130px" @change="searchBill">
              <el-option v-for="item in feeTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-date-picker
              v-model="billQuery.period"
              type="month"
              value-format="YYYY-MM"
              placeholder="费用所属期"
              clearable
              style="width: 150px"
              @change="searchBill"
            />
            <el-button type="primary" :icon="Search" @click="searchBill">查询</el-button>
            <el-button :icon="RefreshLeft" @click="resetBill">重置</el-button>
            <div class="spacer"></div>
            <el-button :icon="DocumentAdd" @click="openGenerate">生成本月账单</el-button>
            <el-button type="primary" :icon="Plus" @click="openManual">手工补单</el-button>
          </div>

          <el-table v-loading="billLoading" :data="bills" stripe>
            <el-table-column label="账单号" prop="billNo" width="170" />
            <el-table-column label="业主" min-width="130">
              <template #default="{ row }">
                <div class="cell-main">{{ row.ownerName || '-' }}</div>
                <div class="cell-sub">业主ID {{ row.ownerId }}</div>
              </template>
            </el-table-column>
            <el-table-column label="房源" min-width="150">
              <template #default="{ row }">{{ row.buildingName || '-' }} · {{ row.roomNumber || '-' }}</template>
            </el-table-column>
            <el-table-column label="类型" width="100">
              <template #default="{ row }">{{ row.feeTypeName || labelOf(feeTypeMap, row.feeType) }}</template>
            </el-table-column>
            <el-table-column label="所属期" prop="period" width="100" />
            <el-table-column label="金额" width="120">
              <template #default="{ row }">{{ money(row.amount) }}</template>
            </el-table-column>
            <el-table-column label="截止日期" prop="dueDate" width="115" />
            <el-table-column label="状态" width="150">
              <template #default="{ row }">
                <el-tag :type="tagTypeOf(billStatusMap, row.billStatus)" effect="light" size="small">
                  {{ labelOf(billStatusMap, row.billStatus) }}
                </el-tag>
                <el-tag v-if="row.overdue" type="danger" effect="light" size="small" class="overdue-tag">已逾期</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="来源" width="110">
              <template #default="{ row }">{{ labelOf(sourceMap, row.source) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="170" fixed="right">
              <template #default="{ row }">
                <template v-if="row.billStatus === 'PENDING'">
                  <el-button link type="primary" @click="payOffline(row)">线下收款</el-button>
                  <el-button link type="danger" @click="cancel(row)">作废</el-button>
                </template>
                <span v-else class="muted">-</span>
              </template>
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

        <!-- 缴费流水 -->
        <el-tab-pane label="缴费流水" name="payment">
          <div class="toolbar">
            <el-input
              v-model="paymentQuery.keyword"
              placeholder="凭证号 / 账单号"
              clearable
              style="width: 200px"
              @keyup.enter="searchPayment"
              @clear="searchPayment"
            />
            <el-button type="primary" :icon="Search" @click="searchPayment">查询</el-button>
            <el-button :icon="RefreshLeft" @click="resetPayment">重置</el-button>
            <div class="spacer"></div>
            <div class="sum">
              <span class="muted">本页合计</span>
              <span class="sum-value">{{ money(pageAmount) }}</span>
              <span class="muted">共 {{ payments.length }} 笔</span>
            </div>
          </div>

          <el-table v-loading="paymentLoading" :data="payments" stripe>
            <el-table-column label="凭证号" prop="recordNo" width="180" />
            <el-table-column label="账单号" prop="billNo" width="180" />
            <el-table-column label="业主" min-width="120">
              <template #default="{ row }">{{ row.ownerName || '-' }}</template>
            </el-table-column>
            <el-table-column label="房源" min-width="150">
              <template #default="{ row }">{{ row.buildingName || '-' }} · {{ row.roomNumber || '-' }}</template>
            </el-table-column>
            <el-table-column label="类型" width="100">
              <template #default="{ row }">{{ row.feeTypeName || labelOf(feeTypeMap, row.feeType) }}</template>
            </el-table-column>
            <el-table-column label="金额" width="120">
              <template #default="{ row }">{{ money(row.amount) }}</template>
            </el-table-column>
            <el-table-column label="缴费方式" width="120">
              <template #default="{ row }">
                <el-tag :type="tagTypeOf(payMethodMap, row.payMethod)" effect="light" size="small">
                  {{ labelOf(payMethodMap, row.payMethod) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="缴费时间" min-width="170">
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

        <!-- 退费管理 -->
        <el-tab-pane label="退费管理" name="refund">
          <div class="toolbar">
            <el-input
              v-model="refundQuery.keyword"
              placeholder="申请单号 / 账单号 / 业主 / 房号"
              clearable
              style="width: 240px"
              @keyup.enter="searchRefund"
              @clear="searchRefund"
            />
            <el-select v-model="refundQuery.status" placeholder="退款状态" clearable style="width: 130px" @change="searchRefund">
              <el-option v-for="item in refundStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-button type="primary" :icon="Search" @click="searchRefund">查询</el-button>
            <el-button :icon="RefreshLeft" @click="resetRefund">重置</el-button>
            <div class="spacer"></div>
            <span class="muted">共 {{ refundTotal }} 条退费申请</span>
          </div>

          <el-table v-loading="refundLoading" :data="refunds" stripe>
            <el-table-column label="申请单号" prop="requestNo" width="180" />
            <el-table-column label="业主" min-width="120">
              <template #default="{ row }">{{ row.ownerName || '-' }}</template>
            </el-table-column>
            <el-table-column label="房源" min-width="150">
              <template #default="{ row }">{{ row.buildingName || '-' }} · {{ row.roomNumber || '-' }}</template>
            </el-table-column>
            <el-table-column label="类型" width="100">
              <template #default="{ row }">{{ row.feeTypeName || labelOf(feeTypeMap, row.feeType) }}</template>
            </el-table-column>
            <el-table-column label="所属期" prop="period" width="100" />
            <el-table-column label="金额" width="120">
              <template #default="{ row }">{{ money(row.amount) }}</template>
            </el-table-column>
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag :type="tagTypeOf(refundStatusMap, row.requestStatus)" effect="light" size="small">
                  {{ labelOf(refundStatusMap, row.requestStatus) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="申请时间" min-width="170">
              <template #default="{ row }">{{ formatTime(row.appliedAt) }}</template>
            </el-table-column>
            <el-table-column label="审批意见" min-width="180">
              <template #default="{ row }">{{ row.auditRemark || '-' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="140" fixed="right">
              <template #default="{ row }">
                <template v-if="row.requestStatus === 'PENDING'">
                  <el-button link type="primary" @click="passRefund(row)">通过</el-button>
                  <el-button link type="danger" @click="rejectRefundItem(row)">驳回</el-button>
                </template>
                <span v-else class="muted">-</span>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="暂无退费申请" />
            </template>
          </el-table>

          <div class="pager">
            <el-pagination
              v-model:current-page="refundQuery.pageNum"
              v-model:page-size="refundQuery.pageSize"
              :total="refundTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
              @current-change="loadRefunds"
              @size-change="searchRefund"
            />
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <!-- 收费标准编辑 -->
    <el-dialog v-model="ruleVisible" :title="ruleForm.id ? '编辑收费标准' : '新增收费标准'" width="520px">
      <el-form ref="ruleFormRef" :model="ruleForm" :rules="ruleRules" label-width="94px">
        <el-form-item label="费用类型" prop="feeType">
          <el-select v-model="ruleForm.feeType" placeholder="请选择费用类型" style="width: 100%">
            <el-option v-for="item in feeTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="标准名称" prop="name">
          <el-input v-model="ruleForm.name" placeholder="如 A 栋物业费标准" />
        </el-form-item>
        <el-form-item label="适用范围" prop="scopeType">
          <el-radio-group v-model="ruleForm.scopeType" @change="onScopeChange">
            <el-radio v-for="item in scopeTypeOptions" :key="item.value" :value="item.value">{{ item.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="ruleForm.scopeType === 'BUILDING'" label="所属楼宇" prop="buildingId">
          <el-select v-model="ruleForm.buildingId" placeholder="请选择楼宇" style="width: 100%">
            <el-option v-for="item in buildings" :key="item.id" :label="item.buildingName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="ruleForm.scopeType === 'ROOM'" label="所属房间" prop="roomId">
          <el-select v-model="ruleForm.roomId" filterable placeholder="请选择房间" style="width: 100%">
            <el-option
              v-for="item in rooms"
              :key="item.id"
              :label="`${item.buildingName} · ${item.roomNumber}`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="单价" prop="unitPrice">
          <el-input-number v-model="ruleForm.unitPrice" :min="0" :precision="2" :step="10" style="width: 100%" />
        </el-form-item>
        <el-form-item label="计费方式" prop="calcMode">
          <el-radio-group v-model="ruleForm.calcMode">
            <el-radio v-for="item in calcModeOptions" :key="item.value" :value="item.value">{{ item.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="ruleForm.enabled" active-text="启用" inactive-text="停用" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="ruleForm.remark" type="textarea" :rows="2" placeholder="收费口径说明等" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="ruleVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitRule">保存</el-button>
      </template>
    </el-dialog>

    <!-- 批量开单 -->
    <el-dialog v-model="generateVisible" title="生成本月账单" width="540px">
      <el-form ref="generateFormRef" :model="generateForm" :rules="generateRules" label-width="104px">
        <el-form-item label="费用所属期" prop="period">
          <el-date-picker
            v-model="generateForm.period"
            type="month"
            value-format="YYYY-MM"
            placeholder="请选择所属期"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="缴费截止日期" prop="dueDate">
          <el-date-picker
            v-model="generateForm.dueDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择截止日期"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <el-alert
        title="按已启用的收费标准为在住房间开单，同房间同类型同所属期的账单会自动跳过。"
        type="info"
        :closable="false"
        show-icon
      />
      <div v-if="generateResult" class="gen-result">
        <el-alert :type="generateResult.missingCount > 0 ? 'warning' : 'success'" :closable="false" show-icon>
          <template #title>
            新增 {{ generateResult.generated }} 条 / 跳过 {{ generateResult.skipped }} 条 / 缺少规则
            {{ generateResult.missingCount }} 条
          </template>
        </el-alert>
        <div v-if="generateResult.missingCount > 0" class="missing">
          <div class="muted">以下房间缺少收费标准或租金/面积，未能开单：</div>
          <ul>
            <li v-for="item in generateResult.missingRooms" :key="item">{{ item }}</li>
          </ul>
        </div>
      </div>
      <template #footer>
        <el-button @click="generateVisible = false">关闭</el-button>
        <el-button type="primary" :loading="submitting" @click="submitGenerate">生成账单</el-button>
      </template>
    </el-dialog>

    <!-- 手工补单 -->
    <el-dialog v-model="manualVisible" title="手工补单" width="520px">
      <el-form ref="manualFormRef" :model="manualForm" :rules="manualRules" label-width="104px">
        <el-form-item label="业主ID" prop="ownerId">
          <el-input v-model="manualForm.ownerId" placeholder="业主账号 ID" />
        </el-form-item>
        <el-form-item label="房间ID" prop="roomId">
          <el-input v-model="manualForm.roomId" placeholder="房间 ID" />
        </el-form-item>
        <el-form-item label="费用类型" prop="feeType">
          <el-select v-model="manualForm.feeType" placeholder="请选择费用类型" style="width: 100%">
            <el-option v-for="item in feeTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="费用所属期" prop="period">
          <el-date-picker
            v-model="manualForm.period"
            type="month"
            value-format="YYYY-MM"
            placeholder="请选择所属期"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="应缴金额" prop="amount">
          <el-input-number v-model="manualForm.amount" :min="0.01" :precision="2" :step="50" style="width: 100%" />
        </el-form-item>
        <el-form-item label="缴费截止日期" prop="dueDate">
          <el-date-picker
            v-model="manualForm.dueDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择截止日期"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="manualForm.remark" type="textarea" :rows="2" placeholder="补单原因等" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="manualVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitManual">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, RefreshLeft, DocumentAdd } from '@element-plus/icons-vue'
import {
  listBuildings,
  pageRooms,
  listFeeRules,
  createFeeRule,
  updateFeeRule,
  updateFeeRuleStatus,
  generateBills,
  pageOperatorBills,
  createManualBill,
  cancelBill,
  offlinePayment,
  pageOperatorPayments,
  pageOperatorRefunds,
  approveRefund,
  rejectRefund
} from '@/api'
import { labelOf, tagTypeOf, optionsOf } from '@/utils/dict'

// 收费业务字典：仅本页使用，避免影响全局字典
const feeTypeMap = {
  RENT: { label: '房租' },
  PROPERTY: { label: '物业费' },
  DEPOSIT: { label: '押金' },
  WATER: { label: '水费' },
  ELECTRIC: { label: '电费' },
  PARKING: { label: '停车费' }
}

const billStatusMap = {
  PENDING: { label: '待缴', type: 'warning' },
  PAID: { label: '已缴', type: 'success' },
  CANCELLED: { label: '已取消', type: 'info' }
}

const sourceMap = {
  AUTO: { label: '系统生成' },
  MANUAL: { label: '手工补单' }
}

const scopeTypeMap = {
  GLOBAL: { label: '全局', type: 'info' },
  BUILDING: { label: '楼宇', type: 'primary' },
  ROOM: { label: '房间', type: 'success' }
}

const calcModeMap = {
  FIXED: { label: '固定金额' },
  BY_AREA: { label: '按面积' }
}

const payMethodMap = {
  MOCK: { label: '模拟支付', type: 'primary' },
  ALIPAY: { label: '支付宝', type: 'success' },
  OFFLINE: { label: '线下收款', type: 'warning' }
}

// 页面内字典：退费申请状态
const refundStatusMap = {
  PENDING: { label: '待审批', type: 'warning' },
  APPROVED: { label: '已退款', type: 'success' },
  REJECTED: { label: '已驳回', type: 'danger' }
}

const feeTypeOptions = optionsOf(feeTypeMap)
const billStatusOptions = optionsOf(billStatusMap)
const scopeTypeOptions = optionsOf(scopeTypeMap)
const calcModeOptions = optionsOf(calcModeMap)
const refundStatusOptions = optionsOf(refundStatusMap)

const activeTab = ref('rule')
const submitting = ref(false)

const buildings = ref([])
const rooms = ref([])

function money(value) {
  const num = Number(value)
  return `¥ ${(Number.isFinite(num) ? num : 0).toFixed(2)}`
}

function formatTime(value) {
  if (!value) {
    return '-'
  }
  return String(value).replace('T', ' ').slice(0, 19)
}

function buildingName(id) {
  const item = buildings.value.find((b) => b.id === id)
  return item ? item.buildingName : ''
}

function scopeText(row) {
  if (row.scopeType === 'BUILDING') {
    return ` · ${row.buildingName || buildingName(row.buildingId) || '-'}`
  }
  if (row.scopeType === 'ROOM') {
    return ` · ${row.buildingName || buildingName(row.buildingId) || '-'} ${row.roomNumber || ''}`
  }
  return ' · 全部楼宇与房间'
}

// ---------- 收费标准 ----------
const rules = ref([])
const ruleLoading = ref(false)
const ruleToggling = ref(null)

const ruleVisible = ref(false)
const ruleFormRef = ref(null)
const ruleForm = reactive({
  id: null,
  feeType: 'PROPERTY',
  name: '',
  scopeType: 'GLOBAL',
  buildingId: null,
  roomId: null,
  unitPrice: 0,
  calcMode: 'FIXED',
  enabled: true,
  remark: ''
})

const ruleRules = {
  feeType: [{ required: true, message: '请选择费用类型', trigger: 'change' }],
  name: [{ required: true, message: '请输入标准名称', trigger: 'blur' }],
  scopeType: [{ required: true, message: '请选择适用范围', trigger: 'change' }],
  buildingId: [{ required: true, message: '请选择楼宇', trigger: 'change' }],
  roomId: [{ required: true, message: '请选择房间', trigger: 'change' }],
  unitPrice: [{ required: true, message: '请输入单价', trigger: 'blur' }]
}

async function loadRules() {
  ruleLoading.value = true
  try {
    rules.value = (await listFeeRules()) || []
  } catch (e) {
    // 拦截器已提示
  } finally {
    ruleLoading.value = false
  }
}

function openRule(row) {
  ruleForm.id = row ? row.id : null
  ruleForm.feeType = row ? row.feeType : 'PROPERTY'
  ruleForm.name = row ? row.name : ''
  ruleForm.scopeType = row ? row.scopeType : 'GLOBAL'
  ruleForm.buildingId = row ? row.buildingId : null
  ruleForm.roomId = row ? row.roomId : null
  ruleForm.unitPrice = row ? Number(row.unitPrice || 0) : 0
  ruleForm.calcMode = row && row.calcMode ? row.calcMode : 'FIXED'
  ruleForm.enabled = row ? row.enabled !== false : true
  ruleForm.remark = row ? row.remark || '' : ''
  ruleVisible.value = true
}

function onScopeChange() {
  if (ruleForm.scopeType !== 'BUILDING') {
    ruleForm.buildingId = null
  }
  if (ruleForm.scopeType !== 'ROOM') {
    ruleForm.roomId = null
  }
}

async function submitRule() {
  const valid = await ruleFormRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    const payload = {
      feeType: ruleForm.feeType,
      name: ruleForm.name,
      scopeType: ruleForm.scopeType,
      buildingId: ruleForm.scopeType === 'BUILDING' ? ruleForm.buildingId : null,
      roomId: ruleForm.scopeType === 'ROOM' ? ruleForm.roomId : null,
      unitPrice: ruleForm.unitPrice,
      calcMode: ruleForm.calcMode,
      enabled: ruleForm.enabled,
      remark: ruleForm.remark
    }
    if (ruleForm.id) {
      await updateFeeRule(ruleForm.id, payload)
    } else {
      await createFeeRule(payload)
    }
    ElMessage.success('保存成功')
    ruleVisible.value = false
    loadRules()
  } catch (e) {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

async function toggleRule(row, enabled) {
  ruleToggling.value = row.id
  try {
    await updateFeeRuleStatus(row.id, enabled)
    ElMessage.success(enabled ? '已启用' : '已停用')
    loadRules()
  } catch (e) {
    // 拦截器已提示
  } finally {
    ruleToggling.value = null
  }
}

// ---------- 账单管理 ----------
const bills = ref([])
const billTotal = ref(0)
const billLoading = ref(false)

const billQuery = reactive({
  keyword: '',
  status: '',
  feeType: '',
  period: '',
  pageNum: 1,
  pageSize: 10
})

async function loadBills() {
  billLoading.value = true
  try {
    const params = { pageNum: billQuery.pageNum, pageSize: billQuery.pageSize }
    if (billQuery.keyword) {
      params.keyword = billQuery.keyword
    }
    if (billQuery.status) {
      params.status = billQuery.status
    }
    if (billQuery.feeType) {
      params.feeType = billQuery.feeType
    }
    if (billQuery.period) {
      params.period = billQuery.period
    }
    const data = await pageOperatorBills(params)
    bills.value = data.list || []
    billTotal.value = data.total || 0
  } catch (e) {
    // 拦截器已提示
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

// 批量开单
const generateVisible = ref(false)
const generateFormRef = ref(null)
const generateResult = ref(null)
const generateForm = reactive({ period: '', dueDate: '' })

const generateRules = {
  period: [{ required: true, message: '请选择费用所属期', trigger: 'change' }],
  dueDate: [{ required: true, message: '请选择缴费截止日期', trigger: 'change' }]
}

function openGenerate() {
  const now = new Date()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const lastDay = new Date(now.getFullYear(), now.getMonth() + 1, 0)
  generateForm.period = `${now.getFullYear()}-${month}`
  generateForm.dueDate = `${lastDay.getFullYear()}-${String(lastDay.getMonth() + 1).padStart(2, '0')}-${String(
    lastDay.getDate()
  ).padStart(2, '0')}`
  generateResult.value = null
  generateVisible.value = true
}

async function submitGenerate() {
  const valid = await generateFormRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    const data = await generateBills({ period: generateForm.period, dueDate: generateForm.dueDate })
    generateResult.value = {
      generated: data.generated || 0,
      skipped: data.skipped || 0,
      missingCount: data.missingCount || 0,
      missingRooms: data.missingRooms || []
    }
    const text = `新增 ${generateResult.value.generated} 条 / 跳过 ${generateResult.value.skipped} 条 / 缺少规则 ${generateResult.value.missingCount} 条`
    if (generateResult.value.missingCount > 0) {
      ElMessage.warning(text)
    } else {
      ElMessage.success(text)
      generateVisible.value = false
    }
    searchBill()
  } catch (e) {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

// 手工补单
const manualVisible = ref(false)
const manualFormRef = ref(null)
const manualForm = reactive({
  ownerId: '',
  roomId: '',
  feeType: 'PROPERTY',
  period: '',
  amount: 100,
  dueDate: '',
  remark: ''
})

const manualRules = {
  ownerId: [{ required: true, message: '请输入业主ID', trigger: 'blur' }],
  roomId: [{ required: true, message: '请输入房间ID', trigger: 'blur' }],
  feeType: [{ required: true, message: '请选择费用类型', trigger: 'change' }],
  period: [{ required: true, message: '请选择费用所属期', trigger: 'change' }],
  amount: [{ required: true, message: '请输入应缴金额', trigger: 'blur' }],
  dueDate: [{ required: true, message: '请选择缴费截止日期', trigger: 'change' }]
}

function openManual() {
  const now = new Date()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const lastDay = new Date(now.getFullYear(), now.getMonth() + 1, 0)
  manualForm.ownerId = ''
  manualForm.roomId = ''
  manualForm.feeType = 'PROPERTY'
  manualForm.period = `${now.getFullYear()}-${month}`
  manualForm.amount = 100
  manualForm.dueDate = `${lastDay.getFullYear()}-${String(lastDay.getMonth() + 1).padStart(2, '0')}-${String(
    lastDay.getDate()
  ).padStart(2, '0')}`
  manualForm.remark = ''
  manualVisible.value = true
}

async function submitManual() {
  const valid = await manualFormRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    await createManualBill({
      ownerId: Number(manualForm.ownerId),
      roomId: Number(manualForm.roomId),
      feeType: manualForm.feeType,
      period: manualForm.period,
      amount: manualForm.amount,
      dueDate: manualForm.dueDate,
      remark: manualForm.remark
    })
    ElMessage.success('补单成功')
    manualVisible.value = false
    searchBill()
  } catch (e) {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

// 作废账单
async function cancel(row) {
  let remark = ''
  try {
    const result = await ElMessageBox.prompt(
      `确定作废账单「${row.billNo}」吗？作废后业主将无法缴费，请填写作废原因。`,
      '作废账单',
      {
        confirmButtonText: '确认作废',
        cancelButtonText: '取消',
        type: 'warning',
        inputPlaceholder: '如 账单金额有误，需重新开单',
        inputValidator: (value) => (value && value.trim() ? true : '请填写作废原因')
      }
    )
    remark = result.value.trim()
  } catch (e) {
    return
  }
  try {
    await cancelBill(row.id, remark)
    ElMessage.success('账单已作废')
    loadBills()
  } catch (e) {
    // 拦截器已提示
  }
}

// 线下收款
async function payOffline(row) {
  try {
    await ElMessageBox.confirm(
      `确定为「${row.ownerName || '-'}」的账单 ${row.billNo}（${money(row.amount)}）登记线下收款吗？登记后账单立即标记为已缴。`,
      '线下收款',
      { confirmButtonText: '确认收款', cancelButtonText: '取消', type: 'warning' }
    )
  } catch (e) {
    return
  }
  try {
    await offlinePayment(row.id, '物业端线下收款登记')
    ElMessage.success('已登记线下收款')
    loadBills()
    loadPayments()
  } catch (e) {
    // 拦截器已提示
  }
}

// ---------- 缴费流水 ----------
const payments = ref([])
const paymentTotal = ref(0)
const paymentLoading = ref(false)
const paymentQuery = reactive({ keyword: '', pageNum: 1, pageSize: 10 })

const pageAmount = computed(() =>
  payments.value.reduce((sum, item) => sum + (Number(item.amount) || 0), 0)
)

async function loadPayments() {
  paymentLoading.value = true
  try {
    const params = { pageNum: paymentQuery.pageNum, pageSize: paymentQuery.pageSize }
    if (paymentQuery.keyword) {
      params.keyword = paymentQuery.keyword
    }
    const data = await pageOperatorPayments(params)
    payments.value = data.list || []
    paymentTotal.value = data.total || 0
  } catch (e) {
    // 拦截器已提示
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

// ---------- 退费管理 ----------
const refunds = ref([])
const refundTotal = ref(0)
const refundLoading = ref(false)
const refundQuery = reactive({ keyword: '', status: '', pageNum: 1, pageSize: 10 })

async function loadRefunds() {
  refundLoading.value = true
  try {
    const params = { pageNum: refundQuery.pageNum, pageSize: refundQuery.pageSize }
    if (refundQuery.keyword) {
      params.keyword = refundQuery.keyword
    }
    if (refundQuery.status) {
      params.status = refundQuery.status
    }
    const data = await pageOperatorRefunds(params)
    refunds.value = data.list || []
    refundTotal.value = data.total || 0
  } catch (e) {
    // 拦截器已提示
  } finally {
    refundLoading.value = false
  }
}

function searchRefund() {
  refundQuery.pageNum = 1
  loadRefunds()
}

function resetRefund() {
  refundQuery.keyword = ''
  refundQuery.status = ''
  searchRefund()
}

async function passRefund(row) {
  try {
    await ElMessageBox.confirm(
      `确认通过「${row.ownerName || '-'}」的退费申请 ${row.requestNo}（${money(row.amount)}）吗？通过后将立即退款并生成退款凭证。`,
      '通过退费申请',
      { confirmButtonText: '确认通过', cancelButtonText: '取消', type: 'warning' }
    )
  } catch (e) {
    return
  }
  try {
    const data = await approveRefund(row.id)
    ElMessage.success(`已退款，退款凭证号 ${data?.refundNo || '-'}`)
    loadRefunds()
    loadPayments()
    loadBills()
  } catch (e) {
    // 拦截器已提示
  }
}

async function rejectRefundItem(row) {
  let remark = ''
  try {
    const result = await ElMessageBox.prompt(
      `确定驳回退费申请 ${row.requestNo}（${money(row.amount)}）吗？请填写驳回原因，业主可在退款记录中查看。`,
      '驳回退费申请',
      {
        confirmButtonText: '确认驳回',
        cancelButtonText: '取消',
        type: 'warning',
        inputPlaceholder: '如 账单已享受优惠，不符合退费条件',
        inputValidator: (value) => (value && value.trim() ? true : '请填写驳回原因')
      }
    )
    remark = result.value.trim()
  } catch (e) {
    return
  }
  try {
    await rejectRefund(row.id, remark)
    ElMessage.success('已驳回退费申请')
    loadRefunds()
  } catch (e) {
    // 拦截器已提示
  }
}

async function loadBase() {
  try {
    const [buildingList, roomPage] = await Promise.all([
      listBuildings(),
      pageRooms({ pageNum: 1, pageSize: 100 })
    ])
    buildings.value = buildingList || []
    rooms.value = (roomPage && roomPage.list) || []
  } catch (e) {
    // 拦截器已提示
  }
}

onMounted(async () => {
  await loadBase()
  loadRules()
  loadBills()
  loadPayments()
  loadRefunds()
})
</script>

<style scoped>
.scope-text {
  margin-left: 6px;
  font-size: 13px;
  color: var(--text-sub);
}

.overdue-tag {
  margin-left: 6px;
}

.sum {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.sum-value {
  font-size: 16px;
  font-weight: 600;
  color: var(--brand);
}

.gen-result {
  margin-top: 14px;
}

.missing {
  margin-top: 10px;
}

.missing ul {
  margin: 6px 0 0;
  padding-left: 20px;
  font-size: 13px;
  color: var(--text-sub);
  line-height: 1.9;
  max-height: 160px;
  overflow-y: auto;
}
</style>
