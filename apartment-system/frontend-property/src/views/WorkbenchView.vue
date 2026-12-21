<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">物业工作台</h2>
        <p class="page-desc">待办事项、房源现状与最新公告一览，具体业务办理请进入左侧对应菜单</p>
      </div>
      <el-button :icon="Refresh" :loading="loading" @click="loadAll">刷新</el-button>
    </div>

    <div class="todo-grid">
      <div v-for="item in todos" :key="item.key" class="todo-card" @click="router.push(item.path)">
        <div class="todo-icon" :class="item.tone">
          <el-icon><component :is="item.icon" /></el-icon>
        </div>
        <div class="todo-body">
          <div class="todo-label">{{ item.label }}</div>
          <div class="todo-value">
            {{ todo[item.key] }}
            <span class="todo-unit">条</span>
          </div>
        </div>
        <el-icon class="todo-arrow"><ArrowRight /></el-icon>
      </div>
    </div>

    <div class="split-grid">
      <div class="panel">
        <div class="panel-head">
          <span>房源现状</span>
          <span class="muted">全部楼宇 · 实时状态</span>
        </div>
        <div class="room-grid">
          <StatCard label="总房源" :value="room.totalRooms || 0" unit="间" icon="House" />
          <StatCard
            label="已入住"
            :value="room.occupiedRooms || 0"
            unit="间"
            icon="Key"
            tone="green"
            :hint="`入住率 ${room.occupancyRate || 0}%`"
          />
          <StatCard label="空置" :value="room.vacantRooms || 0" unit="间" icon="Box" tone="orange" />
          <StatCard label="停用" :value="room.disabledRooms || 0" unit="间" icon="CircleClose" tone="purple" />
        </div>
        <div class="room-bar">
          <div class="room-bar-track">
            <div class="room-bar-seg occupied" :style="{ width: occupiedPercent + '%' }"></div>
            <div class="room-bar-seg vacant" :style="{ width: vacantPercent + '%' }"></div>
            <div class="room-bar-seg disabled" :style="{ width: disabledPercent + '%' }"></div>
          </div>
        </div>
      </div>

      <div class="panel">
        <div class="panel-head">
          <span>最新公告</span>
          <el-link type="primary" :underline="false" @click="router.push('/notices')">公告服务</el-link>
        </div>
        <div v-if="notices.length" class="notice-list">
          <div v-for="item in notices" :key="item.id" class="notice-item">
            <div class="notice-main">
              <div class="notice-title">{{ item.title }}</div>
              <div class="notice-time">{{ item.publishAt || '未发布' }}</div>
            </div>
            <el-tag :type="tagTypeOf(noticeStatusMap, item.noticeStatus)" effect="light" size="small">
              {{ labelOf(noticeStatusMap, item.noticeStatus) }}
            </el-tag>
          </div>
        </div>
        <el-empty v-else description="暂无公告" :image-size="70" />
      </div>
    </div>

    <div class="panel">
      <div class="panel-head">
        <span>最近申请</span>
        <el-link type="primary" :underline="false" @click="router.push('/checkin')">前往办理</el-link>
      </div>
      <el-table v-loading="loading" :data="applications" size="small" empty-text="暂无申请记录">
        <el-table-column label="业主" min-width="110">
          <template #default="{ row }">{{ row.ownerName || '-' }}</template>
        </el-table-column>
        <el-table-column label="房源" min-width="140">
          <template #default="{ row }">{{ row.buildingName }} · {{ row.roomNumber }}</template>
        </el-table-column>
        <el-table-column label="类型" width="110">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(applicationTypeMap, row.applicationType)" effect="plain" size="small">
              {{ labelOf(applicationTypeMap, row.applicationType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(applicationStatusMap, row.applicationStatus)" effect="light" size="small">
              {{ labelOf(applicationStatusMap, row.applicationStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="提交时间" width="160" prop="submittedAt" />
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="router.push(row.applicationType === 'CHECK_OUT' ? '/checkout' : '/checkin')">
              去办理
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Refresh, ArrowRight, User, Tickets, Key, Lock, Wallet, Warning } from '@element-plus/icons-vue'
import StatCard from '@/components/StatCard.vue'
import {
  pageUsers,
  pageApplications,
  listPermissions,
  pageNotices,
  statOverview,
  pageOperatorRefunds,
  pageOperatorBills
} from '@/api'
import { defaultRange } from '@/utils/date'
import { noticeStatusMap, applicationStatusMap, applicationTypeMap, labelOf, tagTypeOf } from '@/utils/dict'

const router = useRouter()

const loading = ref(false)
const room = reactive({})
const todo = reactive({
  pendingOwners: 0,
  pendingApplications: 0,
  pendingCheckIns: 0,
  pendingPermissions: 0,
  // 收费相关待办
  pendingRefunds: 0,
  overdueBills: 0
})
const applications = ref([])
const notices = ref([])

// 日常待办，点击直接进入对应办理页面；后两项为收费相关待办，统一进入收费业务页
const todos = [
  { key: 'pendingOwners', label: '待审业主', path: '/owners', icon: User, tone: 'blue' },
  { key: 'pendingApplications', label: '待审批申请', path: '/checkin', icon: Tickets, tone: 'orange' },
  { key: 'pendingCheckIns', label: '待确认入住', path: '/checkin', icon: Key, tone: 'green' },
  { key: 'pendingPermissions', label: '待配置门禁', path: '/access', icon: Lock, tone: 'purple' },
  { key: 'pendingRefunds', label: '待审批退费', path: '/finance', icon: Wallet, tone: 'teal' },
  { key: 'overdueBills', label: '逾期账单', path: '/finance', icon: Warning, tone: 'red' }
]

const total = computed(() => Number(room.totalRooms) || 0)

function percent(value) {
  if (!total.value) {
    return 0
  }
  return Math.round((Number(value || 0) / total.value) * 100)
}

const occupiedPercent = computed(() => percent(room.occupiedRooms))
const vacantPercent = computed(() => percent(room.vacantRooms))
const disabledPercent = computed(() => percent(room.disabledRooms))

// 从 allSettled 结果中取成功值，失败时返回空值，保证单个接口异常不影响其余待办
function settledValue(result) {
  return result && result.status === 'fulfilled' ? result.value : null
}

async function loadAll() {
  loading.value = true
  try {
    const [
      pendingUsers,
      submitted,
      approvedCheckIn,
      pendingPermissions,
      roomStat,
      appPage,
      noticePage,
      pendingRefunds,
      pendingBills
    ] = await Promise.allSettled([
      pageUsers({ auditStatus: 'PENDING', pageNum: 1, pageSize: 1 }),
      pageApplications({ applicationStatus: 'SUBMITTED', pageNum: 1, pageSize: 1 }),
      pageApplications({ applicationStatus: 'APPROVED', applicationType: 'CHECK_IN', pageNum: 1, pageSize: 1 }),
      listPermissions({ permissionStatus: 'PENDING' }),
      statOverview(defaultRange()),
      pageApplications({ pageNum: 1, pageSize: 6 }),
      pageNotices({ pageNum: 1, pageSize: 5 }),
      // 收费相关待办：待审批退费取总数
      pageOperatorRefunds({ status: 'PENDING', pageNum: 1, pageSize: 1 }),
      // 收费相关待办：逾期账单后端无 overdue 过滤参数，取一页待缴账单后前端计数
      pageOperatorBills({ status: 'PENDING', pageNum: 1, pageSize: 200 })
    ])
    const usersPage = settledValue(pendingUsers)
    const submittedPage = settledValue(submitted)
    const checkInPage = settledValue(approvedCheckIn)
    const permissionList = settledValue(pendingPermissions)
    const refundPage = settledValue(pendingRefunds)
    const billPage = settledValue(pendingBills)
    const billList = (billPage && billPage.list) || []
    todo.pendingOwners = usersPage?.total || 0
    todo.pendingApplications = submittedPage?.total || 0
    todo.pendingCheckIns = checkInPage?.total || 0
    todo.pendingPermissions = Array.isArray(permissionList) ? permissionList.length : 0
    todo.pendingRefunds = refundPage?.total || 0
    todo.overdueBills = billList.filter((item) => item.overdue === true).length
    Object.assign(room, settledValue(roomStat) || {})
    applications.value = settledValue(appPage)?.list || []
    notices.value = settledValue(noticePage)?.list || []
  } finally {
    loading.value = false
  }
}

onMounted(loadAll)
</script>

<style scoped>
/* 六项待办：3 列 × 2 行自适应排布 */
.todo-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
  margin-bottom: 16px;
}

.todo-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 18px;
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 2px 12px rgba(20, 40, 90, 0.06);
  cursor: pointer;
  transition: all 0.2s ease;
}

.todo-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(20, 40, 90, 0.1);
}

.todo-icon {
  width: 42px;
  height: 42px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 19px;
}

.todo-icon.blue {
  color: #2f63f2;
  background: #eef3ff;
}

.todo-icon.orange {
  color: #d78a12;
  background: #fdf5e6;
}

.todo-icon.green {
  color: #17a67c;
  background: #e9f8f2;
}

.todo-icon.purple {
  color: #7059d8;
  background: #f0ecff;
}

/* 收费相关待办补充两种色调，延续现有图标风格 */
.todo-icon.teal {
  color: #0f8fa8;
  background: #e7f6f9;
}

.todo-icon.red {
  color: #d64545;
  background: #fdeeee;
}

.todo-body {
  flex: 1;
}

.todo-label {
  font-size: 13px;
  color: var(--text-sub);
}

.todo-value {
  font-size: 24px;
  font-weight: 700;
  margin-top: 4px;
}

.todo-unit {
  font-size: 12px;
  font-weight: 500;
  color: var(--text-sub);
  margin-left: 2px;
}

.todo-arrow {
  color: #b7c2d4;
}

.split-grid {
  display: grid;
  grid-template-columns: 1.15fr 1fr;
  gap: 16px;
  margin-bottom: 16px;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 14px;
}

.room-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
}

.room-bar {
  margin-top: 14px;
}

.room-bar-track {
  display: flex;
  height: 8px;
  border-radius: 6px;
  overflow: hidden;
  background: #eef1f7;
}

.room-bar-seg.occupied {
  background: #2f63f2;
}

.room-bar-seg.vacant {
  background: #17a67c;
}

.room-bar-seg.disabled {
  background: #b7c2d4;
}

.notice-list {
  display: flex;
  flex-direction: column;
}

.notice-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 11px 0;
  border-bottom: 1px dashed #e6ebf4;
}

.notice-item:last-child {
  border-bottom: none;
}

.notice-main {
  min-width: 0;
}

.notice-title {
  font-size: 13px;
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.notice-time {
  font-size: 12px;
  color: var(--text-sub);
  margin-top: 3px;
}

@media (max-width: 1200px) {
  .todo-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .split-grid {
    grid-template-columns: 1fr;
  }
}
</style>
