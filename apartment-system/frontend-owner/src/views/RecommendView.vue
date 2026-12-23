<template>
  <div class="page rec-page" :class="{ embedded }">
    <div v-if="!embedded" class="page-head">
      <div>
        <h2 class="page-title">智能推荐</h2>
        <p class="page-desc">
          按户型、面积、楼宇与房源描述四项偏好计算匹配度，在空置房源中为你排序推荐。
        </p>
      </div>
    </div>

    <el-alert
      v-if="auth.auditStatus !== 'APPROVED'"
      class="audit-alert"
      type="warning"
      :closable="false"
      show-icon
      title="账号尚未通过审核"
      description="推荐结果可以正常查看，审核通过后才能提交入住申请。"
    />

    <section class="panel filter-panel">
      <div class="filter-main">
        <div class="field">
          <span class="field-label">期望户型</span>
          <el-select v-model="form.layout" placeholder="不限" clearable class="field-control">
            <el-option
              v-for="item in options.layouts"
              :key="item"
              :label="item"
              :value="item"
            />
          </el-select>
        </div>

        <div class="field field-wide">
          <span class="field-label">期望面积</span>
          <div class="area-range">
            <el-input-number
              v-model="form.minArea"
              :min="0"
              :max="500"
              :controls="false"
              placeholder="最小"
            />
            <span class="range-sep">~</span>
            <el-input-number
              v-model="form.maxArea"
              :min="0"
              :max="500"
              :controls="false"
              placeholder="最大"
            />
            <span class="range-unit">㎡</span>
          </div>
        </div>

        <div class="field">
          <span class="field-label">偏好楼宇</span>
          <el-select v-model="form.buildingId" placeholder="不限" clearable class="field-control">
            <el-option
              v-for="item in options.buildings"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            />
          </el-select>
        </div>

        <div class="filter-actions">
          <el-button
            type="primary"
            :icon="MagicStick"
            :loading="loading"
            @click="handleRecommend"
          >
            开始推荐
          </el-button>
          <el-button :disabled="loading" @click="handleReset">重置</el-button>
          <el-button link type="primary" class="more-toggle" @click="moreOpen = !moreOpen">
            {{ moreOpen ? '收起更多' : '更多条件' }}
            <el-icon class="more-icon" :class="{ open: moreOpen }"><ArrowDown /></el-icon>
          </el-button>
        </div>
      </div>

      <div v-show="moreOpen" class="filter-more">
        <div class="more-row">
          <span class="field-label">房源特征</span>
          <el-checkbox-group v-model="form.keywords">
            <el-checkbox-button
              v-for="item in options.features"
              :key="item.code"
              :value="item.code"
            >
              {{ item.label }}
            </el-checkbox-button>
          </el-checkbox-group>
        </div>

        <div class="more-row">
          <span class="field-label">返回条数</span>
          <el-select v-model="form.topN" class="topn-select">
            <el-option label="前 5 条" :value="5" />
            <el-option label="前 10 条" :value="10" />
            <el-option label="前 20 条" :value="20" />
          </el-select>
          <span class="muted">至少设置一项条件；未设置的维度不参与加权计算。</span>
        </div>
      </div>
    </section>

    <section class="panel result-panel">
      <div class="result-head">
        <div class="result-heading">
          <span class="panel-title">推荐结果</span>
          <span v-if="result" class="muted">
            已评估 {{ result.candidateCount ?? 0 }} 间空置房源，
            按匹配度返回 {{ result.total ?? result.recommendations?.length ?? 0 }} 间
          </span>
        </div>

        <el-button
          v-if="searched"
          :icon="Refresh"
          size="small"
          :loading="loading"
          @click="handleRecommend"
        >
          重新计算
        </el-button>
      </div>

      <div v-if="loading" class="room-grid">
        <RoomSkeleton v-for="item in 6" :key="item" />
      </div>

      <div
        v-else-if="!result || !Array.isArray(result.recommendations) || !result.recommendations.length"
        class="empty-block"
      >
        <div class="empty-icon">
          <el-icon><MagicStick /></el-icon>
        </div>
        <p class="empty-title">
          {{ searched ? '当前条件下没有可推荐的空置房源' : '还没有推荐结果' }}
        </p>
        <p class="empty-desc">
          {{ searched
            ? '可以放宽面积区间，或者不再限定楼宇，再重新计算一次。'
            : '设置户型、面积或楼宇等偏好后点击「开始推荐」，这里会显示匹配度排序结果。' }}
        </p>
        <div v-if="searched" class="empty-actions">
          <el-button type="primary" @click="relaxArea">放宽面积区间</el-button>
          <el-button @click="relaxBuilding">不限楼宇</el-button>
          <el-button @click="handleReset">重置条件</el-button>
        </div>
      </div>

      <div v-else class="room-grid">
        <RoomCard
          v-for="(item, index) in result.recommendations"
          :key="item.roomId"
          :room="item"
          :rank="index + 1"
          :match="matchOf(item)"
        >
          <template #footer>
            <el-tag :type="levelTagType(item.matchLevel)" effect="light" size="small">
              {{ item.matchLevelLabel || '匹配结果' }}
            </el-tag>

            <el-tooltip
              :disabled="auth.auditStatus === 'APPROVED'"
              content="账号审核通过后才能提交入住申请"
              placement="top"
            >
              <span class="apply-wrap">
                <el-button
                  type="primary"
                  size="small"
                  :disabled="auth.auditStatus !== 'APPROVED'"
                  @click="openApply(item)"
                >
                  申请入住
                </el-button>
              </span>
            </el-tooltip>
          </template>
        </RoomCard>
      </div>
    </section>

    <el-dialog v-model="applyVisible" title="提交入住申请" width="480px">
      <div class="apply-room">
        <div class="cell-main">
          {{ currentRoom?.buildingName || '公寓' }} · {{ currentRoom?.roomNumber || '-' }}
        </div>
        <div class="cell-sub">
          {{ currentRoom?.layoutDesc || '户型信息待完善' }}
        </div>
      </div>

      <el-form label-position="top">
        <el-form-item label="申请说明">
          <el-input
            v-model="applyRemark"
            type="textarea"
            :rows="3"
            maxlength="255"
            show-word-limit
            placeholder="可填写入住人数、预计入住时间等信息（选填）"
          />
        </el-form-item>
      </el-form>

      <div class="dialog-tip">
        推荐结果不预留房源，提交后仍需物业审批；审批通过并确认入住后生成入住记录与凭证。
      </div>

      <template #footer>
        <el-button @click="applyVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitApply">
          提交申请
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, onBeforeUnmount, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'

