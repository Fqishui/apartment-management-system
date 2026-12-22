<template>
  <div class="page access-page">
    <section class="hero">
      <img
        v-if="heroImageOk"
        class="hero-img"
        src="/images/life/access.jpg"
        alt="单元门门禁读卡器"
        @error="heroImageOk = false"
      />
      <div class="hero-veil" aria-hidden="true"></div>

      <div class="hero-inner">
        <p class="hero-eyebrow">ACCESS MANAGEMENT</p>
        <h2 class="hero-title">门禁授权</h2>
        <p class="hero-desc">
          权限由物业按入住信息配置，有效期与入住保持一致；下方可查看当前账号关联的全部门禁记录。
        </p>

        <div class="hero-stats">
          <div class="hero-stat">
            <b>{{ permissions.length }}</b>
            <span>授权记录</span>
          </div>
          <div class="hero-stat">
            <b class="is-valid">{{ validCount }}</b>
            <span>有效权限</span>
          </div>
          <div class="hero-stat">
            <b class="is-pending">{{ pendingCount }}</b>
            <span>待配置</span>
          </div>
          <div class="hero-stat">
            <b class="is-muted">{{ invalidCount }}</b>
            <span>已失效</span>
          </div>
        </div>
      </div>

      <el-button class="hero-refresh" :icon="Refresh" :loading="loading" @click="loadPermissions">
        刷新数据
      </el-button>
    </section>

    <section class="panel filter-panel">
      <div class="filter-top">
        <div class="pills" role="group" aria-label="按权限状态筛选">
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

        <span class="filter-count">共 <b>{{ filteredPermissions.length }}</b> 条权限</span>
      </div>

      <div class="filter-bottom">
        <el-input
          v-model="keyword"
          clearable
          placeholder="搜索楼栋、房间或门禁区域"
          :prefix-icon="Search"
          class="keyword-input"
        />
        <el-button @click="resetFilters">重置筛选</el-button>
      </div>
    </section>

    <div v-loading="loading" class="access-body">
      <div v-if="filteredPermissions.length" class="access-grid">
        <article v-for="row in filteredPermissions" :key="row.id" class="access-card">
          <div class="card-cover">
            <img :src="coverOf(row)" :alt="row.areaName || '门禁区域'" loading="lazy" />
          </div>

          <div class="card-main">
            <div class="card-top">
              <div class="card-heading">
                <p class="card-eyebrow">ACCESS · 记录 #{{ row.stayId ?? '-' }}</p>
                <h3 class="card-title">{{ row.areaName || scopeLabel(row.accessScope) }}</h3>
              </div>

              <span class="state-badge" :class="`is-${badgeTone(row.permissionStatus)}`">
                <i class="state-dot" aria-hidden="true"></i>
                {{ labelOf(permissionStatusMap, row.permissionStatus) }}
              </span>
            </div>

            <div class="card-meta">
              <div class="meta-cell">
                <span class="meta-label">房源</span>
                <span class="meta-value">{{ roomLabel(row) }}</span>
              </div>
              <div class="meta-cell">
                <span class="meta-label">授权范围</span>
                <span class="meta-value">{{ scopeLabel(row.accessScope) }}</span>
              </div>
            </div>

            <div class="card-times">
              <span>
                <i class="time-dot is-start" aria-hidden="true"></i>
                生效 {{ formatDateTime(row.effectiveAt) }}
              </span>
              <span>
                <i class="time-dot is-end" aria-hidden="true"></i>
                失效 {{ row.expireAt ? formatDateTime(row.expireAt) : '随入住结束' }}
              </span>
            </div>
          </div>
        </article>
      </div>

      <div v-else-if="!loading" class="empty-block">
        <div class="empty-icon">
          <el-icon><Key /></el-icon>
        </div>
        <p class="empty-title">暂无门禁授权记录</p>
        <p class="empty-desc">入住信息确认后，物业会为您配置对应的门禁权限。</p>
      </div>
    </div>

    <section class="notice-strip">
      <div class="notice-mark">!</div>
      <div>
        <strong>门禁权限说明</strong>
        <p>若权限状态长时间显示“待配置”，或实际通行与页面状态不一致，请联系物业服务中心核实。</p>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Key, Refresh, Search } from '@element-plus/icons-vue'
