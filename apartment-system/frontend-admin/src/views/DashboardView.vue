<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">全局工作台</h2>
        <p class="page-desc">账号规模、系统活跃度与业务待办总览，日常业务办理由公寓运营人员在工作台完成</p>
      </div>
      <div class="head-actions">
        <el-button :icon="Refresh" :loading="loading" @click="loadAll">刷新</el-button>
        <el-button type="primary" plain @click="router.push('/statistics')">前往统计分析</el-button>
      </div>
    </div>

    <div class="stat-grid">
      <StatCard label="系统管理员" :value="overview.admins || 0" unit="个" icon="Avatar" hint="负责全局管理与安全审计" />
      <StatCard label="公寓运营人员" :value="overview.operators || 0" unit="人" icon="User" tone="green" hint="负责日常公寓业务" />
      <StatCard
        label="业主账号"
        :value="overview.owners || 0"
        unit="个"
        icon="House"
        tone="orange"
        :hint="`待审核 ${overview.pendingOwners || 0} 个`"
      />
      <StatCard
        label="停用账号"
        :value="overview.disabledAccounts || 0"
        unit="个"
        icon="CircleClose"
        tone="purple"
        hint="停用后无法登录"
      />
    </div>

    <div class="panel todo-panel">
      <div class="panel-head">
        <span>业务待办</span>
        <span class="muted">全局视角，可跳转监管页面查看明细</span>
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
    </div>

    <div class="split-grid">
      <div class="panel">
        <div class="panel-head">
          <span>房源现状</span>
          <span class="muted">全部楼宇 · 实时状态</span>
        </div>
        <div class="stat-grid small">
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
          <span>今日系统活跃度</span>
          <span class="muted">{{ todayText }}</span>
        </div>
        <div class="activity-list">
          <div class="activity-item">
            <span>登录成功</span>
            <strong>{{ overview.todayLogins || 0 }}</strong>
          </div>
          <div class="activity-item">
            <span>登录失败</span>
            <strong class="warn">{{ overview.todayLoginFailures || 0 }}</strong>
          </div>
          <div class="activity-item">
            <span>后台操作</span>
            <strong>{{ overview.todayOperations || 0 }}</strong>
          </div>
        </div>
        <div class="activity-tip">
          <span>登录失败次数异常时，可在安全审计中查看登录日志</span>
          <el-button link type="primary" @click="router.push('/logs/login')">查看日志</el-button>
        </div>
      </div>
    </div>

    <div class="split-grid">
      <div class="panel">
        <div class="panel-head">
          <span>最近登录</span>
          <el-link type="primary" :underline="false" @click="router.push('/logs/login')">查看全部</el-link>
        </div>
        <el-table :data="loginLogs" size="small" empty-text="暂无登录记录">
          <el-table-column label="账号" min-width="120">
            <template #default="{ row }">{{ row.displayName || row.loginIdentifier }}</template>
          </el-table-column>
          <el-table-column label="角色" width="110">
            <template #default="{ row }">{{ labelOf(roleMap, row.role) }}</template>
          </el-table-column>
          <el-table-column label="结果" width="96">
            <template #default="{ row }">
              <el-tag size="small" :type="tagTypeOf(loginResultMap, row.loginResult)">
                {{ labelOf(loginResultMap, row.loginResult) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="时间" width="150">
            <template #default="{ row }">{{ formatTime(row.loginAt) }}</template>
          </el-table-column>
        </el-table>
      </div>

      <div class="panel">
        <div class="panel-head">
          <span>最近业务操作</span>
          <el-link type="primary" :underline="false" @click="router.push('/logs/operation')">查看全部</el-link>
        </div>
        <el-table :data="operationLogs" size="small" empty-text="暂无操作记录">
          <el-table-column label="操作人" min-width="110">
            <template #default="{ row }">{{ row.operatorName || '-' }}</template>
          </el-table-column>
          <el-table-column label="模块" width="110">
            <template #default="{ row }">{{ bizModuleMap[row.bizModule] || row.bizModule }}</template>
          </el-table-column>
          <el-table-column label="操作" min-width="140" prop="actionName" />
          <el-table-column label="时间" width="150">
            <template #default="{ row }">{{ formatTime(row.operatedAt) }}</template>
          </el-table-column>
        </el-table>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Refresh, ArrowRight, User, Tickets, Key, Lock } from '@element-plus/icons-vue'
import StatCard from '@/components/StatCard.vue'
import {
  systemOverview,
  pageLoginLogs,
  pageOperationLogs,
  statOverview,
  pageApplications,
  listPermissions,
  pageUsers
} from '@/api'
import { defaultRange } from '@/utils/date'
import { roleMap, loginResultMap, bizModuleMap, labelOf, tagTypeOf } from '@/utils/dict'

const router = useRouter()

const loading = ref(false)
const overview = reactive({})
const room = reactive({})
const todo = reactive({
  pendingOwners: 0,
  pendingApplications: 0,
  pendingCheckIns: 0,
  pendingPermissions: 0
})
const loginLogs = ref([])
const operationLogs = ref([])

const todos = [
  { key: 'pendingOwners', label: '待审核业主', path: '/users', icon: User, tone: 'blue' },
  { key: 'pendingApplications', label: '待审批申请', path: '/applications', icon: Tickets, tone: 'orange' },
  { key: 'pendingCheckIns', label: '待确认入住', path: '/applications', icon: Key, tone: 'green' },
  { key: 'pendingPermissions', label: '待配置门禁', path: '/access', icon: Lock, tone: 'purple' }
]

const todayText = new Date().toLocaleDateString('zh-CN', { month: 'long', day: 'numeric' })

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

function formatTime(value) {
  if (!value) {
    return '-'
  }
  return String(value).replace('T', ' ').slice(0, 16)
}

async function loadAll() {
  loading.value = true
  try {
    const [sys, roomStat, pendingUsers, submitted, approved, pendingPermissions, loginPage, operationPage] =
      await Promise.all([
        systemOverview(),
        statOverview(defaultRange()),
        pageUsers({ auditStatus: 'PENDING', pageNum: 1, pageSize: 1 }),
        pageApplications({ applicationStatus: 'SUBMITTED', pageNum: 1, pageSize: 1 }),
        pageApplications({ applicationStatus: 'APPROVED', applicationType: 'CHECK_IN', pageNum: 1, pageSize: 1 }),
        listPermissions({ permissionStatus: 'PENDING' }),
        pageLoginLogs({ pageNum: 1, pageSize: 5 }),
        pageOperationLogs({ pageNum: 1, pageSize: 5 })
      ])
    Object.assign(overview, sys || {})
    Object.assign(room, roomStat || {})
    todo.pendingOwners = pendingUsers?.total || 0
    todo.pendingApplications = submitted?.total || 0
    todo.pendingCheckIns = approved?.total || 0
    todo.pendingPermissions = Array.isArray(pendingPermissions) ? pendingPermissions.length : 0
    loginLogs.value = loginPage?.list || []
    operationLogs.value = operationPage?.list || []
  } catch (e) {
    // 请求层已统一提示
  } finally {
    loading.value = false
  }
}

onMounted(loadAll)
</script>

<style scoped>
.head-actions {
  display: flex;
  gap: 10px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.stat-grid.small {
  gap: 12px;
}

.todo-panel {
  margin-top: 16px;
}

.todo-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.todo-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px;
  border-radius: 12px;
  background: #f7f9fe;
  cursor: pointer;
  transition: all 0.2s ease;
}

.todo-card:hover {
  background: var(--brand-light);
  transform: translateY(-2px);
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
  color: #7b5cf0;
  background: #f1edff;
}

.todo-body {
  flex: 1;
}

.todo-label {
  font-size: 13px;
  color: var(--text-sub);
}

.todo-value {
  margin-top: 4px;
  font-size: 22px;
  font-weight: 600;
  color: var(--text-main);
  line-height: 1.2;
}

.todo-unit {
  font-size: 12px;
  font-weight: 400;
  color: var(--text-sub);
  margin-left: 2px;
}

.todo-arrow {
  color: #c2cad9;
}

.room-bar {
  margin-top: 16px;
}

.room-bar-track {
  display: flex;
  height: 10px;
  border-radius: 999px;
  overflow: hidden;
  background: #f1f3f8;
}

.room-bar-seg.occupied {
  background: #2f63f2;
}

.room-bar-seg.vacant {
  background: #7ea6ff;
}

.room-bar-seg.disabled {
  background: #d7dbe6;
}

.split-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  margin-top: 16px;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 12px;
}

.activity-list {
  display: flex;
  gap: 12px;
}

.activity-item {
  flex: 1;
  background: #f7f9fe;
  border-radius: 10px;
  padding: 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  font-size: 13px;
  color: var(--text-sub);
}

.activity-item strong {
  font-size: 22px;
  color: var(--text-main);
}

.activity-item strong.warn {
  color: #e08a12;
}

.activity-tip {
  margin-top: 14px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  color: var(--text-sub);
  background: #f7f9fe;
  border-radius: 8px;
  padding: 10px 12px;
}

@media (max-width: 1280px) {
  .stat-grid,
  .todo-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .split-grid {
    grid-template-columns: 1fr;
  }
}
</style>
