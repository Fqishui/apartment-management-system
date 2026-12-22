<template>
  <div class="page visitor-page">
    <section class="hero">
      <img
        v-if="heroImageOk"
        class="hero-img"
        src="/images/life/visitor.jpg"
        alt="小区大门访客岗亭"
        @error="heroImageOk = false"
      />
      <div class="hero-veil" aria-hidden="true"></div>

      <div class="hero-inner">
        <p class="hero-eyebrow">VISITOR SERVICES</p>
        <h2 class="hero-title">访客管理</h2>
        <p class="hero-desc">
          提前登记来访亲友信息，物业可在岗亭快速核验，访客到门口不用再逐项确认。
        </p>

        <div class="hero-stats">
          <div class="hero-stat">
            <b>{{ visitors.length }}</b>
            <span>访客登记</span>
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
          登记访客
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
      description="入住办理完成后即可登记访客，当前仅可查看历史登记记录。"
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

        <span class="filter-count">共 <b>{{ filteredVisitors.length }}</b> 条记录</span>
      </div>

      <div class="filter-bottom">
        <el-input
          v-model="keyword"
          clearable
          placeholder="搜索访客姓名、电话或房屋"
          :prefix-icon="Search"
          class="keyword-input"
        />
        <el-button @click="resetFilters">重置筛选</el-button>
      </div>
    </section>

    <div v-loading="loading" class="visitor-body">
      <div v-if="pagedVisitors.length" class="visitor-grid">
        <article v-for="row in pagedVisitors" :key="row.id" class="visitor-card">
          <div class="card-cover">
            <img src="/images/life/visitor.jpg" :alt="`${row.visitorName || '访客'}登记配图`" loading="lazy" />
            <span class="cover-tag">访客登记</span>
          </div>

          <div class="card-main">
            <div class="card-top">
              <div class="card-heading">
                <p class="card-eyebrow">VISITOR · 记录 #{{ row.id }}</p>
                <h3 class="card-title">{{ row.visitorName || '-' }}</h3>
                <p class="card-phone">{{ row.visitorPhone || '未填写联系电话' }}</p>
              </div>

              <span class="state-badge" :class="`is-${badgeTone(row.recordStatus)}`">
                <i class="state-dot" aria-hidden="true"></i>
                {{ labelOf(recordStatusMap, row.recordStatus) }}
              </span>
            </div>

            <div class="card-meta">
              <div class="meta-cell">
                <span class="meta-label">来访房屋</span>
                <span class="meta-value">{{ roomLabel(row) }}</span>
              </div>
              <div class="meta-cell">
                <span class="meta-label">预计到访</span>
                <span class="meta-value">{{ formatDateTime(row.expectedArriveAt) }}</span>
              </div>
            </div>

            <div class="card-reason">
              <span class="reason-label">来访事由</span>
              <span class="reason-text">{{ row.visitReason || '未填写来访事由' }}</span>
            </div>

            <div class="card-foot">
              <span class="foot-note">核验状态由物业在岗亭确认</span>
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
          <el-icon><UserFilled /></el-icon>
        </div>
        <p class="empty-title">暂无访客登记记录</p>
        <p class="empty-desc">登记来访亲友后，这里会显示预计到访时间与物业核验状态。</p>
        <div class="empty-actions">
          <el-button type="primary" :disabled="activeStays.length === 0" @click="openCreateDialog">
            登记访客
          </el-button>
        </div>
      </div>

      <section v-if="filteredVisitors.length" class="panel pagination-panel">
        <span class="pagination-note">共 {{ filteredVisitors.length }} 条记录</span>
        <el-pagination
          v-model:current-page="pageNum"
          v-model:page-size="pageSize"
          :page-sizes="[5, 10, 20]"
          :total="filteredVisitors.length"
          layout="sizes, prev, pager, next, jumper"
        />
      </section>
    </div>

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
import { Plus, Refresh, Search, UserFilled } from '@element-plus/icons-vue'
import { listVisitors, submitVisitor, cancelVisitor, listStays } from '@/api'
import { recordStatusMap, labelOf } from '@/utils/dict'
import { formatDateTime } from '@/utils/format'

const loading = ref(false)
const submitting = ref(false)
const dialogVisible = ref(false)
const heroImageOk = ref(true)
const formRef = ref()
const visitors = ref([])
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
.visitor-page {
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
  background: linear-gradient(135deg, #3a4436, #5f6f52);
  box-shadow: 0 14px 30px rgba(34, 42, 30, 0.18);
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
  background: linear-gradient(100deg, rgba(22, 28, 20, 0.88) 0%, rgba(30, 38, 26, 0.64) 46%, rgba(30, 38, 26, 0.24) 100%);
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

/* 访客卡片 */
.visitor-body {
  min-height: 160px;
}

.visitor-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(430px, 1fr));
  gap: 16px;
}

.visitor-card {
  display: flex;
  overflow: hidden;
  gap: 0;
  border: 1px solid rgba(31, 45, 61, 0.07);
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 4px 16px rgba(28, 42, 68, 0.05);
  transition: transform 0.22s ease, border-color 0.22s ease, box-shadow 0.22s ease;
}

.visitor-card:hover {
  transform: translateY(-2px);
  border-color: rgba(224, 124, 53, 0.22);
  box-shadow: 0 12px 26px rgba(28, 42, 68, 0.1);
}

.card-cover {
  position: relative;
  flex: 0 0 150px;
  width: 150px;
  overflow: hidden;
  background: linear-gradient(135deg, #e7ecdf, #ccd7c4);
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
  background: rgba(20, 26, 16, 0.52);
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
  margin: 0 0 3px;
  color: #a3acba;
  font-size: 11px;
  letter-spacing: 1.2px;
}

.card-title {
  overflow: hidden;
  margin: 0;
  color: var(--ink);
  font-size: 17px;
  font-weight: 650;
  line-height: 1.35;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.card-phone {
  margin: 3px 0 0;
  color: var(--ink-soft);
  font-size: 12.5px;
  letter-spacing: 0.2px;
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

.card-reason {
  display: flex;
  min-width: 0;
  gap: 8px;
  font-size: 12.5px;
  line-height: 1.6;
}

.reason-label {
  flex-shrink: 0;
  color: #8b96a6;
}

.reason-text {
  overflow: hidden;
  color: #4c586a;
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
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

.visitor-form {
  padding: 0 2px;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.full-width {
  width: 100%;
}

@media (max-width: 1024px) {
  .visitor-grid {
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

  .visitor-card {
    flex-direction: column;
  }

  .card-cover {
    flex-basis: auto;
    width: 100%;
    aspect-ratio: 16 / 7;
  }

  .form-grid {
    grid-template-columns: 1fr;
    gap: 0;
  }
}
</style>
