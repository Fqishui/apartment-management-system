<template>
  <div class="owner-page notice-page">
    <section class="page-heading">
      <div>
        <p class="eyebrow">COMMUNITY NOTICES</p>
        <h2>物业公告</h2>
        <p class="page-description">及时了解社区通知、物业服务安排及重要事项。</p>
      </div>
      <el-button :loading="loading" @click="loadNotices">刷新公告</el-button>
    </section>

    <section class="notice-summary">
      <div>
        <span class="summary-label">公告总数</span>
        <strong>{{ total }}</strong>
      </div>
      <div>
        <span class="summary-label">本页未读</span>
        <strong class="unread-number">{{ unreadOnPage }}</strong>
      </div>
      <div class="summary-description">重要通知请及时查看，打开公告详情后系统会自动更新已读状态。</div>
    </section>

    <section class="content-card">
      <div class="section-heading">
        <div>
          <h3>公告列表</h3>
          <p>公告按发布时间展示，点击任意公告可查看完整内容。</p>
        </div>
      </div>

      <div class="filter-bar">
        <el-input v-model="keyword" clearable placeholder="搜索公告标题或内容" class="search-input" />
        <el-select v-model="readFilter" class="read-select">
          <el-option label="全部公告" value="ALL" />
          <el-option label="仅看未读" value="UNREAD" />
          <el-option label="仅看已读" value="READ" />
        </el-select>
        <el-button @click="resetFilters">重置</el-button>
      </div>

      <div v-loading="loading" class="notice-list">
        <button
          v-for="notice in filteredNotices"
          :key="notice.id"
          type="button"
          class="notice-item"
          @click="openNotice(notice)"
        >
          <div class="notice-main">
            <div class="notice-title-line">
              <span v-if="!isRead(notice.readFlag)" class="unread-dot" />
              <strong :class="{ 'is-unread': !isRead(notice.readFlag) }">{{ notice.title || '未命名公告' }}</strong>
              <el-tag v-if="!isRead(notice.readFlag)" type="danger" effect="light" size="small">未读</el-tag>
            </div>
            <p>{{ previewContent(notice.content) }}</p>
            <div class="notice-meta">
              <span>发布人：{{ notice.publisherName || '物业服务中心' }}</span>
              <span>发布时间：{{ formatDateTime(notice.publishAt) }}</span>
            </div>
          </div>
          <span class="notice-arrow">查看详情 ›</span>
        </button>
        <el-empty v-if="!loading && filteredNotices.length === 0" description="暂无符合条件的公告" />
      </div>

      <div class="pagination-wrap">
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
      </div>
    </section>

    <el-drawer v-model="detailVisible" title="公告详情" direction="rtl" size="min(620px, 92vw)" :destroy-on-close="false">
      <div v-loading="detailLoading" class="detail-content">
        <template v-if="currentNotice">
          <el-tag type="info" effect="plain">物业公告</el-tag>
          <h2>{{ currentNotice.title || '未命名公告' }}</h2>
          <div class="detail-meta">
            <span>发布人：{{ currentNotice.publisherName || '物业服务中心' }}</span>
            <span>发布时间：{{ formatDateTime(currentNotice.publishAt) }}</span>
          </div>
          <el-divider />
          <div class="notice-body">{{ currentNotice.content || '暂无公告正文' }}</div>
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
import { pageNotices, noticeDetail } from '@/api'
import { formatDateTime } from '@/utils/format'

const loading = ref(false)
const detailLoading = ref(false)
const detailVisible = ref(false)
const notices = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const readFilter = ref('ALL')
const currentNotice = ref(null)

const unreadOnPage = computed(() => notices.value.filter(item => !isRead(item.readFlag)).length)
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

