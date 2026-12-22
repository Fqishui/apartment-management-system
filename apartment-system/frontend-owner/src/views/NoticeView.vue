<template>
  <div class="page notice-page">
    <section class="hero">
      <img
        v-if="heroImageOk"
        class="hero-img"
        src="/images/life/notice-1.jpg"
        alt="小区公告栏与物业服务台"
        @error="heroImageOk = false"
      />
      <div class="hero-veil" aria-hidden="true"></div>

      <div class="hero-inner">
        <p class="hero-eyebrow">COMMUNITY NOTICES</p>
        <h2 class="hero-title">物业公告</h2>
        <p class="hero-desc">
          社区通知、服务安排与重要事项都在这里统一发布；打开公告后系统会自动标记为已读。
        </p>

        <div class="hero-stats">
          <div class="hero-stat">
            <b>{{ total }}</b>
            <span>公告总数</span>
          </div>
          <div class="hero-stat">
            <b class="is-warm">{{ unreadOnPage }}</b>
            <span>本页未读</span>
          </div>
          <div class="hero-stat">
            <b class="is-text">{{ latestPublishText }}</b>
            <span>最近发布</span>
          </div>
        </div>
      </div>

      <el-button class="hero-refresh" :icon="Refresh" :loading="loading" @click="loadNotices">
        刷新公告
      </el-button>
    </section>

    <section class="panel filter-panel">
      <div class="filter-top">
        <div class="pills" role="group" aria-label="按阅读状态筛选">
          <button
            v-for="item in readOptions"
            :key="item.value"
            type="button"
            class="pill"
            :class="{ active: readFilter === item.value }"
            @click="readFilter = item.value"
          >
            {{ item.label }}
          </button>
        </div>

        <span class="filter-count">共 <b>{{ filteredNotices.length }}</b> 条公告</span>
      </div>

      <div class="filter-bottom">
        <el-input
          v-model="keyword"
          clearable
          placeholder="搜索公告标题或正文内容"
          :prefix-icon="Search"
          class="keyword-input"
        />
        <el-button @click="resetFilters">重置筛选</el-button>
      </div>
    </section>

    <div v-loading="loading" class="notice-body">
      <div v-if="filteredNotices.length" class="notice-grid">
        <article
          v-for="notice in filteredNotices"
          :key="notice.id"
          class="notice-card"
          role="button"
          tabindex="0"
          @click="openNotice(notice)"
          @keydown.enter="openNotice(notice)"
        >
          <div class="card-cover">
            <img :src="coverOf(notice)" :alt="notice.title || '物业公告配图'" loading="lazy" />
            <span v-if="!isRead(notice.readFlag)" class="cover-flag">未读</span>
            <span class="cover-tag">物业公告</span>
          </div>

          <div class="card-body">
            <p class="card-eyebrow">NOTICE · 发布于 {{ formatDate(notice.publishAt) }}</p>

            <h3 class="card-title" :class="{ 'is-unread': !isRead(notice.readFlag) }">
              {{ notice.title || '未命名公告' }}
            </h3>

            <p class="card-preview">{{ previewContent(notice.content) }}</p>

            <div class="card-foot">
              <span class="publisher">
                <el-icon><User /></el-icon>
                {{ notice.publisherName || '物业服务中心' }}
              </span>
              <span class="card-more">查看详情 →</span>
            </div>
          </div>
        </article>
      </div>

      <div v-else-if="!loading" class="empty-block">
        <div class="empty-icon">
          <el-icon><Bell /></el-icon>
        </div>
        <p class="empty-title">暂无符合条件的公告</p>
        <p class="empty-desc">换个阅读状态再筛一次，或重置筛选查看全部公告。</p>
        <div class="empty-actions">
          <el-button type="primary" @click="resetFilters">重置筛选</el-button>
        </div>
      </div>
    </div>

    <section class="panel pagination-panel">
      <span class="pagination-note">共 {{ total }} 条公告</span>
      <el-pagination
        v-model:current-page="pageNum"
        v-model:page-size="pageSize"
        :page-sizes="[5, 10, 20]"
        :total="total"
        layout="sizes, prev, pager, next, jumper"
        @size-change="handlePageChange"
        @current-change="handlePageChange"
      />
    </section>

    <el-drawer
      v-model="detailVisible"
      title="公告详情"
      direction="rtl"
      size="min(620px, 92vw)"
      :destroy-on-close="false"
    >
      <div v-loading="detailLoading" class="detail-content">
        <template v-if="currentNotice">
          <div class="detail-cover">
            <img :src="coverOf(currentNotice)" :alt="currentNotice.title || '公告配图'" />
          </div>

          <span class="detail-tag">物业公告</span>
          <h2 class="detail-title">{{ currentNotice.title || '未命名公告' }}</h2>

          <div class="detail-meta">
            <span>
              <el-icon><User /></el-icon>
              {{ currentNotice.publisherName || '物业服务中心' }}
            </span>
            <span>
              <el-icon><Clock /></el-icon>
              {{ formatDateTime(currentNotice.publishAt) }}
            </span>
          </div>

          <div class="detail-body">{{ currentNotice.content || '暂无公告正文' }}</div>

          <div v-if="currentNotice.effectiveAt" class="effective-time">
            生效时间：{{ formatDateTime(currentNotice.effectiveAt) }}
          </div>
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Bell, Clock, Refresh, Search, User } from '@element-plus/icons-vue'
import { pageNotices, noticeDetail } from '@/api'
import { formatDate, formatDateTime } from '@/utils/format'

