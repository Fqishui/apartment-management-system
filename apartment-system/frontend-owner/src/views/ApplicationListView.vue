<template>
  <div class="page app-page">
    <div class="page-head">
      <div>
        <h2 class="page-title">我的申请</h2>
        <p class="page-desc">查询入住与退房申请的处理状态，并查看完整审批进度。</p>
      </div>
      <el-button :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
    </div>

    <section class="panel filter-panel">
      <div class="filter-row">
        <el-select
          v-model="query.applicationType"
          placeholder="申请类型"
          clearable
          style="width: 140px"
        >
          <el-option label="入住申请" value="CHECK_IN" />
          <el-option label="退房申请" value="CHECK_OUT" />
        </el-select>

        <el-select
          v-model="query.applicationStatus"
          placeholder="申请状态"
          clearable
          style="width: 140px"
        >
          <el-option label="待审批" value="SUBMITTED" />
          <el-option label="已通过" value="APPROVED" />
          <el-option label="已驳回" value="REJECTED" />
          <el-option label="已办结" value="COMPLETED" />
        </el-select>

        <el-button type="primary" :icon="Search" @click="handleSearch">
          查询
        </el-button>
        <el-button @click="handleReset">重置</el-button>

        <span class="spacer"></span>
        <span class="filter-count">共 <b>{{ total }}</b> 条申请</span>
      </div>
    </section>

    <div v-loading="loading" class="app-body">
      <div v-if="list.length" class="app-list">
        <article v-for="row in list" :key="row.id" class="app-card">
          <RoomThumb
            class="app-cover"
            :room-id="row.roomId"
            :alt="roomTitle(row)"
            ratio="4 / 3"
          />

          <div class="app-main">
            <div class="app-top">
              <span
                class="type-chip"
                :class="`is-${tagTypeOf(applicationTypeMap, row.applicationType)}`"
              >
                {{ labelOf(applicationTypeMap, row.applicationType) }}
              </span>

              <span class="app-room">{{ roomTitle(row) }}</span>

              <span
                class="status-chip"
                :class="`is-${tagTypeOf(applicationStatusMap, row.applicationStatus)}`"
              >
                {{ labelOf(applicationStatusMap, row.applicationStatus) }}
              </span>
            </div>

            <p class="app-remark">{{ row.remark || '未填写申请说明' }}</p>

            <div class="app-meta">
              <span>申请编号 #{{ row.id }}</span>
              <span class="meta-dot" aria-hidden="true"></span>
              <span>提交 {{ formatDateTime(row.submittedAt) }}</span>
            </div>
          </div>

          <div class="app-side">
            <el-button type="primary" plain size="small" @click="openProgress(row)">
              查看进度
            </el-button>
          </div>
        </article>
      </div>

      <div v-else-if="!loading" class="empty-block">
        <div class="empty-icon">
          <el-icon><Tickets /></el-icon>
        </div>
        <p class="empty-title">暂无申请记录</p>
        <p class="empty-desc">提交入住或退房申请后，可以在这里查看处理状态与审批进度。</p>
      </div>

      <div v-if="list.length" class="pager">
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

    <el-drawer v-model="drawerVisible" title="申请进度" size="480px">
      <div v-loading="progressLoading" class="progress-body">
        <template v-if="progress">
          <div v-if="progress.application" class="progress-card">
            <RoomThumb
              class="progress-cover"
              :room-id="progress.application.roomId"
              :alt="roomTitle(progress.application)"
              ratio="4 / 3"
            />

            <div class="progress-info">
              <p class="progress-room">{{ roomTitle(progress.application) }}</p>

              <p class="progress-no">
                {{ labelOf(applicationTypeMap, progress.application.applicationType) }}
                · 申请编号 #{{ progress.application.id }}
              </p>

              <span
                class="status-chip"
                :class="`is-${tagTypeOf(applicationStatusMap, progress.application.applicationStatus)}`"
              >
                {{ labelOf(applicationStatusMap, progress.application.applicationStatus) }}
              </span>
            </div>
          </div>

          <div class="block">
            <p class="block-eyebrow">PROCESS · 审批进度</p>

            <ol v-if="approvals.length" class="timeline">
              <li
                v-for="item in approvals"
                :key="item.id"
                class="timeline-item"
                :class="`is-${resultTone(item.processResult)}`"
              >
                <div class="timeline-node">
                  <el-icon>
                    <component :is="resultIcon(item.processResult)" />
                  </el-icon>
                </div>

                <div class="timeline-body">
                  <div class="timeline-head">
                    <span class="timeline-title">
                      {{ stageLabel(item.processStage) }} · {{ resultLabel(item.processResult) }}
                    </span>
                    <span class="timeline-time">{{ formatDateTime(item.processedAt) }}</span>
                  </div>

                  <blockquote v-if="item.opinion" class="timeline-opinion">
                    {{ item.opinion }}
                  </blockquote>
                  <p v-else class="timeline-none">暂无处理意见</p>
                </div>
              </li>
            </ol>

            <p v-else class="timeline-empty">暂无审批记录</p>
          </div>

          <div v-if="progress.stay" class="block stay-block">
            <p class="block-eyebrow">STAY · 关联入住</p>
            <p class="stay-title">{{ roomTitle(progress.stay) }}</p>
            <p class="stay-line">入住时间：{{ formatDateTime(progress.stay.actualCheckinAt) }}</p>
            <p class="stay-line">入住状态：{{ labelOf(stayStatusMap, progress.stay.stayStatus) }}</p>
          </div>
        </template>

        <div v-else-if="!progressLoading" class="empty-block is-drawer">
          <div class="empty-icon">
            <el-icon><Tickets /></el-icon>
          </div>
          <p class="empty-title">暂时无法获取申请进度</p>
          <p class="empty-desc">请关闭抽屉后重新打开，或稍后再试。</p>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, onBeforeUnmount, reactive, ref } from 'vue'
