<template>
  <div class="page vehicle-page">
    <section class="hero">
      <img
        v-if="heroImageOk"
        class="hero-img"
        src="/images/life/vehicle.jpg"
        alt="地下车库停车位"
        @error="heroImageOk = false"
      />
      <div class="hero-veil" aria-hidden="true"></div>

      <div class="hero-inner">
        <p class="hero-eyebrow">VEHICLE SERVICES</p>
        <h2 class="hero-title">车辆管理</h2>
        <p class="hero-desc">
          登记家庭车辆信息，物业据此建立车辆档案，出入口闸机可按车牌核对放行。
        </p>

        <div class="hero-stats">
          <div class="hero-stat">
            <b>{{ vehicles.length }}</b>
            <span>车辆登记</span>
          </div>
          <div class="hero-stat">
            <b class="is-pending">{{ statusCount('SUBMITTED') }}</b>
            <span>待核对</span>
          </div>
          <div class="hero-stat">
            <b class="is-valid">{{ statusCount('CONFIRMED') }}</b>
            <span>已确认</span>
          </div>
          <div class="hero-stat">
            <b class="is-muted">{{ statusCount('CANCELLED') }}</b>
            <span>已取消</span>
          </div>
        </div>
      </div>

      <div class="hero-actions">
        <el-button class="hero-ghost" :icon="Refresh" :loading="loading" @click="loadData">
          刷新记录
        </el-button>
        <el-button
          class="hero-solid"
          type="primary"
          :icon="Plus"
          :disabled="activeStays.length === 0"
          @click="openCreateDialog"
        >
          登记车辆
        </el-button>
      </div>
    </section>

    <el-alert
      v-if="activeStays.length === 0"
      class="audit-alert"
      type="warning"
      :closable="false"
      show-icon
      title="暂无可用的入住记录"
      description="入住办理完成后即可登记车辆，当前仅可查看历史登记记录。"
    />

    <section class="panel filter-panel">
      <div class="filter-top">
        <div class="pills" role="group" aria-label="按登记状态筛选">
          <button
            v-for="item in statusPills"
            :key="item.value"
            type="button"
            class="pill"
            :class="{ active: statusFilter === item.value }"
            @click="statusFilter = item.value"
          >
            {{ item.label }}
          </button>
        </div>

        <span class="filter-count">共 <b>{{ filteredVehicles.length }}</b> 条记录</span>
      </div>

      <div class="filter-bottom">
        <el-input
          v-model="keyword"
          clearable
          placeholder="搜索车牌号或关联房屋"
          :prefix-icon="Search"
          class="keyword-input"
        />
        <el-button @click="resetFilters">重置筛选</el-button>
      </div>
    </section>

    <div v-loading="loading" class="vehicle-body">
      <div v-if="pagedVehicles.length" class="vehicle-grid">
        <article v-for="row in pagedVehicles" :key="row.id" class="vehicle-card">
          <div class="card-cover">
            <img src="/images/life/vehicle.jpg" :alt="`${row.plateNumber || '车辆'}登记配图`" loading="lazy" />
            <span class="cover-tag">车辆登记</span>
          </div>

          <div class="card-main">
            <div class="card-top">
              <div class="card-heading">
                <p class="card-eyebrow">VEHICLE · 记录 #{{ row.id }}</p>
                <span class="plate">{{ row.plateNumber || '未填写车牌' }}</span>
                <p class="card-type">{{ vehicleTypeLabel(row.vehicleType) }}</p>
              </div>

              <span class="state-badge" :class="`is-${badgeTone(row.recordStatus)}`">
                <i class="state-dot" aria-hidden="true"></i>
                {{ labelOf(recordStatusMap, row.recordStatus) }}
              </span>
            </div>

            <div class="card-meta">
              <div class="meta-cell">
                <span class="meta-label">关联房屋</span>
                <span class="meta-value">{{ roomLabel(row) }}</span>
              </div>
              <div class="meta-cell">
                <span class="meta-label">入场时间</span>
                <span class="meta-value">{{ row.entryAt ? formatDateTime(row.entryAt) : '未记录' }}</span>
              </div>
            </div>

            <div class="card-foot">
              <span class="foot-note">{{ row.recordStatus === 'CONFIRMED' ? '物业已核验，可正常出入' : '核验状态由物业确认' }}</span>
              <el-button
                v-if="row.recordStatus !== 'CANCELLED'"
                link
                type="danger"
                @click="handleCancel(row)"
              >
                取消登记
              </el-button>
              <span v-else class="muted-text">已取消</span>
            </div>
          </div>
        </article>
      </div>

      <div v-else-if="!loading" class="empty-block">
        <div class="empty-icon">
          <el-icon><Van /></el-icon>
        </div>
        <p class="empty-title">暂无车辆登记记录</p>
        <p class="empty-desc">登记家庭车辆后，这里会显示车牌、车辆类型与物业核验状态。</p>
        <div class="empty-actions">
          <el-button type="primary" :disabled="activeStays.length === 0" @click="openCreateDialog">
            登记车辆
          </el-button>
        </div>
      </div>

      <section v-if="filteredVehicles.length" class="panel pagination-panel">
        <span class="pagination-note">共 {{ filteredVehicles.length }} 条记录</span>
        <el-pagination
          v-model:current-page="pageNum"
          v-model:page-size="pageSize"
          :page-sizes="[5, 10, 20]"
          :total="filteredVehicles.length"
          layout="sizes, prev, pager, next, jumper"
        />
      </section>
    </div>

    <el-dialog v-model="dialogVisible" title="登记车辆" width="540px" destroy-on-close @closed="resetForm">
      <el-alert type="info" :closable="false" show-icon class="dialog-alert">
        请核对车牌号码并选择对应入住记录，提交后由物业进行信息核验。
      </el-alert>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="vehicle-form">
        <el-form-item label="关联房屋" prop="stayId">
          <el-select v-model="form.stayId" placeholder="请选择车辆所属房屋" class="full-width">
            <el-option v-for="stay in activeStays" :key="stay.id" :label="stayLabel(stay)" :value="stay.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="车牌号码" prop="plateNumber">
          <el-input v-model.trim="form.plateNumber" maxlength="20" placeholder="请输入完整车牌号码" @blur="normalizePlateNumber" />
        </el-form-item>
        <el-form-item label="车辆类型" prop="vehicleType">
          <el-input v-model.trim="form.vehicleType" maxlength="40" placeholder="请输入车辆类型，如：小型汽车、电动车" />
          <div class="field-tip">按实际车辆填写，避免因类型选项不匹配导致提交失败。</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">提交登记</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh, Search, Van } from '@element-plus/icons-vue'