// embedded：作为房源中心的一个视图嵌入时，去掉自身页头与页面留白
defineProps({
  embedded: { type: Boolean, default: false }
})
import { ElMessage } from 'element-plus'
import { ArrowDown, MagicStick, Refresh } from '@element-plus/icons-vue'
import RoomCard from '@/components/RoomCard.vue'
import RoomSkeleton from '@/components/RoomSkeleton.vue'
import {
  recommendationOptions,
  recommendRooms,
  submitCheckIn,
  getProfile
} from '@/api'
import { useAuthStore } from '@/store/auth'
import { newRequestKey } from '@/utils/download'
import { hitTagsOf } from '@/utils/roomDisplay'

const router = useRouter()
const auth = useAuthStore()

// 四维权重与后端 RecommendationWeight 保持一致，仅用于展示。
const DIMENSIONS = [
  { key: 'layoutScore', label: '户型' },
  { key: 'areaScore', label: '面积' },
  { key: 'buildingScore', label: '楼宇' },
  { key: 'descriptionScore', label: '描述' }
]

const options = reactive({
  layouts: [],
  features: [],
  buildings: []
})

const form = reactive({
  layout: '',
  minArea: null,
  maxArea: null,
  buildingId: '',
  keywords: [],
  topN: 10
})

const result = ref(null)
const loading = ref(false)
const searched = ref(false)
const moreOpen = ref(false)

const applyVisible = ref(false)
const applyRemark = ref('')
const submitting = ref(false)
const currentRoom = ref(null)

