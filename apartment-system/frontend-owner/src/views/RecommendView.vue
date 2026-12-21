<template>
  <div class="page">
    <div class="page-head">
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

    <div class="panel">
      <el-form label-position="top" class="condition-form">
        <div class="condition-grid">
          <el-form-item label="期望户型">
            <el-select v-model="form.layout" placeholder="不限" clearable>
              <el-option v-for="item in options.layouts" :key="item" :label="item" :value="item" />
            </el-select>
          </el-form-item>

          <el-form-item label="期望面积（㎡）">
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
            </div>
          </el-form-item>

          <el-form-item label="偏好楼宇">
            <el-select v-model="form.buildingId" placeholder="不限" clearable>
              <el-option
                v-for="item in options.buildings"
                :key="item.id"
                :label="item.name"
                :value="item.id"
              />
            </el-select>
          </el-form-item>

          <el-form-item label="返回条数">
            <el-select v-model="form.topN">
              <el-option label="前 5 条" :value="5" />
              <el-option label="前 10 条" :value="10" />
              <el-option label="前 20 条" :value="20" />
            </el-select>
          </el-form-item>
        </div>

        <el-form-item label="房源特征（可多选）">
          <el-checkbox-group v-model="form.keywords">
            <el-checkbox-button
              v-for="item in options.features"
              :key="item.code"
              :value="item.code"
            >
              {{ item.label }}
            </el-checkbox-button>
          </el-checkbox-group>
        </el-form-item>

        <div class="condition-actions">
          <el-button type="primary" :icon="MagicStick" :loading="loading" @click="handleRecommend">
            开始推荐
          </el-button>
          <el-button @click="handleReset">重置条件</el-button>
          <span class="condition-tip">至少设置一项条件；未设置的维度不参与加权计算。</span>
        </div>
      </el-form>
    </div>

    <div class="panel">
      <div class="result-head">
        <div>
          <span class="panel-title">推荐结果</span>
          <span v-if="result" class="muted">
            已评估 {{ result.candidateCount }} 间空置房源，按匹配度返回 {{ result.total }} 间
          </span>
        </div>
        <el-button v-if="searched" :icon="Refresh" size="small" @click="handleRecommend">
          重新计算
        </el-button>
      </div>

      <el-empty
        v-if="!result || !result.recommendations || !result.recommendations.length"
        :description="searched ? '当前条件下没有可推荐的空置房源' : '设置条件后点击「开始推荐」，这里会显示匹配度排序结果'"
      />

      <div v-else v-loading="loading" class="rec-list">
        <div v-for="(item, index) in result.recommendations" :key="item.roomId" class="rec-card">
          <div class="rank" :class="{ top: index === 0 }">{{ index + 1 }}</div>

          <div class="rec-body">
            <div class="rec-title-row">
              <span class="rec-room">{{ item.buildingName }} · {{ item.roomNumber }}</span>
              <el-tag :type="levelTagType(item.matchLevel)" effect="light" size="small">
                {{ item.matchLevelLabel }}
              </el-tag>
            </div>

            <div class="rec-meta">
              <span>{{ item.layoutDesc || '户型待完善' }}</span>
              <span v-if="item.publicDesc">{{ item.publicDesc }}</span>
            </div>

            <div class="rec-dims">
              <span v-for="dim in dimsOf(item)" :key="dim.label" class="dim-chip">
                {{ dim.label }} {{ dim.weight }} · {{ dim.score }} 分
              </span>
            </div>

            <ul class="rec-reasons">
              <li v-for="reason in item.reasons" :key="reason">{{ reason }}</li>
            </ul>
          </div>

          <div class="rec-side">
            <div class="rec-score">{{ item.score.toFixed(1) }}</div>
            <div class="rec-score-label">综合匹配度</div>
            <el-progress
              class="rec-progress"
              :percentage="Number(item.score)"
              :show-text="false"
              :stroke-width="6"
              :color="levelColor(item.matchLevel)"
            />
            <el-button
              type="primary"
              size="small"
              :disabled="auth.auditStatus !== 'APPROVED'"
              @click="openApply(item)"
            >
              申请入住
            </el-button>
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="applyVisible" title="提交入住申请" width="480px">
      <div class="apply-room">
        <div class="cell-main">{{ currentRoom?.buildingName }} · {{ currentRoom?.roomNumber }}</div>
        <div class="cell-sub">{{ currentRoom?.layoutDesc || '户型信息待完善' }}</div>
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
        推荐结果不预留房源，提交后仍需管理员审批；审批通过并确认入住后生成入住记录与凭证。
      </div>
      <template #footer>
        <el-button @click="applyVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitApply">提交申请</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { MagicStick, Refresh } from '@element-plus/icons-vue'