import {
  CircleCheck,
  CircleCheckFilled,
  CircleClose,
  Clock,
  Refresh,
  Search,
  Tickets
} from '@element-plus/icons-vue'
import RoomThumb from '@/components/RoomThumb.vue'
import { pageApplications, applicationProgress } from '@/api'
import {
  applicationStatusMap,
  applicationTypeMap,
  stayStatusMap,
  labelOf,
  tagTypeOf
} from '@/utils/dict'
import { formatDateTime } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const total = ref(0)

const query = reactive({
  applicationType: '',
  applicationStatus: '',
  pageNum: 1,
  pageSize: 10
})

const drawerVisible = ref(false)
const progressLoading = ref(false)
const progress = ref(null)

const approvals = computed(() =>
  Array.isArray(progress.value?.approvals) ? progress.value.approvals : []
)

/** 请求序号：避免较早发出的详情请求覆盖用户当前打开的申请。 */
let progressRequestId = 0
let listRequestId = 0

function roomTitle(row) {
  return `${row?.buildingName || '公寓'} · ${row?.roomNumber || '-'}`
}

async function load() {
  const requestId = ++listRequestId
  loading.value = true

  try {
    const params = {
      pageNum: query.pageNum,
      pageSize: query.pageSize
    }

    if (query.applicationType) {
      params.applicationType = query.applicationType
    }

    if (query.applicationStatus) {
      params.applicationStatus = query.applicationStatus
    }

    const result = await pageApplications(params)

    if (requestId !== listRequestId) return

    list.value = Array.isArray(result?.list) ? result.list : []
    total.value = Number(result?.total || 0)
  } catch (e) {
    if (requestId !== listRequestId) return
    list.value = []
    total.value = 0
  } finally {
    if (requestId === listRequestId) {
      loading.value = false
    }
  }
}

function handleSearch() {
  query.pageNum = 1
  load()
}

function handleReset() {
  query.applicationType = ''
  query.applicationStatus = ''
  query.pageNum = 1
  load()
}

function handlePageSizeChange() {
  query.pageNum = 1
  load()
}

async function openProgress(row) {
  const requestId = ++progressRequestId

  drawerVisible.value = true
  progressLoading.value = true
  progress.value = null

  try {
    const result = await applicationProgress(row.id)

    if (requestId !== progressRequestId) return

    progress.value = result || null
  } catch (e) {
    if (requestId !== progressRequestId) return
    progress.value = null
  } finally {
    if (requestId === progressRequestId) {
      progressLoading.value = false
    }
  }
}

function stageLabel(stage) {
  if (stage === 'REVIEW') return '审核'
  if (stage === 'COMPLETE') return '办结'
  return stage || '业务处理'
}

function resultLabel(result) {
  const map = {
    APPROVED: '通过',
    REJECTED: '驳回',
    COMPLETED: '已办结'
  }
  return map[result] || result || '处理中'
}