let recommendRequestId = 0

function dimsOf(item) {
  const details = item?.scoreDetails || {}

  return DIMENSIONS
    .filter(dim => details[dim.key] !== null && details[dim.key] !== undefined)
    .map(dim => ({
      label: dim.label,
      score: Number(details[dim.key]).toFixed(0)
    }))
}

/** 组装卡片需要的匹配度展示信息 */
function matchOf(item) {
  return {
    score: item?.score,
    level: item?.matchLevel,
    hitTags: hitTagsOf(item?.scoreDetails, item?.matchLevel),
    reasons: Array.isArray(item?.reasons) ? item.reasons.slice(0, 2) : [],
    dims: dimsOf(item)
  }
}

function levelTagType(level) {
  if (level === 'HIGH') return 'success'
  if (level === 'MEDIUM') return 'warning'
  return 'info'
}

async function loadOptions() {
  try {
    const data = await recommendationOptions()

    options.layouts = Array.isArray(data?.layouts) ? data.layouts : []
    options.features = Array.isArray(data?.features) ? data.features : []
    options.buildings = Array.isArray(data?.buildings) ? data.buildings : []
  } catch (e) {
    options.layouts = []
    options.features = []
    options.buildings = []
  }
}

/** 刷新账号审核状态，避免登录后物业刚通过审核仍显示旧状态。 */
async function refreshProfile() {
  try {
    const profile = await getProfile()

    if (profile) {
      auth.updateUser(profile)
    }
  } catch (e) {
    // 获取失败时保留登录态中的账号信息。
  }
}

function hasAreaCondition(value) {
  return value !== null && value !== undefined && value !== ''
}

/**
 * 至少需要设置一个有效条件。
 * 面积 0 是合法数值，因此不能通过 Boolean(minArea) 判断。
 */
function hasCondition() {
  return Boolean(
    form.layout ||
    form.buildingId ||
    form.keywords.length > 0 ||
    hasAreaCondition(form.minArea) ||
    hasAreaCondition(form.maxArea)
  )
}

function buildPayload() {
  const payload = {
    topN: form.topN
  }

  if (form.layout) {
    payload.layout = form.layout
  }

  if (hasAreaCondition(form.minArea)) {
    payload.minArea = form.minArea
  }

  if (hasAreaCondition(form.maxArea)) {
    payload.maxArea = form.maxArea
  }

  if (form.buildingId !== '' && form.buildingId !== null) {
    payload.buildingId = form.buildingId
  }

  if (form.keywords.length > 0) {
    payload.keywords = [...form.keywords]
  }

  return payload
}

async function handleRecommend() {
  if (loading.value) return

  if (!hasCondition()) {
    ElMessage.warning('请至少设置一项推荐条件')
    return
  }

  const hasMinArea = hasAreaCondition(form.minArea)
  const hasMaxArea = hasAreaCondition(form.maxArea)

  if (hasMinArea && hasMaxArea && Number(form.minArea) > Number(form.maxArea)) {
    ElMessage.warning('最小面积不能大于最大面积')
    return
  }

  const requestId = ++recommendRequestId
  loading.value = true
  searched.value = true

  try {
    const data = await recommendRooms(buildPayload())

    if (requestId !== recommendRequestId) return

    result.value = data || null
  } catch (e) {
    if (requestId !== recommendRequestId) return
    result.value = null
  } finally {
    if (requestId === recommendRequestId) {
      loading.value = false
    }
  }
}

function handleReset() {
  if (loading.value) return

  recommendRequestId += 1

  form.layout = ''
  form.minArea = null
  form.maxArea = null
  form.buildingId = ''
  form.keywords = []
  form.topN = 10

  result.value = null
  searched.value = false
  loading.value = false
}

/** 空结果时放宽条件后重新推荐 */
function rerunAfterRelax() {
  if (!hasCondition()) {
    ElMessage.info('已放宽条件，请再设置一项偏好后重新推荐')
    return
  }

  handleRecommend()
}

