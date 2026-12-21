<template>
  <div class="owner-page visitor-page">
    <section class="page-heading">
      <div>
        <p class="eyebrow">VISITOR SERVICES</p>
        <h2>访客管理</h2>
        <p class="page-description">为来访亲友登记预约信息，方便物业提前核验访客身份。</p>
      </div>
      <div class="heading-actions">
        <el-button :loading="loading" @click="loadData">刷新记录</el-button>
        <el-button type="primary" :disabled="activeStays.length === 0" @click="openCreateDialog">登记访客</el-button>
      </div>
    </section>

    <section class="stat-grid">
      <article class="stat-card"><span class="stat-label">访客登记</span><strong>{{ visitors.length }}</strong><span class="stat-note">累计登记记录</span></article>
      <article class="stat-card stat-warning"><span class="stat-label">待核对</span><strong>{{ statusCount('SUBMITTED') }}</strong><span class="stat-note">等待物业核验</span></article>
      <article class="stat-card stat-success"><span class="stat-label">已确认</span><strong>{{ statusCount('CONFIRMED') }}</strong><span class="stat-note">登记信息已确认</span></article>
      <article class="stat-card stat-muted"><span class="stat-label">已取消</span><strong>{{ statusCount('CANCELLED') }}</strong><span class="stat-note">已取消的访客登记</span></article>
    </section>

    <section v-if="activeStays.length === 0" class="empty-stay-hint">
      当前没有可用的入住记录，访客登记功能暂不可用。入住办理完成后即可登记访客。
    </section>

    <section class="content-card">
      <div class="section-heading">
        <div><h3>访客登记记录</h3><p>可查看访客信息、预计到访时间及物业核验状态。</p></div>
        <el-tag type="info" effect="plain">{{ filteredVisitors.length }} 条记录</el-tag>
      </div>

      <div class="filter-bar">
        <el-input v-model="keyword" clearable placeholder="搜索访客姓名、电话或房屋" class="search-input" />
        <el-select v-model="statusFilter" clearable placeholder="全部状态" class="status-select">
          <el-option label="全部状态" value="" />
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button @click="resetFilters">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="pagedVisitors" stripe class="data-table" empty-text="暂无访客登记记录">
        <el-table-column label="访客信息" min-width="170">
          <template #default="{ row }">
            <div class="primary-cell">{{ row.visitorName || '-' }}</div>
            <div class="secondary-cell">{{ row.visitorPhone || '-' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="来访房屋" min-width="140">
          <template #default="{ row }">{{ roomLabel(row) }}</template>
        </el-table-column>
        <el-table-column label="预计到访" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.expectedArriveAt) }}</template>
        </el-table-column>
        <el-table-column label="来访事由" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">{{ row.visitReason || '-' }}</template>
        </el-table-column>
        <el-table-column label="登记状态" width="120">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(recordStatusMap, row.recordStatus)" effect="light">{{ labelOf(recordStatusMap, row.recordStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.recordStatus !== 'CANCELLED'" link type="danger" @click="handleCancel(row)">取消登记</el-button>
            <span v-else class="muted-text">—</span>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <span class="pagination-note">共 {{ filteredVisitors.length }} 条记录</span>
        <el-pagination v-model:current-page="pageNum" v-model:page-size="pageSize" :page-sizes="[5, 10, 20]" :total="filteredVisitors.length" layout="sizes, prev, pager, next, jumper" />
      </div>
    </section>

    <el-dialog v-model="dialogVisible" title="登记访客" width="560px" destroy-on-close @closed="resetForm">
      <el-alert v-if="activeStays.length" type="info" :closable="false" show-icon class="dialog-alert">
        请填写真实访客信息，预计到访时间用于物业提前安排核验。
      </el-alert>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="visitor-form">
        <el-form-item label="关联房屋" prop="stayId">
          <el-select v-model="form.stayId" placeholder="请选择本次访客对应的入住记录" class="full-width">
            <el-option v-for="stay in activeStays" :key="stay.id" :label="stayLabel(stay)" :value="stay.id" />
          </el-select>
        </el-form-item>
        <div class="form-grid">
          <el-form-item label="访客姓名" prop="visitorName">
            <el-input v-model.trim="form.visitorName" maxlength="50" placeholder="请输入访客姓名" />
          </el-form-item>
          <el-form-item label="联系电话" prop="visitorPhone">
            <el-input v-model.trim="form.visitorPhone" maxlength="20" placeholder="请输入访客联系电话" />
          </el-form-item>
        </div>
        <el-form-item label="预计到访时间" prop="expectedArriveAt">
          <el-date-picker v-model="form.expectedArriveAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" format="YYYY-MM-DD HH:mm" :disabled-date="disabledPastDate" placeholder="选择预计到访时间" class="full-width" />
        </el-form-item>
        <el-form-item label="来访事由" prop="visitReason">
          <el-input v-model.trim="form.visitReason" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="请简要说明来访事由" />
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
import { listVisitors, submitVisitor, cancelVisitor, listStays } from '@/api'
import { recordStatusMap, labelOf, tagTypeOf, optionsOf } from '@/utils/dict'
import { formatDateTime } from '@/utils/format'