import { recommendationOptions, recommendRooms, submitCheckIn, getProfile } from '@/api'
import { useAuthStore } from '@/store/auth'
import { newRequestKey } from '@/utils/download'

const router = useRouter()
const auth = useAuthStore()

// 四维权重与后端 RecommendationWeight 保持一致，仅用于展示
const DIMENSIONS = [
  { key: 'layoutScore', label: '户型', weight: '35%' },
  { key: 'areaScore', label: '面积', weight: '30%' },
  { key: 'buildingScore', label: '楼宇', weight: '15%' },
  { key: 'descriptionScore', label: '描述', weight: '20%' }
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

const applyVisible = ref(false)
const applyRemark = ref('')
const submitting = ref(false)
const currentRoom = ref(null)

function dimsOf(item) {
  const details = item.scoreDetails || {}
  return DIMENSIONS.filter((dim) => details[dim.key] !== null && details[dim.key] !== undefined).map(
    (dim) => ({ label: dim.label, weight: dim.weight, score: details[dim.key] })
  )
}

function levelTagType(level) {
  if (level === 'HIGH') {
    return 'success'
  }
  if (level === 'MEDIUM') {
    return 'warning'
  }
  return 'info'
}

function levelColor(level) {
  if (level === 'HIGH') {
    return '#67c23a'
  }
  if (level === 'MEDIUM') {
    return '#e6a23c'
  }
  return '#909399'
}

async function loadOptions() {
  try {
    const data = await recommendationOptions()
    options.layouts = data.layouts || []
    options.features = data.features || []
    options.buildings = data.buildings || []
  } catch (e) {
    options.layouts = []
    options.features = []
    options.buildings = []
  }
}

/** 刷新账号审核状态，避免登录后管理员刚通过审核仍显示未认证 */
async function refreshProfile() {
  try {
    const profile = await getProfile()
    auth.updateUser({ auditStatus: profile.auditStatus, displayName: profile.displayName })
  } catch (e) {
    // 忽略，保持登录时状态
  }
}

function hasCondition() {
  return Boolean(
    form.layout ||
      form.buildingId ||
      form.keywords.length ||
      form.minArea !== null ||
      form.minArea !== undefined ||
      form.maxArea !== null ||
      form.maxArea !== undefined
  )
}

async function handleRecommend() {
  if (!hasCondition()) {
    ElMessage.warning('请至少设置一项推荐条件')
    return
  }
  if (
    form.minArea !== null &&
    form.minArea !== undefined &&
    form.maxArea !== null &&
    form.maxArea !== undefined &&
    form.minArea > form.maxArea
  ) {
    ElMessage.warning('最小面积不能大于最大面积')
    return
  }

  const payload = { topN: form.topN }
  if (form.layout) {
    payload.layout = form.layout
  }
  if (form.minArea !== null && form.minArea !== undefined) {
    payload.minArea = form.minArea
  }
  if (form.maxArea !== null && form.maxArea !== undefined) {
    payload.maxArea = form.maxArea
  }
  if (form.buildingId) {
    payload.buildingId = form.buildingId
  }
  if (form.keywords.length) {
    payload.keywords = [...form.keywords]
  }

  loading.value = true
  try {
    result.value = await recommendRooms(payload)
  } catch (e) {
    result.value = null
  } finally {
    searched.value = true
    loading.value = false
  }
}

function handleReset() {
  form.layout = ''
  form.minArea = null
  form.maxArea = null
  form.buildingId = ''
  form.keywords = []
  form.topN = 10
  result.value = null
  searched.value = false
}

function openApply(item) {
  if (auth.auditStatus !== 'APPROVED') {
    ElMessage.warning('账号审核通过后才能提交入住申请')
    return
  }
  currentRoom.value = item
  applyRemark.value = ''
  applyVisible.value = true
}

async function submitApply() {
  if (!currentRoom.value) {
    return
  }
  submitting.value = true
  try {
    await submitCheckIn({
      roomId: currentRoom.value.roomId,
      remark: applyRemark.value,
      requestKey: newRequestKey('pc-rec')
    })
    ElMessage.success('入住申请已提交，请等待管理员审批')
    applyVisible.value = false
    router.push('/applications')
  } catch (e) {
    // 错误提示已在请求拦截中统一处理
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  await Promise.all([loadOptions(), refreshProfile()])
})
</script>

<style scoped>
.audit-alert {
  margin-bottom: 16px;
}

.panel-title {
  font-size: 15px;
  font-weight: 600;
  margin-right: 10px;
}

.condition-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(160px, 1fr));
  gap: 0 18px;
}

