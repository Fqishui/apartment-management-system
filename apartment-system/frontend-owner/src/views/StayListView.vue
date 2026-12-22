<template>
  <div class="page stay-page">
    <div class="page-head">
      <div>
        <h2 class="page-title">我的入住</h2>
        <p class="page-desc">查看入住记录、下载入住凭证，入住中的房源可直接发起退房申请。</p>
      </div>
      <el-button :icon="Refresh" :loading="loading" @click="loadAll">刷新</el-button>
    </div>

    <section class="panel filter-panel">
      <div class="filter-top">
        <div class="pills" role="group" aria-label="按入住状态筛选">
          <button
            v-for="item in filterOptions"
            :key="item.value"
            type="button"
            class="pill"
            :class="{ active: filter === item.value }"
            @click="selectFilter(item.value)"
          >
            {{ item.label }}
          </button>
        </div>

        <span class="filter-count">共 <b>{{ stays.length }}</b> 条记录</span>
      </div>
    </section>

    <div v-loading="loading" class="stay-body">
      <section v-if="activeStays.length" class="stay-section">
        <header class="section-head">
          <h3 class="section-title">当前入住</h3>
          <span class="section-note">{{ activeStays.length }} 套在住</span>
        </header>

        <div class="active-list">
          <article v-for="row in activeStays" :key="row.id" class="stay-card">
            <RoomThumb
              class="stay-cover"
              :room-id="row.roomId"
              :alt="roomTitle(row)"
              ratio="16 / 10"
            />

            <div class="stay-main">
              <div class="stay-top">
                <div class="stay-heading">
                  <p class="stay-eyebrow">STAY · 入住记录 #{{ row.id }}</p>
                  <h4 class="stay-title">{{ roomTitle(row) }}</h4>
                </div>

                <span class="state-badge is-active">
                  <i class="state-dot" aria-hidden="true"></i>
                  {{ labelOf(stayStatusMap, row.stayStatus) }}
                </span>
              </div>

              <div class="stay-stats">
                <div class="stat">
                  <span class="stat-value is-warm">{{ daysFrom(row.actualCheckinAt) }}</span>
                  <span class="stat-label">入住天数</span>
                </div>
                <div class="stat">
                  <span class="stat-value is-text">{{ formatDateTime(row.actualCheckinAt) }}</span>
                  <span class="stat-label">入住时间</span>
                </div>
                <div class="stat">
                  <span class="stat-value is-text" :class="voucherTone(row.voucherStatus)">
                    {{ labelOf(voucherStatusMap, row.voucherStatus) }}
                  </span>
                  <span class="stat-label">入住凭证</span>
                </div>
              </div>

              <div class="stay-foot">
                <span class="voucher-code">
                  {{ row.voucherCode ? `凭证编号 ${row.voucherCode}` : '凭证待生成' }}
                </span>

                <div class="foot-actions">
                  <el-tag
                    v-if="pendingCheckout[String(row.roomId)]"
                    :type="
                      pendingCheckout[String(row.roomId)].applicationStatus === 'APPROVED'
                        ? 'success'
                        : 'warning'
                    "
                    effect="light"
                    size="small"
                  >
                    {{
                      pendingCheckout[String(row.roomId)].applicationStatus === 'APPROVED'
                        ? '退房待办结'
                        : '退房审核中'
                    }}
                  </el-tag>

                  <el-button
                    v-if="row.voucherStatus === 'VALID'"
                    type="primary"
                    size="small"
                    :loading="downloadingId === row.id"
                    @click="handleDownload(row)"
                  >
                    下载凭证
                  </el-button>

                  <el-button
                    v-if="row.stayStatus === 'ACTIVE' && !pendingCheckout[String(row.roomId)]"
                    size="small"
                    @click="openCheckout(row)"
                  >
                    申请退房
                  </el-button>
                </div>
              </div>
            </div>
          </article>
        </div>
      </section>

      <section v-if="closedStays.length" class="stay-section">
        <header class="section-head">
          <h3 class="section-title">历史入住</h3>

          <button type="button" class="collapse" @click="historyOpen = !historyOpen">
            {{ historyOpen ? '收起' : '展开' }} {{ closedStays.length }} 条
            <el-icon class="collapse-icon" :class="{ 'is-folded': !historyOpen }">
              <ArrowDown />
            </el-icon>
          </button>
        </header>

        <div v-show="historyOpen" class="history-list">
          <article v-for="row in closedStays" :key="row.id" class="history-card">
            <RoomThumb
              class="history-cover"
              :room-id="row.roomId"
              :alt="roomTitle(row)"
              ratio="4 / 3"
            />

            <div class="history-main">
              <div class="history-top">
                <span class="history-title">{{ roomTitle(row) }}</span>
                <span class="state-badge is-closed">{{ labelOf(stayStatusMap, row.stayStatus) }}</span>
              </div>

              <div class="history-meta">
                <span>入住 {{ formatDateTime(row.actualCheckinAt) }}</span>
                <span class="meta-dot" aria-hidden="true"></span>
                <span>退房 {{ formatDateTime(row.actualCheckoutAt) }}</span>
              </div>
            </div>

            <div class="history-side">
              <el-button
                v-if="row.voucherStatus === 'VALID'"
                link
                type="primary"
                :loading="downloadingId === row.id"
                @click="handleDownload(row)"
              >
                下载凭证
              </el-button>
            </div>
          </article>
        </div>
      </section>

      <div v-if="!loading && stays.length === 0" class="empty-block">
        <div class="empty-icon">
          <el-icon><House /></el-icon>
        </div>
        <p class="empty-title">暂无入住记录</p>
        <p class="empty-desc">入住生效后，这里会显示房源实景、在住天数与入住凭证。</p>
      </div>
    </div>

    <el-dialog v-model="checkoutVisible" title="申请退房" width="480px">
      <div class="checkout-tip">
        <div class="cell-main">
          {{ currentStay?.buildingName || '公寓' }} · {{ currentStay?.roomNumber || '-' }}
        </div>
        <div class="cell-sub">
          入住时间：{{ formatDateTime(currentStay?.actualCheckinAt) }}
        </div>
      </div>

      <el-form label-position="top">
        <el-form-item label="退房说明">
          <el-input
            v-model="checkoutRemark"
            type="textarea"
            :rows="3"
            maxlength="255"
            show-word-limit
            placeholder="可填写预计退房时间或退房原因（选填）"
          />
        </el-form-item>
      </el-form>

      <div class="dialog-tip">
        提交后需物业审批，审批通过后还需物业办结，入住状态才会变更。
      </div>

      <template #footer>
        <el-button @click="checkoutVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitCheckout">
          提交申请
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { ArrowDown, House, Refresh } from '@element-plus/icons-vue'
import RoomThumb from '@/components/RoomThumb.vue'
import {
  listStays,
  pageApplications,
  downloadVoucher,
  submitCheckOut
} from '@/api'
import {
  stayStatusMap,
  voucherStatusMap,
  labelOf
} from '@/utils/dict'
import { daysFrom, formatDateTime } from '@/utils/format'
import { saveBlobResponse, newRequestKey } from '@/utils/download'