/** 时间线节点状态色：与审批结果一一对应 */
function resultTone(result) {
  if (result === 'REJECTED') return 'rejected'
  if (result === 'APPROVED') return 'approved'
  if (result === 'COMPLETED') return 'completed'
  return 'pending'
}

function resultIcon(result) {
  if (result === 'REJECTED') return CircleClose
  if (result === 'APPROVED') return CircleCheck
  if (result === 'COMPLETED') return CircleCheckFilled
  return Clock
}

onMounted(load)

onBeforeUnmount(() => {
  // 使组件销毁前尚未返回的请求失效。
  listRequestId += 1
  progressRequestId += 1
})
</script>

<style scoped>
.app-page {
  --warm: #e07c35;
  --warm-soft: #fdf3e9;
  --ink: #20262f;
  --ink-soft: #6f7b8c;
}

/* 筛选区 */
.filter-panel {
  margin-bottom: 16px;
}

.filter-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.filter-row .spacer {
  flex: 1;
}

.filter-count {
  color: var(--ink-soft);
  font-size: 13px;
  white-space: nowrap;
}

.filter-count b {
  margin: 0 2px;
  color: var(--warm);
  font-size: 16px;
}

/* 申请卡片列表 */
.app-body {
  min-height: 140px;
}

.app-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.app-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 12px 16px 12px 12px;
  border: 1px solid rgba(31, 45, 61, 0.07);
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 4px 16px rgba(28, 42, 68, 0.045);
  transition: border-color 0.22s ease, box-shadow 0.22s ease, transform 0.22s ease;
}

.app-card:hover {
  transform: translateY(-2px);
  border-color: rgba(224, 124, 53, 0.22);
  box-shadow: 0 12px 26px rgba(28, 42, 68, 0.1);
}

.app-cover {
  flex: 0 0 128px;
  width: 128px;
  border-radius: 12px;
}

.app-main {
  min-width: 0;
  flex: 1;
}

