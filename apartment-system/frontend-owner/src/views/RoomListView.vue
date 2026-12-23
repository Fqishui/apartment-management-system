<template>
  <div class="page room-page">
    <section class="hero">
      <img
        v-if="heroImageOk"
        class="hero-img"
        src="/images/rooms/room-6.jpg"
        alt="公寓楼栋与庭院"
        @error="heroImageOk = false"
      />
      <div class="hero-veil" aria-hidden="true"></div>

      <div class="hero-inner">
        <p class="hero-eyebrow">RESIDENCE · 业主选房</p>
        <h2 class="hero-title">房源中心</h2>
        <p class="hero-desc">
          从楼栋、户型到采光，挑一套合心意的房子；选中后线上提交入住申请，
          物业审批通过即可拎包入住。
        </p>
      </div>

      <el-button class="hero-refresh" :icon="Refresh" :loading="loading" @click="load">
        刷新房源
      </el-button>
    </section>

    <!-- 房源中心内嵌两个视图：在租房源与智能推荐，不再作为两个独立菜单 -->
    <div class="center-tabs" role="tablist" aria-label="房源中心视图">
      <button
        type="button"
        role="tab"
        class="center-tab"
        :class="{ active: tab === 'rooms' }"
        :aria-selected="tab === 'rooms'"
        @click="switchTab('rooms')"
      >
        在租房源
      </button>
      <button
        type="button"
        role="tab"
        class="center-tab"
        :class="{ active: tab === 'recommend' }"
        :aria-selected="tab === 'recommend'"
        @click="switchTab('recommend')"
      >
        智能推荐
      </button>
    </div>

    <div v-show="tab === 'rooms'" class="center-body">

    <el-alert
      v-if="auth.auditStatus !== 'APPROVED'"
      class="audit-alert"
      type="warning"
      :closable="false"
      show-icon
      title="账号尚未通过审核"
      description="审核通过后才能提交入住申请，当前可以浏览房源信息。"
    />

    <section class="panel filter-panel">
      <div class="filter-top">
        <div class="pills" role="group" aria-label="按楼宇筛选">
          <button
            type="button"
            class="pill"
            :class="{ active: query.buildingId === '' }"
            @click="selectBuilding('')"
          >
            全部楼宇
          </button>
          <button
            v-for="item in buildings"
            :key="item.id"
            type="button"
            class="pill"
            :class="{ active: query.buildingId === item.id }"
            @click="selectBuilding(item.id)"
          >
            {{ item.buildingName }}
          </button>
        </div>

        <span class="filter-count">共 <b>{{ total }}</b> 套房源</span>
      </div>

      <div class="filter-bottom">
        <el-select
          v-model="query.useStatus"
          placeholder="全部状态"
          clearable
          class="status-select"
          @change="handleSearch"
        >
          <el-option label="空置" value="VACANT" />
          <el-option label="已入住" value="OCCUPIED" />
        </el-select>

        <el-input
          v-model="query.keyword"
          placeholder="搜索房间号或户型"
          clearable
          class="keyword-input"
          @keyup.enter="handleSearch"
        />

        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </div>
    </section>

    <section class="result-panel">
      <div v-if="loading" class="room-grid">
        <RoomSkeleton v-for="item in 6" :key="item" />
      </div>

      <div v-else-if="!list.length" class="empty-block">
        <div class="empty-icon">
          <el-icon><House /></el-icon>
        </div>
        <p class="empty-title">没有找到符合条件的房源</p>
        <p class="empty-desc">试试放宽筛选条件，或者先看看全部空置房源。</p>
        <div class="empty-actions">
          <el-button type="primary" @click="showVacantOnly">只看空置房源</el-button>
          <el-button @click="selectBuilding('')">不限楼宇</el-button>
          <el-button @click="handleReset">重置筛选</el-button>
        </div>
      </div>

      <div v-else class="room-grid">
        <RoomCard v-for="row in list" :key="row.id" :room="row">
          <template #footer>
            <el-button link type="primary" class="detail-link" @click="openDetail(row)">
              查看详情
            </el-button>

            <el-tooltip
              :disabled="canApply(row)"
              :content="applyDisabledReason(row)"
              placement="top"
            >
              <span class="apply-wrap">
                <el-button
                  type="primary"
                  size="small"
                  :disabled="!canApply(row)"
                  @click="openApply(row)"
                >
                  申请入住
                </el-button>
              </span>
            </el-tooltip>
          </template>
        </RoomCard>
      </div>

      <div v-if="!loading && list.length" class="pager">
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
    </section>
    </div>

    <RecommendView v-if="tab === 'recommend'" embedded />

    <el-drawer v-model="detailVisible" title="房源详情" size="440px">
      <div v-if="currentRoom && detail" class="detail">
        <div class="detail-cover">
          <img
            v-if="detailImageOk"
            :src="detail.image"
            :alt="detail.title"
            @error="detailImageOk = false"
          />
          <span class="detail-badge" :class="`is-${detail.badge.tone}`">
            {{ detail.badge.label }}
          </span>
        </div>

        <h3 class="detail-title">{{ detail.title }}</h3>
        <p class="detail-blurb">{{ detail.blurb }}</p>

        <div class="detail-stats">
          <div class="stat">
            <span class="stat-value">{{ detail.area }}</span>
            <span class="stat-label">面积 ㎡</span>
          </div>
          <div class="stat is-rent">
            <span class="stat-value">¥{{ formatAmount(detail.rent) }}</span>
            <span class="stat-label">月租 元/月</span>
          </div>
          <div class="stat">
            <span class="stat-value is-text">{{ detail.layoutName }}</span>
            <span class="stat-label">户型</span>
          </div>
        </div>

        <div class="detail-tags">
          <span v-for="tag in detail.tags" :key="tag" class="detail-tag">{{ tag }}</span>
        </div>

        <el-descriptions :column="1" border class="detail-desc">
          <el-descriptions-item label="所属楼栋">
            {{ currentRoom.buildingName || '-' }}
          </el-descriptions-item>

          <el-descriptions-item label="房间号">
            {{ currentRoom.roomNumber || '-' }}
          </el-descriptions-item>

          <el-descriptions-item label="户型说明">
            {{ currentRoom.layoutDesc || '-' }}
          </el-descriptions-item>

          <el-descriptions-item label="房源状态">
            <el-tag
              :type="tagTypeOf(roomStatusMap, currentRoom.useStatus)"
              effect="light"
              size="small"
            >
              {{ labelOf(roomStatusMap, currentRoom.useStatus) }}
            </el-tag>
          </el-descriptions-item>

          <el-descriptions-item label="房源说明">
            {{ currentRoom.publicDesc || '-' }}
          </el-descriptions-item>
        </el-descriptions>

        <el-tooltip
          :disabled="canApply(currentRoom)"
          :content="applyDisabledReason(currentRoom)"
          placement="top"
        >
          <span class="detail-apply-wrap">
            <el-button
              type="primary"
              class="detail-apply"
              :disabled="!canApply(currentRoom)"
              @click="openApply(currentRoom)"
            >
              申请入住
            </el-button>
          </span>
        </el-tooltip>
      </div>
    </el-drawer>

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
        提交后由物业审批，审批通过并确认入住后将生成入住记录与凭证。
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
import { computed, onMounted, onBeforeUnmount, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { House, Refresh, Search } from '@element-plus/icons-vue'
import RoomCard from '@/components/RoomCard.vue'
import RoomSkeleton from '@/components/RoomSkeleton.vue'
import RecommendView from '@/views/RecommendView.vue'
import {
  listBuildings,
  pageRooms,
  submitCheckIn,
  getProfile
} from '@/api'
import { useAuthStore } from '@/store/auth'
import { roomStatusMap, labelOf, tagTypeOf } from '@/utils/dict'
import { newRequestKey } from '@/utils/download'
import { describeRoom, formatAmount } from '@/utils/roomDisplay'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()

// 视图切换：在租房源 / 智能推荐，状态同步到地址栏便于分享与返回
const tab = ref(route.query.tab === 'recommend' ? 'recommend' : 'rooms')

function switchTab(next) {
  tab.value = next
  router.replace({
    path: '/rooms',
    query: next === 'recommend' ? { tab: 'recommend' } : {}
  })
}

watch(
  () => route.query.tab,
  value => {
    const next = value === 'recommend' ? 'recommend' : 'rooms'
    if (next !== tab.value) {
      tab.value = next
    }
  }
)

const buildings = ref([])
const list = ref([])
const total = ref(0)
const loading = ref(false)
const heroImageOk = ref(true)

const query = reactive({
  buildingId: '',
  useStatus: '',
  keyword: '',
  pageNum: 1,
  pageSize: 10
})

const detailVisible = ref(false)
const currentRoom = ref(null)
const detailImageOk = ref(true)
const detail = computed(() => (currentRoom.value ? describeRoom(currentRoom.value) : null))

const applyVisible = ref(false)
const applyRemark = ref('')
const submitting = ref(false)

let listRequestId = 0

function canApply(row) {
  return Boolean(
    row &&
    row.useStatus === 'VACANT' &&
    auth.auditStatus === 'APPROVED'
  )
}

function applyDisabledReason(row) {
  if (!row || row.useStatus !== 'VACANT') {
    return '仅空置房源可以申请入住'
  }

  if (auth.auditStatus !== 'APPROVED') {
    return '账号审核通过后才能提交入住申请'
  }

  return ''
}

async function load() {
  const requestId = ++listRequestId
  loading.value = true

  try {
    const params = {
      pageNum: query.pageNum,
      pageSize: query.pageSize
    }

    if (query.buildingId !== '' && query.buildingId !== null) {
      params.buildingId = query.buildingId
    }

    if (query.useStatus) {
      params.useStatus = query.useStatus
    }

    if (query.keyword.trim()) {
      params.keyword = query.keyword.trim()
    }

    const result = await pageRooms(params)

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

async function loadBuildings() {
  try {
    const result = await listBuildings()
    buildings.value = Array.isArray(result) ? result : []
  } catch (e) {
    buildings.value = []
  }
}

/**
 * 刷新账号审核状态，避免物业已经通过审核，
 * 但前端仍使用登录时旧状态的问题。
 */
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

function handleSearch() {
  query.pageNum = 1
  load()
}

function handleReset() {
  query.buildingId = ''
  query.useStatus = ''
  query.keyword = ''
  query.pageNum = 1
  load()
}

function handlePageSizeChange() {
  query.pageNum = 1
  load()
}

/** 楼宇胶囊按钮：切换楼宇时回到第一页重新查询 */
function selectBuilding(buildingId) {
  if (query.buildingId === buildingId) return

  query.buildingId = buildingId
  handleSearch()
}

/** 空结果提示：直接切到空置房源 */
function showVacantOnly() {
  query.useStatus = 'VACANT'
  query.keyword = ''
  handleSearch()
}

function openDetail(row) {
  currentRoom.value = row
  detailImageOk.value = true
  detailVisible.value = true
}

function openApply(row) {
  if (!canApply(row)) {
    ElMessage.warning(applyDisabledReason(row))
    return
  }

  currentRoom.value = row
  applyRemark.value = ''
  applyVisible.value = true
}

async function submitApply() {
  if (!currentRoom.value || submitting.value) return

  if (!canApply(currentRoom.value)) {
    ElMessage.warning(applyDisabledReason(currentRoom.value))
    return
  }

  submitting.value = true

  try {
    await submitCheckIn({
      roomId: currentRoom.value.id,
      remark: applyRemark.value,
      requestKey: newRequestKey('pc-in')
    })

    ElMessage.success('入住申请已提交，请等待物业审批')
    applyVisible.value = false
    detailVisible.value = false
    router.push('/applications')
  } catch (e) {
    // 请求拦截器统一处理错误提示。
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  await Promise.all([
    loadBuildings(),
    load(),
    refreshProfile()
  ])
})

onBeforeUnmount(() => {
  listRequestId += 1
})
</script>

<style scoped>
/* 房源中心内的视图切换：胶囊式页签 */
.center-tabs {
  display: inline-flex;
  gap: 6px;
  margin: 18px 0 4px;
  padding: 5px;
  border-radius: 999px;
  background: #fff;
  border: 1px solid rgba(224, 124, 53, 0.16);
  box-shadow: 0 6px 18px rgba(63, 45, 28, 0.06);
}

.center-tab {
  height: 34px;
  padding: 0 20px;
  border: none;
  border-radius: 999px;
  background: transparent;
  color: #6f7b8c;
  font-size: 13.5px;
  font-weight: 500;
  cursor: pointer;
  transition: background 0.16s ease, color 0.16s ease;
}

.center-tab:hover {
  color: #c1662a;
}

.center-tab.active {
  background: linear-gradient(135deg, #e78f4a, #d4702c);
  color: #fff;
  font-weight: 600;
  box-shadow: 0 6px 14px rgba(212, 112, 44, 0.28);
}

.center-body {
  min-width: 0;
}

.room-page {
  --warm: #e07c35;
  --warm-soft: #fdf3e9;
  --ink: #20262f;
  --ink-soft: #6f7b8c;
}

/* 顶部横幅 */
.hero {
  position: relative;
  display: flex;
  flex-direction: column;
  justify-content: center;
  height: 160px;
  margin-bottom: 16px;
  padding: 0 28px;
  overflow: hidden;
  border-radius: 16px;
  background: linear-gradient(120deg, #243447, #3d5a73);
}

.hero-img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center 62%;
}

.hero-veil {
  position: absolute;
  inset: 0;
  background: linear-gradient(
    96deg,
    rgba(16, 26, 47, 0.88) 4%,
    rgba(16, 26, 47, 0.64) 44%,
    rgba(16, 26, 47, 0.14) 80%
  );
}

.hero-inner {
  position: relative;
  max-width: 620px;
  color: #fff;
}

.hero-eyebrow {
  margin: 0 0 6px;
  color: rgba(255, 255, 255, 0.62);
  font-size: 11px;
  letter-spacing: 2.4px;
}

.hero-title {
  margin: 0 0 6px;
  font-size: 24px;
  font-weight: 650;
  letter-spacing: 0.4px;
}

.hero-desc {
  margin: 0;
  color: rgba(255, 255, 255, 0.78);
  font-size: 13px;
  line-height: 1.7;
}

.hero-refresh {
  position: absolute;
  right: 24px;
  bottom: 20px;
  --el-button-bg-color: rgba(255, 255, 255, 0.16);
  --el-button-border-color: rgba(255, 255, 255, 0.34);
  --el-button-text-color: #fff;
  --el-button-hover-bg-color: rgba(255, 255, 255, 0.28);
  --el-button-hover-border-color: rgba(255, 255, 255, 0.52);
  --el-button-hover-text-color: #fff;
  backdrop-filter: blur(6px);
}

.audit-alert {
  margin-bottom: 16px;
}

/* 筛选区 */
.filter-panel {
  margin-bottom: 16px;
}

.filter-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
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

.filter-bottom {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px dashed rgba(31, 45, 61, 0.08);
}

.status-select {
  width: 136px;
}

.keyword-input {
  width: 240px;
}

/* 卡片网格 */
.room-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

/* 空结果 */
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
  color: var(--ink-soft);
  font-size: 13px;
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

.detail-link {
  font-size: 13px;
}

/* 详情抽屉 */
.detail-cover {
  position: relative;
  margin-bottom: 14px;
  overflow: hidden;
  border-radius: 12px;
  aspect-ratio: 16 / 10;
  background: linear-gradient(135deg, #f2e7d9, #dbe4ef);
}

.detail-cover img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.detail-badge {
  position: absolute;
  top: 10px;
  left: 10px;
  padding: 4px 10px;
  border-radius: 999px;
  color: #fff;
  font-size: 12px;
  font-weight: 600;
}

.detail-badge.is-vacant {
  background: linear-gradient(135deg, #43b379, #2f9660);
}

.detail-badge.is-occupied {
  background: rgba(43, 56, 78, 0.78);
}

.detail-badge.is-disabled {
  background: rgba(120, 128, 140, 0.8);
}

.detail-title {
  margin: 0 0 6px;
  color: var(--ink);
  font-size: 19px;
  font-weight: 650;
}

.detail-blurb {
  margin: 0 0 14px;
  color: #5d6878;
  font-size: 13px;
  line-height: 1.75;
}

.detail-stats {
  display: flex;
  margin-bottom: 12px;
  padding: 12px 14px;
  border-radius: 12px;
  background: #fbf8f4;
}

.detail-stats .stat {
  min-width: 0;
  flex: 1;
}

.detail-stats .stat + .stat {
  padding-left: 12px;
  border-left: 1px solid rgba(31, 45, 61, 0.08);
}

.detail-stats .stat-value {
  display: block;
  overflow: hidden;
  color: #2a313b;
  font-size: 17px;
  font-weight: 650;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.detail-stats .stat-value.is-text {
  font-size: 15px;
}

.detail-stats .stat.is-rent .stat-value {
  color: var(--warm);
}

.detail-stats .stat-label {
  display: block;
  margin-top: 3px;
  color: #8b96a6;
  font-size: 11px;
}

.detail-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 16px;
}

.detail-tag {
  padding: 3px 9px;
  border: 1px solid rgba(224, 124, 53, 0.14);
  border-radius: 6px;
  background: #fdf6ee;
  color: #a1703f;
  font-size: 12px;
}

.detail-desc {
  margin-bottom: 18px;
}

.detail-apply-wrap {
  display: block;
}

.detail-apply {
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

@media (max-width: 1280px) {
  .room-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 760px) {
  .room-grid {
    grid-template-columns: 1fr;
  }

  .hero {
    height: auto;
    min-height: 160px;
    padding: 20px;
  }

  .hero-refresh {
    position: static;
    align-self: flex-start;
    margin-top: 14px;
  }

  .filter-bottom :deep(.el-select),
  .filter-bottom :deep(.el-input) {
    width: 100%;
    max-width: 100%;
  }

  .pager {
    overflow-x: auto;
  }
}
</style>