const filterOptions = [
  { label: '全部', value: '' },
  { label: '入住中', value: 'ACTIVE' },
  { label: '已退房', value: 'CLOSED' }
]

const stays = ref([])
const filter = ref('')
const loading = ref(false)
const downloadingId = ref(null)
const historyOpen = ref(true)

/**
 * roomId -> 退房申请
 * 申请列表真实字段包含 roomId，不包含 relatedStayId。
 * SUBMITTED 表示审核中，APPROVED 表示已审批但尚未办结。
 */
const pendingCheckout = ref({})

const checkoutVisible = ref(false)
const checkoutRemark = ref('')
const currentStay = ref(null)
const submitting = ref(false)

const activeStays = computed(() => stays.value.filter((row) => row.stayStatus === 'ACTIVE'))
const closedStays = computed(() => stays.value.filter((row) => row.stayStatus !== 'ACTIVE'))

function roomTitle(row) {
  return `${row?.buildingName || '公寓'} · ${row?.roomNumber || '-'}`
}

function voucherTone(status) {
  return status === 'VALID' ? 'is-valid' : 'is-invalid'
}

function selectFilter(value) {
  if (filter.value === value) return

  filter.value = value
  loadStays()
}

async function loadStays() {
  try {
    const result = await listStays(filter.value ? { stayStatus: filter.value } : {})
    stays.value = Array.isArray(result) ? result : []
  } catch (e) {
    stays.value = []
  }
}

/**
 * 分页读取退房申请，避免固定读取第一页导致历史申请遗漏。
 * 这里只保留当前仍未完成的退房申请。
 */