.area-range {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
}

.area-range :deep(.el-input-number) {
  flex: 1;
  width: auto;
}

.range-sep {
  color: var(--text-sub);
}

.condition-form :deep(.el-form-item) {
  margin-bottom: 14px;
}

.condition-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.condition-tip {
  font-size: 12px;
  color: var(--text-sub);
}

.result-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.rec-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.rec-card {
  display: flex;
  gap: 14px;
  padding: 14px 16px;
  border: 1px solid #e8eefb;
  border-radius: 10px;
  background: #fff;
  transition: box-shadow 0.18s ease, border-color 0.18s ease;
}

.rec-card:hover {
  border-color: #c9d9fb;
  box-shadow: 0 6px 18px rgba(47, 99, 242, 0.1);
}

.rank {
  width: 28px;
  height: 28px;
  flex-shrink: 0;
  border-radius: 8px;
  background: #eef2fb;
  color: #5a6b87;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
}

.rank.top {
  background: linear-gradient(135deg, #4a7dff, #2f63f2);
  color: #fff;
  box-shadow: 0 4px 12px rgba(47, 99, 242, 0.32);
}

.rec-body {
  flex: 1;
  min-width: 0;
}

.rec-title-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.rec-room {
  font-size: 15px;
  font-weight: 600;
}

.rec-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 14px;
  margin-top: 4px;
  font-size: 13px;
  color: var(--text-sub);
}

.rec-dims {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 10px;
}

.dim-chip {
  font-size: 12px;
  color: #3a5a9b;
  background: #f0f5ff;
  border-radius: 6px;
  padding: 2px 8px;
}

.rec-reasons {
  margin: 10px 0 0;
  padding-left: 18px;
  font-size: 12px;
  color: var(--text-sub);
  line-height: 1.9;
}

.rec-side {
  width: 140px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding-left: 14px;
  border-left: 1px dashed #e8eefb;
}

.rec-score {
  font-size: 26px;
  font-weight: 700;
  line-height: 1;
  color: var(--brand);
}

.rec-score-label {
  font-size: 11px;
  color: var(--text-sub);
}

.rec-progress {
  width: 100%;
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

@media (max-width: 1366px) {
  .condition-grid {
    grid-template-columns: repeat(3, minmax(160px, 1fr));
  }

  .rec-side {
    width: 126px;
  }
}

@media (max-width: 1100px) {
  .condition-grid {
    grid-template-columns: repeat(2, minmax(160px, 1fr));
  }
}
</style>