import { listVehicles, submitVehicle, cancelVehicle, listStays } from '@/api'
import { recordStatusMap, labelOf } from '@/utils/dict'
import { formatDateTime } from '@/utils/format'

const loading = ref(false)
const submitting = ref(false)
const dialogVisible = ref(false)
const heroImageOk = ref(true)
const formRef = ref()
const vehicles = ref([])
const activeStays = ref([])
const keyword = ref('')
const statusFilter = ref('')
const pageNum = ref(1)
const pageSize = ref(10)

const statusPills = [
  { label: '全部状态', value: '' },
  { label: '待核对', value: 'SUBMITTED' },
  { label: '已确认', value: 'CONFIRMED' },
  { label: '已取消', value: 'CANCELLED' }
]

const form = reactive({ stayId: '', plateNumber: '', vehicleType: '' })

const rules = {
  stayId: [{ required: true, message: '请选择关联房屋', trigger: 'change' }],
  plateNumber: [
    { required: true, message: '请输入车牌号码', trigger: 'blur' },
    { min: 5, max: 20, message: '车牌号码长度应为 5 至 20 位', trigger: 'blur' }
  ],
  vehicleType: [{ required: true, message: '请输入车辆类型', trigger: 'blur' }]
}

const filteredVehicles = computed(() => {
  const search = keyword.value.trim().toLowerCase()
  return vehicles.value.filter(item => {
    const statusMatched = !statusFilter.value || item.recordStatus === statusFilter.value
    const text = [item.plateNumber, item.vehicleType, item.buildingName, item.roomNumber].filter(Boolean).join(' ').toLowerCase()
    return statusMatched && (!search || text.includes(search))
  })
})
const pagedVehicles = computed(() => {
  const start = (pageNum.value - 1) * pageSize.value
  return filteredVehicles.value.slice(start, start + pageSize.value)
})

