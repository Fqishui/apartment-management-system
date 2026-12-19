<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">我的申请</h2>
        <p class="page-desc">查询入住与退房申请的处理状态，并查看完整审批进度。</p>
      </div>
      <el-button :icon="Refresh" @click="load">刷新</el-button>
    </div>

    <div class="panel">
      <div class="toolbar">
        <el-select v-model="query.applicationType" placeholder="申请类型" clearable style="width: 140px">
          <el-option label="入住申请" value="CHECK_IN" />
          <el-option label="退房申请" value="CHECK_OUT" />
        </el-select>
        <el-select v-model="query.applicationStatus" placeholder="申请状态" clearable style="width: 140px">
          <el-option label="待审批" value="SUBMITTED" />
          <el-option label="已通过" value="APPROVED" />
          <el-option label="已驳回" value="REJECTED" />
          <el-option label="已办结" value="COMPLETED" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" stripe empty-text="暂无申请记录">
        <el-table-column label="申请编号" width="110">
          <template #default="{ row }">#{{ row.id }}</template>
        </el-table-column>
        <el-table-column label="类型" width="120">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(applicationTypeMap, row.applicationType)" effect="light" size="small">
              {{ labelOf(applicationTypeMap, row.applicationType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="房源" min-width="150">
          <template #default="{ row }">{{ row.buildingName }} · {{ row.roomNumber }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(applicationStatusMap, row.applicationStatus)" effect="light" size="small">
              {{ labelOf(applicationStatusMap, row.applicationStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="申请说明" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">{{ row.remark || '-' }}</template>
        </el-table-column>
        <el-table-column label="提交时间" width="170">
          <template #default="{ row }">{{ formatDateTime(row.submittedAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openProgress(row)">查看进度</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @size-change="load"
          @current-change="load"
        />
      </div>
    </div>

    <el-drawer v-model="drawerVisible" title="申请进度" size="480px">
      <div v-loading="progressLoading">
        <div v-if="progress" class="progress-head">
          <div class="cell-main">
            {{ labelOf(applicationTypeMap, progress.application.applicationType) }} #{{ progress.application.id }}
          </div>
          <div class="cell-sub">
            {{ progress.application.buildingName }} · {{ progress.application.roomNumber }}
          </div>
          <el-tag
            :type="tagTypeOf(applicationStatusMap, progress.application.applicationStatus)"
            effect="light"
            size="small"
            class="head-tag"
          >
            {{ labelOf(applicationStatusMap, progress.application.applicationStatus) }}
          </el-tag>
        </div>

        <el-timeline v-if="progress && progress.approvals && progress.approvals.length > 0" class="timeline">
          <el-timeline-item
            v-for="item in progress.approvals"
            :key="item.id"
            :timestamp="formatDateTime(item.processedAt)"
            :type="timelineType(item.processResult)"
            placement="top"
          >
            <div class="timeline-title">
              {{ stageLabel(item.processStage) }} · {{ resultLabel(item.processResult) }}
            </div>
            <div class="timeline-opinion">{{ item.opinion || '无处理意见' }}</div>
          </el-timeline-item>
        </el-timeline>
        <el-empty v-else description="暂无审批记录" :image-size="70" />

        <div v-if="progress && progress.stay" class="stay-block">
          <div class="block-title">关联入住</div>
          <div class="cell-main">{{ progress.stay.buildingName }} · {{ progress.stay.roomNumber }}</div>
          <div class="cell-sub">
            入住时间：{{ formatDateTime(progress.stay.actualCheckinAt) }}
          </div>
          <div class="cell-sub">
            入住状态：{{ labelOf(stayStatusMap, progress.stay.stayStatus) }}
          </div>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Refresh, Search } from '@element-plus/icons-vue'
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

async function load() {
  loading.value = true
  try {
    const params = { pageNum: query.pageNum, pageSize: query.pageSize }
    if (query.applicationType) {
      params.applicationType = query.applicationType
    }
    if (query.applicationStatus) {
      params.applicationStatus = query.applicationStatus
    }
    const result = await pageApplications(params)
    list.value = result.list || []
    total.value = result.total || 0
  } catch (e) {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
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

async function openProgress(row) {
  drawerVisible.value = true
  progressLoading.value = true
  progress.value = null
  try {
    progress.value = await applicationProgress(row.id)
  } catch (e) {
    progress.value = null
  } finally {
    progressLoading.value = false
  }
}

function stageLabel(stage) {
  if (stage === 'REVIEW') {
    return '审核'
  }
  if (stage === 'COMPLETE') {
    return '办结'
  }
  return stage
}

function resultLabel(result) {
  const map = {
    APPROVED: '通过',
    REJECTED: '驳回',
    COMPLETED: '已办结'
  }
  return map[result] || result
}

function timelineType(result) {
  if (result === 'REJECTED') {
    return 'danger'
  }
  if (result === 'APPROVED' || result === 'COMPLETED') {
    return 'success'
  }
  return 'primary'
}

onMounted(load)
</script>

<style scoped>
.progress-head {
  padding: 14px 16px;
  border-radius: 10px;
  background: #f7f9fd;
  margin-bottom: 18px;
}

.head-tag {
  margin-top: 10px;
}

.timeline {
  padding-left: 4px;
}

.timeline-title {
  font-size: 14px;
  font-weight: 600;
}

.timeline-opinion {
  margin-top: 4px;
  font-size: 13px;
  color: var(--text-sub);
  line-height: 1.7;
}

.stay-block {
  margin-top: 18px;
  padding: 14px 16px;
  border: 1px solid #e6ecf7;
  border-radius: 10px;
}

.block-title {
  font-size: 13px;
  color: var(--text-sub);
  margin-bottom: 8px;
}
</style>
