<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">数据概览</h2>
        <p class="page-desc">待办事项与房源现状，区间统计与报表请前往统计报表</p>
      </div>
      <div class="head-actions">
        <el-button :icon="Refresh" :loading="loading" @click="loadAll">刷新</el-button>
        <el-button type="primary" plain @click="router.push('/statistics')">前往统计报表</el-button>
      </div>
    </div>

    <!-- 待办：按当前需要处理的数量给出入口 -->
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

    <!-- 房源现状：只反映当前存量，不做时间区间分析 -->
    <div class="panel">
      <div class="panel-head">
        <span>房源现状</span>
        <span class="muted">全部楼宇 · 实时状态</span>
      </div>
      <div class="stat-grid">
        <StatCard label="总房源" :value="overview.totalRooms || 0" unit="间" icon="House" hint="全部楼宇房间数" />
        <StatCard
          label="已入住"
          :value="overview.occupiedRooms || 0"
          unit="间"
          icon="Key"
          tone="green"
          :hint="`入住率 ${overview.occupancyRate || 0}%`"
        />
        <StatCard
          label="空置房源"
          :value="overview.vacantRooms || 0"
          unit="间"
          icon="Box"
          tone="orange"
          hint="可对外申请的房间"
        />
        <StatCard
          label="停用房间"
          :value="overview.disabledRooms || 0"
          unit="间"
          icon="CircleClose"
          tone="purple"
          hint="暂不参与申请"
        />
      </div>
      <div class="room-bar">
        <div class="room-bar-track">
          <div class="room-bar-seg occupied" :style="{ width: occupiedPercent + '%' }"></div>
          <div class="room-bar-seg vacant" :style="{ width: vacantPercent + '%' }"></div>
          <div class="room-bar-seg disabled" :style="{ width: disabledPercent + '%' }"></div>
        </div>
        <div class="room-legend">
          <span><i class="dot occupied"></i>已入住 {{ overview.occupiedRooms || 0 }}</span>
          <span><i class="dot vacant"></i>空置 {{ overview.vacantRooms || 0 }}</span>
          <span><i class="dot disabled"></i>停用 {{ overview.disabledRooms || 0 }}</span>
        </div>
      </div>
    </div>

    <div class="split-grid">
      <div class="panel">
        <div class="panel-head">
          <span>最近申请</span>
          <el-link type="primary" :underline="false" @click="router.push('/applications')">查看全部</el-link>
        </div>
        <el-table :data="recentApplications" size="small" empty-text="暂无申请记录">
          <el-table-column label="业主" prop="ownerName" min-width="90" />
          <el-table-column label="房源" min-width="110">
            <template #default="{ row }">{{ row.buildingName }} {{ row.roomNumber }}</template>
          </el-table-column>
          <el-table-column label="类型" width="96">
            <template #default="{ row }">
              <el-tag size="small" :type="applicationTypeMap[row.applicationType]?.type || 'info'" effect="plain">
                {{ applicationTypeMap[row.applicationType]?.label || row.applicationType }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="92">
            <template #default="{ row }">
              <el-tag size="small" :type="applicationStatusMap[row.applicationStatus]?.type || 'info'">
                {{ applicationStatusMap[row.applicationStatus]?.label || row.applicationStatus }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="提交时间" width="150">
            <template #default="{ row }">{{ formatTime(row.submittedAt) }}</template>
          </el-table-column>
        </el-table>
      </div>

      <div class="panel">
        <div class="panel-head">
          <span>最新公告</span>
          <el-link type="primary" :underline="false" @click="router.push('/notices')">进入管理</el-link>
        </div>
        <div v-if="notices.length" class="notice-list">
          <div v-for="item in notices" :key="item.id" class="notice-item" @click="router.push('/notices')">
            <div class="notice-title">{{ item.title }}</div>
            <div class="notice-meta">
              <el-tag size="small" :type="noticeStatusMap[item.noticeStatus]?.type || 'info'" effect="plain">
                {{ noticeStatusMap[item.noticeStatus]?.label || item.noticeStatus }}
              </el-tag>
              <span>{{ formatTime(item.publishAt) }}</span>
            </div>
          </div>
        </div>
        <el-empty v-else description="暂无公告" :image-size="72" />
      </div>
    </div>

    <div class="panel quick-panel">
      <div class="panel-head">
        <span>常用入口</span>
      </div>
      <div class="quick-grid">
        <div v-for="item in quickLinks" :key="item.path" class="quick-item" @click="router.push(item.path)">
          <el-icon><component :is="item.icon" /></el-icon>
          <div>
            <div class="quick-title">{{ item.title }}</div>
            <div class="quick-desc">{{ item.desc }}</div>
          </div>
        </div>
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
  statOverview,
  pageUsers,
  pageApplications,
  listPermissions,
  pageNotices
} from '@/api'
import { defaultRange } from '@/utils/date'
import { applicationStatusMap, applicationTypeMap, noticeStatusMap } from '@/utils/dict'

const router = useRouter()

const loading = ref(false)
const overview = reactive({})
const todo = reactive({
  pendingUsers: 0,
  pendingApplications: 0,
  pendingCheckIns: 0,
  pendingPermissions: 0
})
const recentApplications = ref([])
const notices = ref([])

const todos = [
  { key: 'pendingUsers', label: '待审核账号', path: '/users', icon: User, tone: 'blue' },
  { key: 'pendingApplications', label: '待审批申请', path: '/applications', icon: Tickets, tone: 'orange' },
  { key: 'pendingCheckIns', label: '待确认入住', path: '/applications', icon: Key, tone: 'green' },
  { key: 'pendingPermissions', label: '待配置门禁', path: '/access', icon: Lock, tone: 'purple' }
]

const quickLinks = [
  { path: '/applications', title: '审批入住申请', desc: '审核并确认入住', icon: 'Tickets' },
  { path: '/access', title: '配置门禁权限', desc: '为住户开通门禁', icon: 'Lock' },
  { path: '/notices', title: '发布公告', desc: '通知全部住户', icon: 'BellFilled' },
  { path: '/knowledge', title: '维护咨询知识库', desc: '完善智能问答条目', icon: 'ChatDotRound' }
]

const total = computed(() => Number(overview.totalRooms) || 0)

function percent(value) {
  if (!total.value) {
    return 0
  }
  return Math.round((Number(value || 0) / total.value) * 100)
}

const occupiedPercent = computed(() => percent(overview.occupiedRooms))
const vacantPercent = computed(() => percent(overview.vacantRooms))
const disabledPercent = computed(() => percent(overview.disabledRooms))

function formatTime(value) {
  if (!value) {
    return '-'
  }
  return String(value).replace('T', ' ').slice(0, 16)
}

async function loadAll() {
  loading.value = true
  try {
    const [ov, users, submitted, approved, pendingPermissions, apps, noticePage] = await Promise.all([
      statOverview(defaultRange()),
      pageUsers({ auditStatus: 'PENDING', pageNum: 1, pageSize: 1 }),
      pageApplications({ applicationStatus: 'SUBMITTED', pageNum: 1, pageSize: 1 }),
      pageApplications({ applicationStatus: 'APPROVED', applicationType: 'CHECK_IN', pageNum: 1, pageSize: 1 }),
      listPermissions({ permissionStatus: 'PENDING' }),
      pageApplications({ pageNum: 1, pageSize: 5 }),
      pageNotices({ pageNum: 1, pageSize: 3 })
    ])
    Object.assign(overview, ov || {})
    todo.pendingUsers = users?.total || 0
    todo.pendingApplications = submitted?.total || 0
    todo.pendingCheckIns = approved?.total || 0
    todo.pendingPermissions = Array.isArray(pendingPermissions) ? pendingPermissions.length : 0
    recentApplications.value = apps?.list || []
    notices.value = noticePage?.list || []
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

.todo-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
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
  border: 1px solid #edf0f7;
  cursor: pointer;
  transition: all 0.2s ease;
}

.todo-card:hover {
  border-color: var(--brand);
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(47, 99, 242, 0.08);
}

.todo-icon {
  width: 44px;
  height: 44px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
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
  font-size: 24px;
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

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.room-bar {
  margin-top: 18px;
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

.room-legend {
  display: flex;
  gap: 24px;
  margin-top: 10px;
  font-size: 12px;
  color: var(--text-sub);
}

.room-legend .dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  margin-right: 6px;
}

.dot.occupied {
  background: #2f63f2;
}

.dot.vacant {
  background: #7ea6ff;
}

.dot.disabled {
  background: #d7dbe6;
}

.split-grid {
  display: grid;
  grid-template-columns: 1.5fr 1fr;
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

.notice-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.notice-item {
  padding: 12px 14px;
  border-radius: 10px;
  background: #f7f9fe;
  cursor: pointer;
  transition: background 0.2s ease;
}

.notice-item:hover {
  background: var(--brand-light);
}

.notice-title {
  font-size: 14px;
  color: var(--text-main);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.notice-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 8px;
  font-size: 12px;
  color: var(--text-sub);
}

.quick-panel {
  margin-top: 16px;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}

.quick-item {
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 14px;
  border-radius: 10px;
  background: #f7f9fe;
  cursor: pointer;
  transition: all 0.2s ease;
}

.quick-item:hover {
  background: var(--brand-light);
  transform: translateY(-2px);
}

.quick-item .el-icon {
  font-size: 20px;
  color: var(--brand);
}

.quick-title {
  font-size: 14px;
  font-weight: 600;
}

.quick-desc {
  font-size: 12px;
  color: var(--text-sub);
  margin-top: 3px;
}

@media (max-width: 1280px) {
  .todo-grid,
  .stat-grid,
  .quick-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .split-grid {
    grid-template-columns: 1fr;
  }
}
</style>