const readOptions = [
  { label: '全部公告', value: 'ALL' },
  { label: '仅看未读', value: 'UNREAD' },
  { label: '仅看已读', value: 'READ' }
]

const loading = ref(false)
const detailLoading = ref(false)
const detailVisible = ref(false)
const heroImageOk = ref(true)
const notices = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const readFilter = ref('ALL')
const currentNotice = ref(null)

const unreadOnPage = computed(() => notices.value.filter(item => !isRead(item.readFlag)).length)
const latestPublishText = computed(() => {
  // 后端时间统一为 yyyy-MM-dd HH:mm:ss 或 ISO 格式，直接按字符串排序即可取到最近日期
  const times = notices.value
    .map(item => String(item.publishAt || '').trim())
    .filter(Boolean)
    .sort()
  if (!times.length) return '—'
  return formatDate(times[times.length - 1])
})

const filteredNotices = computed(() => {
  const search = keyword.value.trim().toLowerCase()
  return notices.value.filter(item => {
    const readMatched = readFilter.value === 'ALL'
      || (readFilter.value === 'READ' && isRead(item.readFlag))
      || (readFilter.value === 'UNREAD' && !isRead(item.readFlag))
    const text = `${item.title || ''} ${item.content || ''}`.toLowerCase()
    return readMatched && (!search || text.includes(search))
  })
})

function isRead(value) {
  return value === true || value === 1 || value === '1' || value === 'READ' || value === '已读'
}

/** 按公告 id 稳定分配两张公告栏实景图，避免所有卡片配图相同 */
function coverOf(notice) {
  const raw = Number(notice?.id)
  const id = Number.isFinite(raw) ? Math.abs(Math.trunc(raw)) : 0
  return `/images/life/notice-${id % 2 === 0 ? 2 : 1}.jpg`
}

function previewContent(value) {
  if (!value) return '暂无公告摘要'
  const plainText = String(value).replace(/\s+/g, ' ').trim()
  return plainText.length > 92 ? `${plainText.slice(0, 92)}…` : plainText
}

function resetFilters() {
  keyword.value = ''
  readFilter.value = 'ALL'
}

function handlePageChange() {
  loadNotices()
}

async function loadNotices() {
  loading.value = true
  try {
    const result = await pageNotices({ pageNum: pageNum.value, pageSize: pageSize.value })
    if (Array.isArray(result)) {
      notices.value = result
      total.value = result.length
    } else {
      notices.value = Array.isArray(result?.list) ? result.list : []
      total.value = Number(result?.total ?? notices.value.length)
    }
  } catch (error) {
    ElMessage.error(error?.message || '公告列表加载失败')
  } finally {
    loading.value = false
  }
}

async function openNotice(row) {
  currentNotice.value = { ...row }
  detailVisible.value = true
  detailLoading.value = true
  try {
    const result = await noticeDetail(row.id)
    const detail = result?.notice || result?.data || result
    if (detail && typeof detail === 'object') {
      currentNotice.value = { ...row, ...detail }
    }
    const index = notices.value.findIndex(item => item.id === row.id)
    if (index >= 0) notices.value[index] = { ...notices.value[index], readFlag: 1 }
    if (currentNotice.value) currentNotice.value.readFlag = 1
  } catch (error) {
    ElMessage.error(error?.message || '公告详情加载失败')
  } finally {
    detailLoading.value = false
  }
}

onMounted(loadNotices)
</script>