async function loadPendingCheckout() {
  const pageSize = 50
  let pageNum = 1
  let total = 0
  const applications = []

  try {
    do {
      const result = await pageApplications({
        applicationType: 'CHECK_OUT',
        pageNum,
        pageSize
      })

      const list = Array.isArray(result?.list) ? result.list : []
      applications.push(...list)
      total = Number(result?.total || 0)

      if (list.length === 0 || list.length < pageSize) break
      pageNum += 1
    } while (applications.length < total)

    const map = {}

    applications.forEach(item => {
      if (
        item.roomId !== null &&
        item.roomId !== undefined &&
        ['SUBMITTED', 'APPROVED'].includes(item.applicationStatus)
      ) {
        const key = String(item.roomId)
        const previous = map[key]

        const currentTime = new Date(item.updatedAt || item.submittedAt || 0).getTime()
        const previousTime = previous
          ? new Date(previous.updatedAt || previous.submittedAt || 0).getTime()
          : -1

        if (!previous || currentTime >= previousTime) {
          map[key] = item
        }
      }
    })

    pendingCheckout.value = map
  } catch (e) {
    // 申请查询失败时不阻断入住记录展示。
    pendingCheckout.value = {}
  }
}

async function loadAll() {
  loading.value = true
  try {
    await Promise.all([loadStays(), loadPendingCheckout()])
  } finally {
    loading.value = false
  }
}

async function handleDownload(row) {
  if (downloadingId.value !== null) return

  downloadingId.value = row.id
  try {
    const response = await downloadVoucher(row.id)
    const filename = saveBlobResponse(
      response,
      `入住凭证-${row.voucherCode || row.id}.html`
    )
    ElMessage.success(`已开始下载：${filename}`)
  } catch (e) {
    // 请求拦截器统一处理错误提示。
  } finally {
    downloadingId.value = null
  }
}

function openCheckout(row) {
  if (row.stayStatus !== 'ACTIVE') {
    ElMessage.warning('只有入住中的房屋可以申请退房')
    return
  }

  if (pendingCheckout.value[String(row.roomId)]) {
    ElMessage.warning('该房屋已有未完成的退房申请，请先查看办理进度')
    return
  }

  currentStay.value = row
  checkoutRemark.value = ''
  checkoutVisible.value = true
}

async function submitCheckout() {
  if (!currentStay.value || submitting.value) return

  const stay = currentStay.value

  if (stay.stayStatus !== 'ACTIVE') {
    ElMessage.warning('当前入住记录已不是入住状态，无法提交退房申请')
    return
  }

  if (pendingCheckout.value[String(stay.roomId)]) {
    ElMessage.warning('该房屋已有未完成的退房申请')
    checkoutVisible.value = false
    return
  }

  submitting.value = true
  try {
    await submitCheckOut({
      stayId: stay.id,
      remark: checkoutRemark.value,
      requestKey: newRequestKey('pc-out')
    })

    ElMessage.success('退房申请已提交，请等待物业审批')
    checkoutVisible.value = false
    await loadAll()
  } catch (e) {
    // 请求拦截器统一处理错误提示。
  } finally {
    submitting.value = false
  }
}

onMounted(loadAll)
</script>

