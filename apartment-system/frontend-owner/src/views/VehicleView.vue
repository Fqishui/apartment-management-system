<template>
  <div class="owner-page vehicle-page">
    <section class="page-heading">
      <div>
        <p class="eyebrow">VEHICLE SERVICES</p>
        <h2>车辆管理</h2>
        <p class="page-description">登记家庭车辆信息，便于物业建立车辆档案并核对出入信息。</p>
      </div>
      <div class="heading-actions">
        <el-button :loading="loading" @click="loadData">刷新记录</el-button>
        <el-button type="primary" :disabled="activeStays.length === 0" @click="openCreateDialog">登记车辆</el-button>
      </div>
    </section>

    <section class="stat-grid">
      <article class="stat-card"><span class="stat-label">车辆登记</span><strong>{{ vehicles.length }}</strong><span class="stat-note">累计登记记录</span></article>
      <article class="stat-card stat-warning"><span class="stat-label">待核对</span><strong>{{ statusCount('SUBMITTED') }}</strong><span class="stat-note">等待物业核验</span></article>
      <article class="stat-card stat-success"><span class="stat-label">已确认</span><strong>{{ statusCount('CONFIRMED') }}</strong><span class="stat-note">车辆信息已确认</span></article>
      <article class="stat-card stat-muted"><span class="stat-label">已取消</span><strong>{{ statusCount('CANCELLED') }}</strong><span class="stat-note">已取消的车辆登记</span></article>
    </section>

    <section v-if="activeStays.length === 0" class="empty-stay-hint">
      当前没有可用的入住记录，车辆登记功能暂不可用。入住办理完成后即可登记车辆。
    </section>

    <section class="content-card">
      <div class="section-heading">
        <div><h3>车辆登记记录</h3><p>查看车牌、车辆类型、关联房屋及物业核验状态。</p></div>
        <el-tag type="info" effect="plain">{{ filteredVehicles.length }} 条记录</el-tag>
      </div>

      <div class="filter-bar">
        <el-input v-model="keyword" clearable placeholder="搜索车牌号或关联房屋" class="search-input" />
        <el-select v-model="statusFilter" clearable placeholder="全部状态" class="status-select">
          <el-option label="全部状态" value="" />
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button @click="resetFilters">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="pagedVehicles" stripe class="data-table" empty-text="暂无车辆登记记录">
        <el-table-column label="车辆信息" min-width="170">
          <template #default="{ row }">
            <div class="primary-cell">{{ row.plateNumber || '-' }}</div>
            <div class="secondary-cell">{{ vehicleTypeLabel(row.vehicleType) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="关联房屋" min-width="150">
          <template #default="{ row }">{{ roomLabel(row) }}</template>
        </el-table-column>
        <el-table-column label="登记状态" width="130">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(recordStatusMap, row.recordStatus)" effect="light">{{ labelOf(recordStatusMap, row.recordStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="入场时间" min-width="175">
          <template #default="{ row }">{{ row.entryAt ? formatDateTime(row.entryAt) : '未记录' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.recordStatus !== 'CANCELLED'" link type="danger" @click="handleCancel(row)">取消登记</el-button>
            <span v-else class="muted-text">—</span>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <span class="pagination-note">共 {{ filteredVehicles.length }} 条记录</span>
        <el-pagination v-model:current-page="pageNum" v-model:page-size="pageSize" :page-sizes="[5, 10, 20]" :total="filteredVehicles.length" layout="sizes, prev, pager, next, jumper" />
      </div>
    </section>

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
import { listVehicles, submitVehicle, cancelVehicle, listStays } from '@/api'
import { recordStatusMap, labelOf, tagTypeOf, optionsOf } from '@/utils/dict'
import { formatDateTime } from '@/utils/format'

const loading = ref(false)
const submitting = ref(false)
const dialogVisible = ref(false)
const formRef = ref()
const vehicles = ref([])
const activeStays = ref([])
const keyword = ref('')
const statusFilter = ref('')
const pageNum = ref(1)
const pageSize = ref(10)
const statusOptions = optionsOf(recordStatusMap)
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
.owner-page { display: flex; flex-direction: column; gap: 20px; color: var(--el-text-color-primary); }
.page-heading, .section-heading { display: flex; align-items: center; justify-content: space-between; gap: 16px; }
.eyebrow { margin: 0 0 7px; color: var(--el-color-primary); font-size: 11px; font-weight: 700; letter-spacing: 1.4px; }
h2, h3, p { margin-top: 0; }
.page-heading h2 { margin-bottom: 7px; font-size: 24px; font-weight: 700; }
.page-description, .section-heading p { margin-bottom: 0; color: var(--el-text-color-secondary); font-size: 13px; line-height: 1.7; }
.heading-actions { display: flex; gap: 10px; }
.stat-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 14px; }
.stat-card, .content-card { padding: 20px; border: 1px solid var(--el-border-color-lighter); border-radius: 12px; background: var(--el-bg-color); }
.stat-card { display: flex; min-height: 112px; flex-direction: column; gap: 8px; }
.stat-label { color: var(--el-text-color-secondary); font-size: 13px; }
.stat-card strong { font-size: 27px; line-height: 1.1; }
.stat-note, .secondary-cell, .muted-text { color: var(--el-text-color-secondary); font-size: 12px; }
.stat-warning strong { color: var(--el-color-warning); }
.stat-success strong { color: var(--el-color-success); }
.stat-muted strong { color: var(--el-text-color-secondary); }
.empty-stay-hint { padding: 14px 18px; border: 1px solid var(--el-color-warning-light-5); border-radius: 10px; background: var(--el-color-warning-light-9); color: var(--el-text-color-regular); font-size: 13px; line-height: 1.7; }
.content-card { min-width: 0; }
.section-heading { margin-bottom: 18px; }
.section-heading h3 { margin-bottom: 6px; font-size: 17px; }
.filter-bar { display: flex; gap: 10px; margin-bottom: 16px; }
.search-input { max-width: 340px; }
.status-select { width: 150px; }
.data-table { width: 100%; }
.primary-cell { font-weight: 600; }
.secondary-cell { margin-top: 5px; }
.pagination-wrap { display: flex; align-items: center; justify-content: space-between; gap: 14px; padding-top: 18px; }
.pagination-note { color: var(--el-text-color-secondary); font-size: 12px; }
.dialog-alert { margin-bottom: 18px; }
.vehicle-form { padding: 0 2px; }
.full-width { width: 100%; }
.field-tip { margin-top: 6px; color: var(--el-text-color-secondary); font-size: 12px; line-height: 1.5; }
@media (max-width: 900px) { .stat-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
@media (max-width: 640px) { .page-heading, .section-heading { align-items: flex-start; flex-direction: column; } .heading-actions { width: 100%; } .filter-bar { flex-wrap: wrap; } .search-input { max-width: none; width: 100%; } .pagination-wrap { align-items: flex-start; flex-direction: column; } }
</style>