import { listPermissions } from '@/api'
import { permissionStatusMap, labelOf } from '@/utils/dict'
import { formatDateTime } from '@/utils/format'

const loading = ref(false)
const heroImageOk = ref(true)
const permissions = ref([])
const keyword = ref('')
const statusFilter = ref('')

const statusPills = [
  { label: '全部状态', value: '' },
  { label: '有效', value: 'VALID' },
  { label: '待配置', value: 'PENDING' },
  { label: '已失效', value: 'INVALID' }
]

const validCount = computed(() => permissions.value.filter(item => item.permissionStatus === 'VALID').length)
const pendingCount = computed(() => permissions.value.filter(item => item.permissionStatus === 'PENDING').length)
const invalidCount = computed(() => permissions.value.filter(item => item.permissionStatus === 'INVALID').length)

const filteredPermissions = computed(() => {
  const search = keyword.value.trim().toLowerCase()
  return permissions.value.filter(item => {
    const matchedStatus = !statusFilter.value || item.permissionStatus === statusFilter.value
    const text = [item.buildingName, item.roomNumber, item.areaName, item.accessScope]
      .filter(value => value !== null && value !== undefined)
      .join(' ')
      .toLowerCase()
    return matchedStatus && (!search || text.includes(search))
  })
})

function roomLabel(row) {
  return [row.buildingName, row.roomNumber].filter(Boolean).join(' · ') || '-'
}

/** 门禁卡配图：在单元门读卡器与入户大堂之间交替，避免所有卡片配图相同 */
function coverOf(row) {
  const raw = Number(row?.stayId ?? row?.id)
  const seed = Number.isFinite(raw) ? Math.abs(Math.trunc(raw)) : 0
  return seed % 2 === 0 ? '/images/life/access.jpg' : '/images/life/lobby.jpg'
}

function badgeTone(status) {
  if (status === 'VALID') return 'valid'
  if (status === 'PENDING') return 'pending'
  return 'muted'
}

function scopeLabel(value) {
  if (!value) return '-'
  const labels = {
    ALL: '全部区域',
    BUILDING: '楼栋范围',
    ROOM: '房屋范围',
    COMMON_AREA: '公共区域',
    UNIT: '单元范围'
  }
  if (labels[value]) return labels[value]

  // 后端部分区域以「楼栋-区域」编码存储，如 A-GATE、A-GARAGE
  const parts = String(value).split('-')
  const suffix = parts.length > 1 ? parts[parts.length - 1].toUpperCase() : ''
  const areaLabels = {
    GATE: '单元门禁',
    GARAGE: '车库道闸',
    DOOR: '入户门禁',
    LOBBY: '大堂门禁',
    GYM: '健身房',
    POOL: '泳池'
  }
  return areaLabels[suffix] || String(value)
}

function resetFilters() {
  keyword.value = ''
  statusFilter.value = ''
}