<style scoped>
.notice-page {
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
  background: linear-gradient(135deg, #4a3b30, #7a5f47);
  box-shadow: 0 14px 30px rgba(40, 30, 22, 0.16);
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
  background: linear-gradient(100deg, rgba(38, 26, 18, 0.86) 0%, rgba(52, 34, 22, 0.62) 46%, rgba(52, 34, 22, 0.24) 100%);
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
  gap: 30px;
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

.hero-stat b.is-warm {
  color: #ffc689;
}

.hero-stat b.is-text {
  font-size: 15px;
  font-weight: 600;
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
  max-width: 360px;
}

/* 公告卡片 */
.notice-body {
  min-height: 180px;
}

.notice-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  gap: 16px;
}

.notice-card {
  display: flex;
  overflow: hidden;
  flex-direction: column;
  border: 1px solid rgba(31, 45, 61, 0.07);
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 4px 16px rgba(28, 42, 68, 0.05);
  cursor: pointer;
  outline: none;
  transition: transform 0.22s ease, border-color 0.22s ease, box-shadow 0.22s ease;
}

.notice-card:hover,
.notice-card:focus-visible {
  transform: translateY(-3px);
  border-color: rgba(224, 124, 53, 0.28);
  box-shadow: 0 14px 28px rgba(28, 42, 68, 0.12);
}

.card-cover {
  position: relative;
  aspect-ratio: 16 / 9;
  overflow: hidden;
  background: linear-gradient(135deg, #f2e7d9, #dbe4ef);
}

.card-cover img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.4s ease;
}

.notice-card:hover .card-cover img {
  transform: scale(1.05);
}

.cover-flag {
  position: absolute;
  top: 10px;
  left: 10px;
  padding: 3px 10px;
  border-radius: 999px;
  background: linear-gradient(135deg, #ec6a5f, #d94a3f);
  box-shadow: 0 4px 10px rgba(217, 74, 63, 0.32);
  color: #fff;
  font-size: 11px;
  font-weight: 600;
}

.cover-tag {
  position: absolute;
  right: 10px;
  bottom: 10px;
  padding: 3px 10px;
  border-radius: 999px;
  background: rgba(20, 16, 12, 0.52);
  color: rgba(255, 255, 255, 0.92);
  font-size: 11px;
  backdrop-filter: blur(4px);
}

.card-body {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  padding: 14px 16px 12px;
}

.card-eyebrow {
  margin: 0 0 6px;
  color: #a3acba;
  font-size: 11px;
  letter-spacing: 0.8px;
}

.card-title {
  overflow: hidden;
  margin: 0 0 8px;
  color: var(--ink);
  font-size: 16px;
  font-weight: 600;
  line-height: 1.45;
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.card-title.is-unread {
  font-weight: 700;
}

.card-preview {
  overflow: hidden;
  margin: 0 0 12px;
  color: var(--ink-soft);
  font-size: 12.5px;
  line-height: 1.7;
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

.publisher {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  overflow: hidden;
  color: #9aa4b3;
  font-size: 12px;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.card-more {
  flex-shrink: 0;
  color: var(--warm);
  font-size: 12px;
  font-weight: 600;
  opacity: 0;
  transform: translateX(-4px);
  transition: opacity 0.2s ease, transform 0.2s ease;
}

.notice-card:hover .card-more,
.notice-card:focus-visible .card-more {
  opacity: 1;
  transform: translateX(0);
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

/* 详情抽屉 */
.detail-content {
  min-height: 250px;
}

.detail-cover {
  overflow: hidden;
  margin: -20px -20px 18px;
  aspect-ratio: 16 / 9;
  background: linear-gradient(135deg, #f2e7d9, #dbe4ef);
}

.detail-cover img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.detail-tag {
  display: inline-block;
  padding: 3px 10px;
  border-radius: 999px;
  background: var(--warm-soft);
  color: #b8692c;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.4px;
}

.detail-title {
  margin: 12px 0 10px;
  color: var(--ink);
  font-size: 21px;
  font-weight: 700;
  line-height: 1.5;
}

.detail-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  padding-bottom: 16px;
  border-bottom: 1px solid rgba(31, 45, 61, 0.08);
  color: var(--ink-soft);
  font-size: 12px;
}

.detail-meta span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.detail-body {
  margin-top: 16px;
  color: #2c3440;
  font-size: 14px;
  line-height: 2;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

.effective-time {
  margin-top: 22px;
  padding: 12px 14px;
  border-radius: 10px;
  background: #fbf8f4;
  color: var(--ink-soft);
  font-size: 12px;
}

@media (max-width: 900px) {
  .notice-grid {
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

  .keyword-input {
    max-width: none;
    width: 100%;
  }
}
</style>