const loading = ref(false)
const submitting = ref(false)
const dialogVisible = ref(false)
const formRef = ref()
const visitors = ref([])
const activeStays = ref([])
const keyword = ref('')
const statusFilter = ref('')
const pageNum = ref(1)
const pageSize = ref(10)
const statusOptions = optionsOf(recordStatusMap)
const form = reactive({ stayId: '', visitorName: '', visitorPhone: '', expectedArriveAt: '', visitReason: '' })

const rules = {
  stayId: [{ required: true, message: '请选择关联房屋', trigger: 'change' }],
  visitorName: [{ required: true, message: '请输入访客姓名', trigger: 'blur' }],
  visitorPhone: [
    { required: true, message: '请输入联系电话', trigger: 'blur' },
    { min: 6, max: 20, message: '联系电话长度应为 6 至 20 位', trigger: 'blur' }
  ],
  expectedArriveAt: [{ required: true, message: '请选择预计到访时间', trigger: 'change' }],
  visitReason: [{ required: true, message: '请填写来访事由', trigger: 'blur' }]
}

const filteredVisitors = computed(() => {
  const search = keyword.value.trim().toLowerCase()
  return visitors.value.filter(item => {
    const statusMatched = !statusFilter.value || item.recordStatus === statusFilter.value
    const text = [item.visitorName, item.visitorPhone, item.buildingName, item.roomNumber, item.visitReason].filter(Boolean).join(' ').toLowerCase()
    return statusMatched && (!search || text.includes(search))
  })
})
const pagedVisitors = computed(() => {
  const start = (pageNum.value - 1) * pageSize.value
  return filteredVisitors.value.slice(start, start + pageSize.value)
})

function normalizeList(result) {
  if (Array.isArray(result)) return result
  return Array.isArray(result?.list) ? result.list : []
}
function statusCount(status) {
  return visitors.value.filter(item => item.recordStatus === status).length
}
function roomLabel(row) {
  return [row.buildingName, row.roomNumber].filter(Boolean).join(' · ') || '-'
}
function stayLabel(stay) {
  return [stay.buildingName, stay.roomNumber].filter(Boolean).join(' · ') || `入住记录 #${stay.id}`
}
function resetFilters() {
  keyword.value = ''
  statusFilter.value = ''
  pageNum.value = 1
}
function disabledPastDate(date) {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  return date.getTime() < today.getTime()
}
function resetForm() {
  Object.assign(form, { stayId: '', visitorName: '', visitorPhone: '', expectedArriveAt: '', visitReason: '' })
  formRef.value?.clearValidate()
}
function openCreateDialog() {
  if (!activeStays.value.length) {
    ElMessage.warning('当前没有可用的入住记录，暂不能登记访客')
    return
  }
  resetForm()
  if (activeStays.value.length === 1) form.stayId = activeStays.value[0].id
  dialogVisible.value = true
}

async function loadData() {
  loading.value = true
  const [visitorResult, stayResult] = await Promise.allSettled([
    listVisitors(),
    listStays({ stayStatus: 'ACTIVE' })
  ])
  if (visitorResult.status === 'fulfilled') {
    visitors.value = normalizeList(visitorResult.value)
  } else {
    ElMessage.error(visitorResult.reason?.message || '访客记录加载失败')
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
  submitting.value = true
  try {
    await submitVisitor({
      stayId: form.stayId,
      visitorName: form.visitorName,
      visitorPhone: form.visitorPhone,
      expectedArriveAt: form.expectedArriveAt,
      visitReason: form.visitReason
    })
    ElMessage.success('访客登记已提交')
    dialogVisible.value = false
    await loadData()
  } catch (error) {
    ElMessage.error(error?.message || '访客登记提交失败')
  } finally {
    submitting.value = false
  }
}

async function handleCancel(row) {
  try {
    await ElMessageBox.confirm(`确定取消访客「${row.visitorName || ''}」的登记吗？`, '取消访客登记', {
      confirmButtonText: '确认取消', cancelButtonText: '暂不取消', type: 'warning'
    })
    await cancelVisitor(row.id)
    ElMessage.success('访客登记已取消')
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
.visitor-form { padding: 0 2px; }
.form-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
.full-width { width: 100%; }
@media (max-width: 900px) { .stat-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
@media (max-width: 640px) { .page-heading, .section-heading { align-items: flex-start; flex-direction: column; } .heading-actions { width: 100%; } .filter-bar { flex-wrap: wrap; } .search-input { max-width: none; width: 100%; } .pagination-wrap { align-items: flex-start; flex-direction: column; } .form-grid { grid-template-columns: 1fr; gap: 0; } }
</style>