<style scoped>
.stay-page {
  --warm: #e07c35;
  --warm-soft: #fdf3e9;
  --ink: #20262f;
  --ink-soft: #6f7b8c;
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
  transition: border-color 0.16s ease, color 0.16s ease, background 0.16s ease,
    box-shadow 0.16s ease;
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

/* 分区 */
.stay-body {
  min-height: 140px;
}

.stay-section + .stay-section {
  margin-top: 22px;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0;
  color: var(--ink);
  font-size: 15px;
  font-weight: 650;
  letter-spacing: 0.2px;
}

.section-title::before {
  width: 3px;
  height: 14px;
  border-radius: 2px;
  background: linear-gradient(180deg, #ef9c56, #dd7433);
  content: '';
}

.section-note {
  color: var(--ink-soft);
  font-size: 12px;
}

.collapse {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 10px;
  border: 1px solid rgba(31, 45, 61, 0.1);
  border-radius: 999px;
  background: #fbfbfc;
  color: #4c586a;
  font-size: 12px;
  cursor: pointer;
  transition: border-color 0.16s ease, color 0.16s ease;
}

.collapse:hover {
  border-color: rgba(224, 124, 53, 0.4);
  color: #b8692c;
}

.collapse-icon {
  transition: transform 0.2s ease;
}

.collapse-icon.is-folded {
  transform: rotate(-90deg);
}

/* 在住大卡 */
.active-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.stay-card {
  display: flex;
  gap: 18px;
  padding: 16px;
  border: 1px solid rgba(31, 45, 61, 0.07);
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 4px 16px rgba(28, 42, 68, 0.05);
  transition: border-color 0.22s ease, box-shadow 0.22s ease;
}

.stay-card:hover {
  border-color: rgba(224, 124, 53, 0.22);
  box-shadow: 0 12px 26px rgba(28, 42, 68, 0.1);
}

.stay-cover {
  flex: 0 0 320px;
  width: 320px;
  align-self: center;
}

.stay-main {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  gap: 12px;
}

.stay-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.stay-heading {
  min-width: 0;
}

.stay-eyebrow {
  margin: 0 0 4px;
  color: #a3acba;
  font-size: 11px;
  letter-spacing: 1.4px;
}

.stay-title {
  overflow: hidden;
  margin: 0;
  color: var(--ink);
  font-size: 19px;
  font-weight: 650;
  line-height: 1.35;
  white-space: nowrap;
  text-overflow: ellipsis;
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

.state-badge.is-active {
  background: #eaf7ef;
  color: #2f8f5b;
}

.state-badge.is-closed {
  background: #f1f4f9;
  color: #6b7a90;
}

.state-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #43b379;
  box-shadow: 0 0 0 3px rgba(67, 179, 121, 0.18);
}

.stay-stats {
  display: flex;
  align-items: flex-end;
  padding: 12px 14px;
  border-radius: 12px;
  background: #fbf8f4;
}

.stat {
  min-width: 0;
  flex: 1;
}

.stat + .stat {
  padding-left: 12px;
  border-left: 1px solid rgba(31, 45, 61, 0.08);
}

.stat-value {
  display: block;
  overflow: hidden;
  color: #2a313b;
  font-size: 18px;
  font-weight: 650;
  line-height: 1.25;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.stat-value.is-warm {
  color: var(--warm);
}

.stat-value.is-text {
  font-size: 14px;
  font-weight: 600;
}

.stat-value.is-valid {
  color: #2f8f5b;
}

.stat-value.is-invalid {
  color: #8b96a6;
}

.stat-label {
  display: block;
  margin-top: 3px;
  color: #8b96a6;
  font-size: 11px;
  letter-spacing: 0.3px;
}

.stay-foot {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: auto;
  padding-top: 12px;
  border-top: 1px dashed rgba(31, 45, 61, 0.1);
}

.voucher-code {
  color: #9aa4b3;
  font-size: 12px;
  letter-spacing: 0.2px;
}

.foot-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.foot-actions :deep(.el-button + .el-button) {
  margin-left: 0;
}

/* 历史入住紧凑卡 */
.history-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.history-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 10px 14px 10px 10px;
  border: 1px solid rgba(31, 45, 61, 0.07);
  border-radius: 14px;
  background: #fff;
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
}

.history-card:hover {
  border-color: rgba(224, 124, 53, 0.18);
  box-shadow: 0 6px 16px rgba(28, 42, 68, 0.06);
}

.history-cover {
  flex: 0 0 104px;
  width: 104px;
}

.history-main {
  min-width: 0;
  flex: 1;
}

.history-top {
  display: flex;
  align-items: center;
  gap: 10px;
}

.history-title {
  overflow: hidden;
  color: var(--ink);
  font-size: 14.5px;
  font-weight: 600;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.history-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-top: 5px;
  color: var(--ink-soft);
  font-size: 12px;
}

.meta-dot {
  width: 3px;
  height: 3px;
  border-radius: 50%;
  background: #c3cad6;
}

.history-side {
  flex-shrink: 0;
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

/* 退房弹窗 */
.checkout-tip {
  padding: 12px 14px;
  border-radius: 10px;
  background: #fbf8f4;
  margin-bottom: 16px;
}

.dialog-tip {
  font-size: 12px;
  color: var(--text-sub);
  line-height: 1.7;
}

@media (max-width: 1080px) {
  .stay-cover {
    flex-basis: 240px;
    width: 240px;
  }
}

@media (max-width: 760px) {
  .stay-card {
    flex-direction: column;
  }

  .stay-cover {
    flex-basis: auto;
    width: 100%;
  }

  .stay-title {
    font-size: 17px;
  }

  .history-cover {
    flex-basis: 84px;
    width: 84px;
  }
}
</style>
