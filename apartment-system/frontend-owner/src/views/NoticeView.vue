<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">公告通知</h2>
        <p class="page-desc">查看物业发布的公告，未读公告会以圆点标记。</p>
      </div>
      <el-button :icon="Refresh" @click="load">刷新</el-button>
    </div>

    <div class="panel">
      <div v-loading="loading" class="notice-list">
        <div
          v-for="item in list"
          :key="item.id"
          class="notice-item"
          @click="openDetail(item)"
        >
          <div class="notice-main">
            <div class="notice-title">
              <span v-if="item.readFlag === 0" class="unread-dot"></span>
              <span :class="{ unread: item.readFlag === 0 }">{{ item.title }}</span>
              <el-tag v-if="item.readFlag === 0" type="warning" size="small" effect="light">未读</el-tag>
            </div>
            <div class="notice-sub">
              {{ item.publisherName || '物业服务中心' }} · {{ formatDateTime(item.publishAt) }}
            </div>
          </div>
          <div class="notice-time">{{ formatDate(item.effectiveAt) }}</div>
        </div>

        <el-empty v-if="!loading && list.length === 0" description="暂无公告" :image-size="80" />

        <div class="pager">
          <el-pagination
            v-model:current-page="query.pageNum"
            v-model:page-size="query.pageSize"
            :total="total"
            layout="total, prev, pager, next"
            @current-change="load"
          />
        </div>
      </div>
    </div>

    <el-drawer v-model="drawerVisible" title="公告详情" size="560px">
      <div v-if="current">
        <h3 class="detail-title">{{ current.title }}</h3>
        <div class="detail-meta">
          <span>{{ current.publisherName || '物业服务中心' }}</span>
          <span>发布时间：{{ formatDateTime(current.publishAt) }}</span>
        </div>
        <div class="detail-content">{{ current.content }}</div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import { pageNotices, noticeDetail } from '@/api'
import { formatDate, formatDateTime } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const total = ref(0)

const query = reactive({ pageNum: 1, pageSize: 6 })

const drawerVisible = ref(false)
const current = ref(null)

async function load() {
  loading.value = true
  try {
    const result = await pageNotices({ pageNum: query.pageNum, pageSize: query.pageSize })
    list.value = result.list || []
    total.value = result.total || 0
  } catch (e) {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

async function openDetail(item) {
  drawerVisible.value = true
  try {
    // 详情接口会同时写入已读标记
    current.value = await noticeDetail(item.id)
    item.readFlag = 1
  } catch (e) {
    current.value = null
  }
}

onMounted(load)
</script>

<style scoped>
.notice-list {
  min-height: 120px;
}

.notice-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 16px 10px;
  border-bottom: 1px solid #eef1f7;
  cursor: pointer;
  transition: background 0.16s ease;
}

.notice-item:hover {
  background: #f7f9fd;
}

.notice-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  color: var(--text-main);
}

.notice-title .unread {
  font-weight: 600;
}

.unread-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #f59e0b;
  flex-shrink: 0;
}

.notice-sub {
  margin-top: 6px;
  font-size: 12px;
  color: var(--text-sub);
}

.notice-time {
  font-size: 12px;
  color: #9aa6ba;
  flex-shrink: 0;
}

.detail-title {
  margin: 0 0 10px;
  font-size: 20px;
  line-height: 1.5;
}

.detail-meta {
  display: flex;
  gap: 18px;
  font-size: 12px;
  color: var(--text-sub);
  padding-bottom: 12px;
  border-bottom: 1px solid #eef1f7;
}

.detail-content {
  margin-top: 18px;
  font-size: 14px;
  line-height: 2;
  color: #3a4759;
  white-space: pre-wrap;
}
</style>
