<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">{{ pageTitle }}</h2>
        <p class="page-desc">{{ pageDesc }}</p>
      </div>
    </div>

    <div class="panel">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="业主姓名 / 房间号"
          clearable
          style="width: 220px"
          @keyup.enter="search"
          @clear="search"
        />
        <el-select v-model="query.applicationStatus" placeholder="申请状态" clearable style="width: 140px" @change="search">
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-select
          v-if="!fixedType"
          v-model="query.applicationType"
          placeholder="申请类型"
          clearable
          style="width: 140px"
          @change="search"
        >
          <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="RefreshLeft" @click="reset">重置</el-button>
        <div class="spacer"></div>
        <span class="muted">共 {{ total }} 条申请</span>
      </div>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column label="申请编号" prop="id" width="92" />
        <el-table-column label="业主" min-width="120">
          <template #default="{ row }">{{ row.ownerName || '-' }}</template>
        </el-table-column>
        <el-table-column label="房源" min-width="150">
          <template #default="{ row }">
            <div class="cell-main">{{ row.buildingName }} · {{ row.roomNumber }}</div>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="110">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(applicationTypeMap, row.applicationType)" effect="plain" size="small">
              {{ labelOf(applicationTypeMap, row.applicationType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="130">
          <template #default="{ row }">
            <!-- 审批通过但尚未进入下一步时，直接提示待办动作，避免误以为流程已结束 -->
            <el-tag
              v-if="row.applicationStatus === 'APPROVED' && row.applicationType === 'CHECK_IN'"
              type="warning"
              effect="light"
              size="small"
            >
              待确认入住
            </el-tag>
            <el-tag
              v-else-if="row.applicationStatus === 'APPROVED' && row.applicationType === 'CHECK_OUT'"
              type="warning"
              effect="light"
              size="small"
            >
              待办结退房
            </el-tag>
            <el-tag v-else :type="tagTypeOf(applicationStatusMap, row.applicationStatus)" effect="light" size="small">
              {{ labelOf(applicationStatusMap, row.applicationStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="备注" min-width="160">
          <template #default="{ row }">
            <span class="muted">{{ row.remark || '无' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="提交时间" width="170" prop="submittedAt" />
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.applicationStatus === 'SUBMITTED'" link type="primary" @click="openReview(row)">
              审批
            </el-button>
            <el-button
              v-else-if="row.applicationStatus === 'APPROVED' && row.applicationType === 'CHECK_IN'"
              link
              type="success"
              @click="openConfirm(row)"
            >
              确认入住
            </el-button>
            <el-button
              v-else-if="row.applicationStatus === 'APPROVED' && row.applicationType === 'CHECK_OUT'"
              link
              type="warning"
              @click="openComplete(row)"
            >
              办结退房
            </el-button>
            <el-button link type="primary" @click="openProgress(row)">进度</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无申请记录" />
        </template>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          background
          @current-change="load"
          @size-change="search"
        />
      </div>
    </div>

    <!-- 审批 -->
    <el-dialog v-model="reviewVisible" title="审批申请" width="460px">
      <div class="dialog-target">
        <span class="target-main">{{ current.ownerName }} · {{ current.buildingName }} {{ current.roomNumber }}</span>
        <span class="muted">{{ labelOf(applicationTypeMap, current.applicationType) }} · 编号 {{ current.id }}</span>
      </div>
      <el-form label-width="82px">
        <el-form-item label="审批结果">
          <el-radio-group v-model="reviewForm.approved">
            <el-radio :value="true">通过</el-radio>
            <el-radio :value="false">驳回</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="处理意见">
          <el-input
            v-model="reviewForm.opinion"
            type="textarea"
            :rows="3"
            maxlength="120"
            show-word-limit
            placeholder="审批意见会展示给业主"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitReview">提交审批</el-button>
      </template>
    </el-dialog>

    <!-- 确认入住 / 办结退房 -->
    <el-dialog v-model="actionVisible" :title="actionTitle" width="460px">
      <div class="dialog-target">
        <span class="target-main">{{ current.ownerName }} · {{ current.buildingName }} {{ current.roomNumber }}</span>
        <span class="muted">申请编号 {{ current.id }}</span>
      </div>
      <el-alert
        :title="actionAlert"
        :type="current.applicationType === 'CHECK_IN' ? 'success' : 'warning'"
        :closable="false"
        show-icon
        style="margin-bottom: 16px"
      />
      <el-form label-width="82px">
        <el-form-item label="办理意见">
          <el-input v-model="actionForm.opinion" type="textarea" :rows="3" maxlength="120" placeholder="可填写办理说明" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="actionVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitAction">{{ actionTitle }}</el-button>
      </template>
    </el-dialog>

    <!-- 进度 -->
    <el-drawer v-model="progressVisible" title="申请进度" size="440px">
      <div v-loading="progressLoading">
        <template v-if="progress">
          <div class="progress-head">
            <div class="progress-title">
              {{ progress.application.ownerName }} · {{ progress.application.buildingName }}
              {{ progress.application.roomNumber }}
            </div>
            <div class="progress-tags">
              <el-tag :type="tagTypeOf(applicationTypeMap, progress.application.applicationType)" effect="plain" size="small">
                {{ labelOf(applicationTypeMap, progress.application.applicationType) }}
              </el-tag>
              <el-tag :type="tagTypeOf(applicationStatusMap, progress.application.applicationStatus)" effect="light" size="small">
                {{ labelOf(applicationStatusMap, progress.application.applicationStatus) }}
              </el-tag>
            </div>
          </div>

          <el-descriptions :column="1" size="small" border class="progress-desc">
            <el-descriptions-item label="提交时间">{{ progress.application.submittedAt || '-' }}</el-descriptions-item>
            <el-descriptions-item label="最近更新">{{ progress.application.updatedAt || '-' }}</el-descriptions-item>
            <el-descriptions-item label="申请备注">{{ progress.application.remark || '无' }}</el-descriptions-item>
          </el-descriptions>

          <div v-if="progress.stay" class="section-title">入住信息</div>
          <el-descriptions v-if="progress.stay" :column="1" size="small" border>
            <el-descriptions-item label="入住状态">
              {{ labelOf(stayStatusMap, progress.stay.stayStatus) }}
            </el-descriptions-item>
            <el-descriptions-item label="入住时间">{{ progress.stay.actualCheckinAt || '-' }}</el-descriptions-item>
            <el-descriptions-item label="退房时间">{{ progress.stay.actualCheckoutAt || '未退房' }}</el-descriptions-item>
            <el-descriptions-item label="入住凭证">
              <span>{{ labelOf(voucherStatusMap, progress.stay.voucherStatus) }}</span>
              <span v-if="progress.stay.voucherCode" class="voucher-code">{{ progress.stay.voucherCode }}</span>
            </el-descriptions-item>
          </el-descriptions>

          <div class="section-title">处理记录</div>
          <el-timeline v-if="progress.approvals && progress.approvals.length">
            <el-timeline-item
              v-for="item in progress.approvals"
              :key="item.id"
              :timestamp="item.processedAt"
              :type="item.processResult === 'REJECTED' ? 'danger' : 'success'"
            >
              <div class="timeline-title">
                {{ item.processStage === 'REVIEW' ? '审核' : '办结' }} ·
                {{ item.processResult === 'REJECTED' ? '驳回' : item.processStage === 'REVIEW' ? '通过' : '完成' }}
              </div>
              <div class="muted">{{ item.opinion || '无处理意见' }}</div>
            </el-timeline-item>
          </el-timeline>
          <el-empty v-else description="暂无处理记录" :image-size="70" />
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Search, RefreshLeft } from '@element-plus/icons-vue'
import {
  pageApplications,
  applicationProgress,
  reviewApplication,
  confirmCheckIn,
  completeCheckOut
} from '@/api'
import {
  applicationStatusMap,
  applicationTypeMap,
  stayStatusMap,
  voucherStatusMap,
  labelOf,
  tagTypeOf,
  optionsOf
} from '@/utils/dict'

const statusOptions = optionsOf(applicationStatusMap)
const typeOptions = optionsOf(applicationTypeMap)

const route = useRoute()
// 入住办理与退房办理共用本页面，路由 meta.fixedType 决定只展示哪种申请
const fixedType = computed(() => route.meta.fixedType || '')
const pageTitle = computed(() => {
  if (fixedType.value === 'CHECK_IN') {
    return '入住办理'
  }
  if (fixedType.value === 'CHECK_OUT') {
    return '退房办理'
  }
  return '入住与退房办理'
})
const pageDesc = computed(() => {
  if (fixedType.value === 'CHECK_IN') {
    return '审核业主入住申请，通过后确认入住并生成入住凭证与待配置门禁'
  }
  if (fixedType.value === 'CHECK_OUT') {
    return '审核业主退房申请，通过后办结退房并释放房间、撤销门禁授权'
  }
  return '先审核申请，入住申请通过后再确认入住；退房申请通过后办结退房'
})

const loading = ref(false)
const submitting = ref(false)
const list = ref([])
const total = ref(0)

const query = reactive({
  keyword: '',
  applicationStatus: '',
  applicationType: '',
  pageNum: 1,
  pageSize: 10
})

const current = ref({})
const reviewVisible = ref(false)
const actionVisible = ref(false)
const reviewForm = reactive({ approved: true, opinion: '' })
const actionForm = reactive({ opinion: '' })

const actionTitle = computed(() => (current.value.applicationType === 'CHECK_IN' ? '确认入住' : '办结退房'))
const actionAlert = computed(() =>
  current.value.applicationType === 'CHECK_IN'
    ? '确认后将生成正式入住记录、占用房间，并签发入住凭证与待配置门禁记录。'
    : '办结后将关闭入住记录、释放房间、撤销门禁授权并作废入住凭证。'
)

const progressVisible = ref(false)
const progressLoading = ref(false)
const progress = ref(null)

async function load() {
  loading.value = true
  try {
    const params = { ...query }
    if (fixedType.value) {
      params.applicationType = fixedType.value
    }
    if (!params.applicationStatus) {
      delete params.applicationStatus
    }
    if (!params.applicationType) {
      delete params.applicationType
    }
    const data = await pageApplications(params)
    list.value = data.list || []
    total.value = data.total || 0
  } catch (e) {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}

function search() {
  query.pageNum = 1
  load()
}

function reset() {
  query.keyword = ''
  query.applicationStatus = ''
  query.applicationType = ''
  search()
}

function openReview(row) {
  current.value = row
  reviewForm.approved = true
  reviewForm.opinion = ''
  reviewVisible.value = true
}

async function submitReview() {
  submitting.value = true
  try {
    await reviewApplication(current.value.id, { ...reviewForm })
    ElMessage.success('审批完成')
    reviewVisible.value = false
    load()
  } catch (e) {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

function openConfirm(row) {
  current.value = row
  actionForm.opinion = ''
  actionVisible.value = true
}

function openComplete(row) {
  current.value = row
  actionForm.opinion = ''
  actionVisible.value = true
}

async function submitAction() {
  submitting.value = true
  try {
    const payload = { opinion: actionForm.opinion }
    if (current.value.applicationType === 'CHECK_IN') {
      await confirmCheckIn(current.value.id, payload)
      ElMessage.success('已确认入住')
    } else {
      await completeCheckOut(current.value.id, payload)
      ElMessage.success('已办结退房')
    }
    actionVisible.value = false
    load()
  } catch (e) {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

async function openProgress(row) {
  progressVisible.value = true
  progressLoading.value = true
  progress.value = null
  try {
    progress.value = await applicationProgress(row.id)
  } catch (e) {
    // 拦截器已提示
  } finally {
    progressLoading.value = false
  }
}

// 入住与退房之间切换时复用同一组件，需按新的申请类型重新查询
watch(fixedType, () => {
  query.pageNum = 1
  load()
})

onMounted(load)
</script>

<style scoped>
.dialog-target {
  display: flex;
  flex-direction: column;
  gap: 4px;
  background: #f7f9fe;
  border-radius: 8px;
  padding: 12px 14px;
  margin-bottom: 16px;
}

.target-main {
  font-weight: 600;
}

.progress-head {
  margin-bottom: 14px;
}

.progress-title {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 8px;
}

.progress-tags {
  display: flex;
  gap: 8px;
}

.progress-desc {
  margin-bottom: 18px;
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  margin: 18px 0 10px;
}

.voucher-code {
  margin-left: 10px;
  font-family: Consolas, monospace;
  color: var(--brand);
}

.timeline-title {
  font-size: 13px;
  font-weight: 600;
  margin-bottom: 2px;
}
</style>