function normalizeList(result) {
  if (Array.isArray(result)) return result
  return Array.isArray(result?.list) ? result.list : []
}
function statusCount(status) {
  return vehicles.value.filter(item => item.recordStatus === status).length
}
function badgeTone(status) {
  if (status === 'CONFIRMED') return 'valid'
  if (status === 'SUBMITTED') return 'pending'
  return 'muted'
}
function roomLabel(row) {
  return [row.buildingName, row.roomNumber].filter(Boolean).join(' · ') || '-'
}
function stayLabel(stay) {
  return [stay.buildingName, stay.roomNumber].filter(Boolean).join(' · ') || `入住记录 #${stay.id}`
}
function vehicleTypeLabel(value) {
  return value || '未填写类型'
}
function resetFilters() {
  keyword.value = ''
  statusFilter.value = ''
  pageNum.value = 1
}
function resetForm() {
  Object.assign(form, { stayId: '', plateNumber: '', vehicleType: '' })
  formRef.value?.clearValidate()
}
function normalizePlateNumber() {
  form.plateNumber = form.plateNumber.trim().toUpperCase().replace(/\s+/g, '')
}
function openCreateDialog() {
  if (!activeStays.value.length) {
    ElMessage.warning('当前没有可用的入住记录，暂不能登记车辆')
    return
  }
  resetForm()
  if (activeStays.value.length === 1) form.stayId = activeStays.value[0].id
  dialogVisible.value = true
}

async function loadData() {
  loading.value = true
  const [vehicleResult, stayResult] = await Promise.allSettled([
    listVehicles(),
    listStays({ stayStatus: 'ACTIVE' })
  ])
  if (vehicleResult.status === 'fulfilled') {
    vehicles.value = normalizeList(vehicleResult.value)
  } else {
    ElMessage.error(vehicleResult.reason?.message || '车辆记录加载失败')
  }
  if (stayResult.status === 'fulfilled') {
    activeStays.value = normalizeList(stayResult.value).filter(item => item.stayStatus === 'ACTIVE')
  } else {
    activeStays.value = []
    ElMessage.error(stayResult.reason?.message || '入住记录加载失败')
  }
  loading.value = false
}

async function handleSubmit() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  normalizePlateNumber()
  submitting.value = true
  try {
    await submitVehicle({
      stayId: form.stayId,
      plateNumber: form.plateNumber,
      vehicleType: form.vehicleType
    })
    ElMessage.success('车辆登记已提交')
    dialogVisible.value = false
    await loadData()
  } catch (error) {
    ElMessage.error(error?.message || '车辆登记提交失败')
  } finally {
    submitting.value = false
  }
}

async function handleCancel(row) {
  try {
    await ElMessageBox.confirm(`确定取消车牌「${row.plateNumber || ''}」的登记吗？`, '取消车辆登记', {
      confirmButtonText: '确认取消', cancelButtonText: '暂不取消', type: 'warning'
    })
    await cancelVehicle(row.id)
    ElMessage.success('车辆登记已取消')
    await loadData()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.message || '取消登记失败')
  }
}

watch([keyword, statusFilter, pageSize], () => { pageNum.value = 1 })
onMounted(loadData)
</script>

<style scoped>
.vehicle-page {
  --warm: #e07c35;
  --warm-soft: #fdf3e9;
  --ink: #20262f;
  --ink-soft: #6f7b8c;
}

/* 头图 */
.hero {
  position: relative;
  overflow: hidden;
  min-height: 200px;
  margin-bottom: 16px;
  padding: 26px 28px;
  border-radius: 18px;
  background: linear-gradient(135deg, #2f353d, #4d5661);
  box-shadow: 0 14px 30px rgba(30, 36, 44, 0.2);
}

.hero-img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transform: scale(1.02);
}