function previewContent(value) {
  if (!value) return '暂无公告摘要'
  const plainText = String(value).replace(/\s+/g, ' ').trim()
  return plainText.length > 110 ? `${plainText.slice(0, 110)}…` : plainText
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
.owner-page { display: flex; flex-direction: column; gap: 20px; color: var(--el-text-color-primary); }
.page-heading, .section-heading { display: flex; align-items: center; justify-content: space-between; gap: 16px; }
.eyebrow { margin: 0 0 7px; color: var(--el-color-primary); font-size: 11px; font-weight: 700; letter-spacing: 1.4px; }
h2, h3, p { margin-top: 0; }
.page-heading h2 { margin-bottom: 7px; font-size: 24px; font-weight: 700; }
.page-description, .section-heading p { margin-bottom: 0; color: var(--el-text-color-secondary); font-size: 13px; line-height: 1.7; }
.notice-summary { display: grid; grid-template-columns: 160px 160px minmax(0, 1fr); align-items: center; gap: 22px; padding: 20px 24px; border: 1px solid var(--el-border-color-lighter); border-radius: 12px; background: var(--el-bg-color); }
.notice-summary > div:not(.summary-description) { display: flex; flex-direction: column; gap: 6px; }
.summary-label { color: var(--el-text-color-secondary); font-size: 12px; }
.notice-summary strong { font-size: 25px; }
.notice-summary .unread-number { color: var(--el-color-danger); }
.summary-description { padding-left: 22px; border-left: 1px solid var(--el-border-color-lighter); color: var(--el-text-color-secondary); font-size: 13px; line-height: 1.8; }
.content-card { min-width: 0; padding: 20px; border: 1px solid var(--el-border-color-lighter); border-radius: 12px; background: var(--el-bg-color); }
.section-heading { margin-bottom: 18px; }
.section-heading h3 { margin-bottom: 6px; font-size: 17px; }
.filter-bar { display: flex; gap: 10px; margin-bottom: 8px; }
.search-input { max-width: 340px; }
.read-select { width: 140px; }
.notice-list { min-height: 180px; }
.notice-item { display: flex; width: 100%; align-items: center; justify-content: space-between; gap: 20px; padding: 19px 5px; border: 0; border-bottom: 1px solid var(--el-border-color-lighter); background: transparent; color: inherit; cursor: pointer; text-align: left; transition: background .18s ease, padding .18s ease; }
.notice-item:hover { padding-right: 12px; padding-left: 12px; background: var(--el-fill-color-lighter); }
.notice-main { min-width: 0; flex: 1; }
.notice-title-line { display: flex; align-items: center; gap: 9px; }
.notice-title-line strong { overflow: hidden; font-size: 15px; text-overflow: ellipsis; white-space: nowrap; }
.notice-title-line strong.is-unread { font-weight: 700; }
.unread-dot { width: 7px; height: 7px; flex: 0 0 7px; border-radius: 50%; background: var(--el-color-danger); }
.notice-main > p { overflow: hidden; margin: 9px 0 10px; color: var(--el-text-color-secondary); font-size: 13px; line-height: 1.6; text-overflow: ellipsis; white-space: nowrap; }
.notice-meta { display: flex; flex-wrap: wrap; gap: 14px; color: var(--el-text-color-placeholder); font-size: 12px; }
.notice-arrow { flex: 0 0 auto; color: var(--el-color-primary); font-size: 12px; }
.pagination-wrap { display: flex; align-items: center; justify-content: space-between; gap: 14px; padding-top: 18px; }
.pagination-note { color: var(--el-text-color-secondary); font-size: 12px; }
.detail-content { min-height: 250px; }
.detail-content h2 { margin: 17px 0 12px; font-size: 22px; line-height: 1.5; }
.detail-meta { display: flex; flex-wrap: wrap; gap: 14px; color: var(--el-text-color-secondary); font-size: 12px; }
.notice-body { color: var(--el-text-color-primary); font-size: 14px; line-height: 2; white-space: pre-wrap; overflow-wrap: anywhere; }
.effective-time { margin-top: 24px; padding: 12px; border-radius: 8px; background: var(--el-fill-color-lighter); color: var(--el-text-color-secondary); font-size: 12px; }
@media (max-width: 760px) { .notice-summary { grid-template-columns: 1fr 1fr; } .summary-description { grid-column: 1 / -1; padding: 12px 0 0; border-top: 1px solid var(--el-border-color-lighter); border-left: 0; } .pagination-wrap { align-items: flex-start; flex-direction: column; } }
@media (max-width: 600px) { .page-heading, .section-heading { align-items: flex-start; flex-direction: column; } .filter-bar { flex-wrap: wrap; } .search-input { max-width: none; width: 100%; } .notice-item { align-items: flex-start; } .notice-arrow { display: none; } }
</style>