async function loadPermissions() {
  loading.value = true
  try {
    const result = await listPermissions()
    permissions.value = Array.isArray(result) ? result : Array.isArray(result?.list) ? result.list : []
  } catch (error) {
    ElMessage.error(error?.message || '门禁授权记录加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(loadPermissions)
</script>

<style scoped>
.access-page {
  --warm: #e07c35;
  --warm-soft: #fdf3e9;
  --ink: #20262f;
  --ink-soft: #6f7b8c;
}

/* 头图 */
.hero {
  position: relative;
  overflow: hidden;
  min-height: 196px;
  margin-bottom: 16px;
  padding: 26px 28px;
  border-radius: 18px;
  background: linear-gradient(135deg, #2b3a47, #4a6070);
  box-shadow: 0 14px 30px rgba(28, 40, 52, 0.18);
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
  background: linear-gradient(100deg, rgba(18, 27, 35, 0.88) 0%, rgba(24, 36, 46, 0.66) 46%, rgba(24, 36, 46, 0.26) 100%);
}

.hero-inner {
  position: relative;
  z-index: 1;
  max-width: 720px;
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
  max-width: 560px;
  color: rgba(255, 255, 255, 0.82);
  font-size: 13px;
  line-height: 1.75;
}

.hero-stats {
  display: flex;
  flex-wrap: wrap;
  gap: 28px;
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

.hero-stat b.is-valid {
  color: #8fe0b0;
}

.hero-stat b.is-pending {
  color: #ffce85;
}

.hero-stat b.is-muted {
  color: rgba(255, 255, 255, 0.62);
}

.hero-stat span {
  color: rgba(255, 255, 255, 0.66);
  font-size: 11.5px;
  letter-spacing: 0.4px;
}

.hero-refresh {
  position: absolute;
  z-index: 1;
  top: 24px;
  right: 26px;
  border-color: rgba(255, 255, 255, 0.42);
  background: rgba(255, 255, 255, 0.16);
  color: #fff;
  backdrop-filter: blur(6px);
}

.hero-refresh:hover {
  border-color: rgba(255, 255, 255, 0.7);
  background: rgba(255, 255, 255, 0.26);
  color: #fff;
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

/* 权限卡片 */
.access-body {
  min-height: 160px;
}

.access-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(400px, 1fr));
  gap: 16px;
}

.access-card {
  display: flex;
  gap: 14px;
  padding: 14px;
  border: 1px solid rgba(31, 45, 61, 0.07);
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 4px 16px rgba(28, 42, 68, 0.05);
  transition: border-color 0.22s ease, box-shadow 0.22s ease, transform 0.22s ease;
}

.access-card:hover {
  transform: translateY(-2px);
  border-color: rgba(224, 124, 53, 0.22);
  box-shadow: 0 12px 26px rgba(28, 42, 68, 0.1);
}

.card-cover {
  flex: 0 0 104px;
  width: 104px;
  overflow: hidden;
  border-radius: 12px;
  background: linear-gradient(135deg, #e6ecf3, #cbd6e2);
}

.card-cover img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.card-main {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  gap: 10px;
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

.card-times {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  color: #8b96a6;
  font-size: 12px;
}

.card-times span {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.time-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
}

.time-dot.is-start {
  background: #43b379;
}

.time-dot.is-end {
  background: #c3cad6;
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

/* 说明条 */
.notice-strip {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  margin-top: 16px;
  padding: 16px 18px;
  border: 1px solid rgba(224, 124, 53, 0.16);
  border-radius: 14px;
  background: #fdf7f0;
}

.notice-mark {
  display: flex;
  width: 22px;
  height: 22px;
  flex: 0 0 22px;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: linear-gradient(135deg, #e78f4a, #dd7433);
  color: #fff;
  font-size: 13px;
  font-weight: 700;
}

.notice-strip strong {
  color: var(--ink);
  font-size: 13px;
}

.notice-strip p {
  margin: 5px 0 0;
  color: var(--ink-soft);
  font-size: 12px;
  line-height: 1.7;
}

@media (max-width: 900px) {
  .access-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .hero {
    padding: 22px 20px;
  }

  .hero-refresh {
    position: static;
    margin-top: 16px;
  }

  .hero-title {
    font-size: 23px;
  }

  .hero-stats {
    gap: 20px;
  }

  .keyword-input {
    max-width: none;
    width: 100%;
  }

  .access-card {
    flex-direction: column;
  }

  .card-cover {
    flex-basis: auto;
    width: 100%;
    aspect-ratio: 16 / 7;
  }
}
</style>