.app-top {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.app-room {
  overflow: hidden;
  color: var(--ink);
  font-size: 15.5px;
  font-weight: 650;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.type-chip {
  padding: 3px 9px;
  border-radius: 6px;
  font-size: 11.5px;
  font-weight: 600;
  line-height: 1.6;
}

.type-chip.is-primary {
  background: #fdf1e5;
  color: #c1662a;
}

.type-chip.is-warning {
  background: var(--warm-soft);
  color: #b8692c;
}

.type-chip.is-success {
  background: #eaf7ef;
  color: #2f8f5b;
}

.type-chip.is-danger {
  background: #fdeeee;
  color: #c0504d;
}

.type-chip.is-info {
  background: #f1f4f9;
  color: #6b7a90;
}

.status-chip {
  padding: 3px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
  line-height: 1.6;
}

.status-chip.is-warning {
  background: var(--warm-soft);
  color: #b8692c;
  box-shadow: inset 0 0 0 1px rgba(224, 124, 53, 0.22);
}

.status-chip.is-success {
  background: #eaf7ef;
  color: #2f8f5b;
  box-shadow: inset 0 0 0 1px rgba(67, 179, 121, 0.22);
}

.status-chip.is-danger {
  background: #fdeeee;
  color: #c0504d;
  box-shadow: inset 0 0 0 1px rgba(192, 80, 77, 0.2);
}

.status-chip.is-info {
  background: #f1f4f9;
  color: #6b7a90;
  box-shadow: inset 0 0 0 1px rgba(107, 122, 144, 0.16);
}

.status-chip.is-primary {
  background: #fdf1e5;
  color: #c1662a;
  box-shadow: inset 0 0 0 1px rgba(193, 102, 42, 0.18);
}

.app-remark {
  display: -webkit-box;
  overflow: hidden;
  margin: 8px 0 0;
  color: #5d6878;
  font-size: 13px;
  line-height: 1.7;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.app-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-top: 6px;
  color: #9aa4b3;
  font-size: 12px;
}

.meta-dot {
  width: 3px;
  height: 3px;
  border-radius: 50%;
  background: #c3cad6;
}

.app-side {
  flex-shrink: 0;
}

/* 进度抽屉 */
.progress-body {
  min-height: 180px;
}

.progress-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px;
  border: 1px solid rgba(31, 45, 61, 0.07);
  border-radius: 14px;
  background: linear-gradient(180deg, #fff, #fcfbf9);
}

.progress-cover {
  flex: 0 0 104px;
  width: 104px;
}

.progress-info {
  min-width: 0;
  flex: 1;
}

.progress-room {
  overflow: hidden;
  margin: 0 0 4px;
  color: var(--ink);
  font-size: 16px;
  font-weight: 650;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.progress-no {
  margin: 0 0 8px;
  color: var(--ink-soft);
  font-size: 12px;
}

.block {
  margin-top: 20px;
}

.block-eyebrow {
  margin: 0 0 12px;
  color: #a3acba;
  font-size: 11px;
  letter-spacing: 1.4px;
}

.timeline {
  margin: 0;
  padding: 0;
  list-style: none;
}

.timeline-item {
  position: relative;
  display: flex;
  gap: 12px;
  padding-bottom: 16px;
}

.timeline-item:last-child {
  padding-bottom: 0;
}

.timeline-item:last-child::before {
  display: none;
}

/* 节点之间的纵向连线，铺满当前节点到下一节点之间的留白 */
.timeline-item::before {
  position: absolute;
  top: 30px;
  bottom: 0;
  left: 13px;
  width: 2px;
  background: rgba(31, 45, 61, 0.09);
  content: '';
}

.timeline-node {
  position: relative;
  display: grid;
  flex-shrink: 0;
  width: 28px;
  height: 28px;
  place-items: center;
  border-radius: 50%;
  font-size: 15px;
}

.timeline-item.is-approved .timeline-node {
  background: #eaf7ef;
  color: #2f8f5b;
}

.timeline-item.is-rejected .timeline-node {
  background: #fdeeee;
  color: #c0504d;
}

.timeline-item.is-completed .timeline-node {
  background: #fdf1e5;
  color: #c1662a;
}

.timeline-item.is-pending .timeline-node {
  background: #f1f4f9;
  color: #8b96a6;
}

.timeline-body {
  min-width: 0;
  flex: 1;
  padding-top: 3px;
}

.timeline-head {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 8px;
}

.timeline-title {
  color: var(--ink);
  font-size: 14px;
  font-weight: 600;
}

.timeline-time {
  color: #9aa4b3;
  font-size: 12px;
}

.timeline-opinion {
  margin: 8px 0 0;
  padding: 9px 12px;
  border-left: 3px solid rgba(224, 124, 53, 0.4);
  border-radius: 0 8px 8px 0;
  background: #fbf8f4;
  color: #5d6878;
  font-size: 13px;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
}

.timeline-none {
  margin: 8px 0 0;
  color: #a3acba;
  font-size: 12.5px;
}

.timeline-empty {
  margin: 0;
  padding: 20px 0;
  color: #9aa4b3;
  font-size: 13px;
  text-align: center;
}

.stay-block {
  padding: 14px 16px;
  border: 1px dashed rgba(31, 45, 61, 0.12);
  border-radius: 12px;
  background: #fcfcfd;
}

.stay-block .block-eyebrow {
  margin-bottom: 8px;
}

.stay-title {
  margin: 0 0 6px;
  color: var(--ink);
  font-size: 14.5px;
  font-weight: 600;
}

.stay-line {
  margin: 2px 0;
  color: var(--ink-soft);
  font-size: 12.5px;
  line-height: 1.6;
}

/* 空状态 */
.empty-block {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 56px 16px;
  text-align: center;
}

.empty-block.is-drawer {
  padding: 40px 12px;
}

.empty-icon {
  display: grid;
  width: 56px;
  height: 56px;
  place-items: center;
  border-radius: 18px;
  background: var(--warm-soft);
  color: var(--warm);
  font-size: 24px;
}

.empty-title {
  margin: 4px 0 0;
  color: var(--ink);
  font-size: 15px;
  font-weight: 600;
}

.empty-desc {
  margin: 0;
  color: var(--ink-soft);
  font-size: 13px;
  line-height: 1.6;
}

@media (max-width: 760px) {
  .filter-row .spacer {
    display: none;
  }

  .app-card {
    align-items: flex-start;
    flex-wrap: wrap;
  }

  .app-cover {
    flex-basis: 92px;
    width: 92px;
  }

  .app-side {
    width: 100%;
  }

  .app-side :deep(.el-button) {
    width: 100%;
  }

  .pager {
    overflow-x: auto;
  }
}
</style>