.hero-veil {
  position: absolute;
  inset: 0;
  background: linear-gradient(100deg, rgba(16, 20, 25, 0.88) 0%, rgba(24, 29, 35, 0.66) 46%, rgba(24, 29, 35, 0.26) 100%);
}

.hero-inner {
  position: relative;
  z-index: 1;
  max-width: 640px;
  color: #fff;
}

.hero-eyebrow {
  margin: 0 0 6px;
  color: rgba(255, 255, 255, 0.7);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 1.6px;
}

.hero-title {
  margin: 0 0 8px;
  font-size: 27px;
  font-weight: 700;
  letter-spacing: 0.4px;
}

.hero-desc {
  margin: 0;
  max-width: 520px;
  color: rgba(255, 255, 255, 0.82);
  font-size: 13px;
  line-height: 1.75;
}

.hero-stats {
  display: flex;
  flex-wrap: wrap;
  gap: 26px;
  margin-top: 18px;
}

.hero-stat {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.hero-stat b {
  color: #fff;
  font-size: 22px;
  font-weight: 700;
  line-height: 1.2;
}

.hero-stat b.is-pending {
  color: #ffce85;
}

.hero-stat b.is-valid {
  color: #a8e6bd;
}

.hero-stat b.is-muted {
  color: rgba(255, 255, 255, 0.62);
}

.hero-stat span {
  color: rgba(255, 255, 255, 0.66);
  font-size: 11.5px;
  letter-spacing: 0.4px;
}

.hero-actions {
  position: absolute;
  z-index: 1;
  top: 24px;
  right: 26px;
  display: flex;
  gap: 10px;
}

.hero-ghost {
  border-color: rgba(255, 255, 255, 0.42);
  background: rgba(255, 255, 255, 0.16);
  color: #fff;
  backdrop-filter: blur(6px);
}

.hero-ghost:hover {
  border-color: rgba(255, 255, 255, 0.7);
  background: rgba(255, 255, 255, 0.26);
  color: #fff;
}

.hero-solid {
  border-color: transparent;
  background: linear-gradient(135deg, #ef9c56, #dd7433);
  box-shadow: 0 6px 16px rgba(221, 116, 51, 0.32);
}

.audit-alert {
  margin-bottom: 16px;
  border-radius: 12px;
}

/* 筛选区 */
.filter-panel {
  margin-bottom: 16px;
}

.filter-top {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.pills {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.pill {
  padding: 6px 14px;
  border: 1px solid rgba(31, 45, 61, 0.1);
  border-radius: 999px;
  background: #fbfbfc;
  color: #4c586a;
  font-size: 13px;
  line-height: 1.4;
  cursor: pointer;
  transition: border-color 0.16s ease, color 0.16s ease, background 0.16s ease, box-shadow 0.16s ease;
}

.pill:hover {
  border-color: rgba(224, 124, 53, 0.45);
  color: #b8692c;
}

.pill.active {
  border-color: transparent;
  background: linear-gradient(135deg, #e78f4a, #dd7433);
  box-shadow: 0 4px 12px rgba(221, 116, 51, 0.24);
  color: #fff;
  font-weight: 600;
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

.filter-bottom {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 14px;
}

.keyword-input {
  max-width: 340px;
}

/* 车辆卡片 */
.vehicle-body {
  min-height: 160px;
}

.vehicle-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(420px, 1fr));
  gap: 16px;
}

.vehicle-card {
  display: flex;
  overflow: hidden;
  border: 1px solid rgba(31, 45, 61, 0.07);
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 4px 16px rgba(28, 42, 68, 0.05);
  transition: transform 0.22s ease, border-color 0.22s ease, box-shadow 0.22s ease;
}

.vehicle-card:hover {
  transform: translateY(-2px);
  border-color: rgba(224, 124, 53, 0.22);
  box-shadow: 0 12px 26px rgba(28, 42, 68, 0.1);
}

.card-cover {
  position: relative;
  flex: 0 0 148px;
  width: 148px;
  overflow: hidden;
  background: linear-gradient(135deg, #e5e8ed, #c8ced8);
}

.card-cover img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-tag {
  position: absolute;
  bottom: 10px;
  left: 10px;
  padding: 3px 9px;
  border-radius: 999px;
  background: rgba(16, 20, 25, 0.52);
  color: rgba(255, 255, 255, 0.92);
  font-size: 11px;
  backdrop-filter: blur(4px);
}

.card-main {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  gap: 10px;
  padding: 14px 16px 12px;
}

.card-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
}

.card-heading {
  min-width: 0;
}

.card-eyebrow {
  margin: 0 0 5px;
  color: #a3acba;
  font-size: 11px;
  letter-spacing: 1.2px;
}

/* 车牌：深色牌面 + 等宽字，呼应真实车牌观感 */
.plate {
  display: inline-block;
  max-width: 100%;
  overflow: hidden;
  padding: 4px 12px;
  border: 1px solid #2c3a4c;
  border-radius: 7px;
  background: linear-gradient(160deg, #263343, #1b2430);
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.08);
  color: #f6f9ff;
  font-family: 'DIN Alternate', 'HarmonyOS Sans SC', 'Microsoft YaHei', monospace;
  font-size: 17px;
  font-weight: 700;
  letter-spacing: 1.6px;
  line-height: 1.35;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.card-type {
  margin: 6px 0 0;
  color: var(--ink-soft);
  font-size: 12.5px;
}

.state-badge {
  display: inline-flex;
  flex-shrink: 0;
  align-items: center;
  gap: 5px;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
  line-height: 1.5;
}

.state-badge.is-valid {
  background: #eaf7ef;
  color: #2f8f5b;
}

.state-badge.is-pending {
  background: #fdf3e2;
  color: #b9791f;
}

.state-badge.is-muted {
  background: #f1f4f9;
  color: #6b7a90;
}

.state-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
  opacity: 0.72;
}

.card-meta {
  display: flex;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 10px;
  background: #fbf8f4;
}

.meta-cell {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  gap: 3px;
}

.meta-cell + .meta-cell {
  padding-left: 10px;
  border-left: 1px solid rgba(31, 45, 61, 0.08);
}

.meta-label {
  color: #8b96a6;
  font-size: 11px;
  letter-spacing: 0.3px;
}

.meta-value {
  overflow: hidden;
  color: #2a313b;
  font-size: 13px;
  font-weight: 600;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.card-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: auto;
  padding-top: 10px;
  border-top: 1px dashed rgba(31, 45, 61, 0.1);
}

.foot-note {
  color: #9aa4b3;
  font-size: 12px;
}

.muted-text {
  color: #9aa4b3;
  font-size: 12px;
}

/* 空状态 */
.empty-block {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 56px 16px;
  border: 1px dashed rgba(31, 45, 61, 0.12);
  border-radius: 16px;
  background: #fff;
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
  color: var(--ink-soft);
  font-size: 13px;
}

.empty-actions {
  margin-top: 6px;
}

/* 分页 */
.pagination-panel {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  margin-top: 16px;
}

.pagination-note {
  color: var(--ink-soft);
  font-size: 12px;
}

/* 表单 */
.dialog-alert {
  margin-bottom: 18px;
}

.vehicle-form {
  padding: 0 2px;
}

.full-width {
  width: 100%;
}

.field-tip {
  margin-top: 6px;
  color: var(--ink-soft);
  font-size: 12px;
  line-height: 1.5;
}

@media (max-width: 1024px) {
  .vehicle-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .hero {
    padding: 22px 20px;
  }

  .hero-actions {
    position: static;
    margin-top: 16px;
  }

  .hero-title {
    font-size: 23px;
  }

  .keyword-input {
    max-width: none;
    width: 100%;
  }

  .vehicle-card {
    flex-direction: column;
  }

  .card-cover {
    flex-basis: auto;
    width: 100%;
    aspect-ratio: 16 / 7;
  }
}
</style>