function relaxArea() {
  form.minArea = null
  form.maxArea = null
  rerunAfterRelax()
}

function relaxBuilding() {
  form.buildingId = ''
  rerunAfterRelax()
}

function openApply(item) {
  if (auth.auditStatus !== 'APPROVED') {
    ElMessage.warning('账号审核通过后才能提交入住申请')
    return
  }

  if (!item || item.roomId === null || item.roomId === undefined) {
    ElMessage.warning('房源信息不完整，暂时无法提交申请')
    return
  }

  currentRoom.value = item
  applyRemark.value = ''
  applyVisible.value = true
}

async function submitApply() {
  if (!currentRoom.value || submitting.value) return

  if (auth.auditStatus !== 'APPROVED') {
    ElMessage.warning('账号审核通过后才能提交入住申请')
    return
  }

  submitting.value = true

  try {
    await submitCheckIn({
      roomId: currentRoom.value.roomId,
      remark: applyRemark.value,
      requestKey: newRequestKey('pc-rec')
    })

    ElMessage.success('入住申请已提交，请等待物业审批')
    applyVisible.value = false
    router.push('/applications')
  } catch (e) {
    // 请求拦截器统一处理错误提示。
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  await Promise.all([
    loadOptions(),
    refreshProfile()
  ])
})

onBeforeUnmount(() => {
  recommendRequestId += 1
})
</script>

<style scoped>
.rec-page.embedded {
  padding: 0;
}

.rec-page {
  --warm: #e07c35;
  --warm-soft: #fdf3e9;
  --ink: #20262f;
  --ink-soft: #6f7b8c;
}

.audit-alert {
  margin-bottom: 16px;
}

/* 筛选区：一行主参数 + 展开更多 */
.filter-panel {
  margin-bottom: 16px;
}

.filter-main {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: 12px 16px;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-width: 150px;
}

.field-wide {
  min-width: 260px;
}

.field-label {
  color: #536176;
  font-size: 12.5px;
  line-height: 1;
}

.field-control {
  width: 100%;
}

.area-range {
  display: flex;
  align-items: center;
  gap: 8px;
}

.area-range :deep(.el-input-number) {
  width: 92px;
}

.range-sep {
  color: var(--ink-soft);
}

.range-unit {
  color: var(--ink-soft);
  font-size: 12px;
}

.filter-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.more-toggle {
  font-size: 13px;
}

.more-icon {
  margin-left: 2px;
  transition: transform 0.2s ease;
}

.more-icon.open {
  transform: rotate(180deg);
}

.filter-more {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 14px;
  padding-top: 14px;
  border-top: 1px dashed rgba(31, 45, 61, 0.08);
}

.more-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.more-row :deep(.el-checkbox-group) {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.more-row :deep(.el-checkbox-button__inner) {
  border-radius: 999px;
  border-left: 1px solid rgba(31, 45, 61, 0.12);
  padding: 6px 14px;
}

.topn-select {
  width: 130px;
}

/* 结果区 */
.panel-title {
  margin-right: 10px;
  font-size: 15px;
  font-weight: 600;
}

.result-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.result-heading {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.room-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.empty-block {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 48px 16px;
  text-align: center;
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
  max-width: 420px;
  color: var(--ink-soft);
  font-size: 13px;
  line-height: 1.7;
}

.empty-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  justify-content: center;
  margin-top: 6px;
}

.apply-wrap {
  display: inline-block;
}

.apply-room {
  padding: 12px 14px;
  border-radius: 8px;
  background: #f7f9fd;
  margin-bottom: 16px;
}

.dialog-tip {
  font-size: 12px;
  color: var(--text-sub);
  line-height: 1.7;
}

@media (max-width: 1280px) {
  .room-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 900px) {
  .field,
  .field-wide {
    flex: 1 1 220px;
  }
}

@media (max-width: 760px) {
  .room-grid {
    grid-template-columns: 1fr;
  }

  .filter-main {
    align-items: stretch;
  }

  .field,
  .field-wide {
    flex: 1 1 100%;
  }

  .filter-actions {
    width: 100%;
  }

  .result-head {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
