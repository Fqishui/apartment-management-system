<template>
  <div class="owner-page access-page">
    <section class="page-heading">
      <div>
        <p class="eyebrow">ACCESS MANAGEMENT</p>
        <h2>门禁授权</h2>
        <p class="page-description">查看当前入住关联的门禁权限、授权范围与有效期限。</p>
      </div>
      <el-button :loading="loading" @click="loadPermissions">刷新数据</el-button>
    </section>

    <section class="stat-grid">
      <article class="stat-card">
        <span class="stat-label">授权记录</span>
        <strong>{{ permissions.length }}</strong>
        <span class="stat-note">当前账号关联的门禁记录</span>
      </article>
      <article class="stat-card stat-success">
        <span class="stat-label">有效权限</span>
        <strong>{{ validCount }}</strong>
        <span class="stat-note">当前可正常使用</span>
      </article>
      <article class="stat-card stat-warning">
        <span class="stat-label">待配置</span>
        <strong>{{ pendingCount }}</strong>
        <span class="stat-note">等待物业完成授权配置</span>
      </article>
      <article class="stat-card stat-muted">
        <span class="stat-label">已失效</span>
        <strong>{{ invalidCount }}</strong>
        <span class="stat-note">已失效或已结束的权限</span>
      </article>
    </section>

    <section class="content-card">
      <div class="section-heading">
        <div>
          <h3>我的门禁权限</h3>
          <p>权限由物业根据入住信息配置，页面仅展示当前账号可查看的记录。</p>
        </div>
        <el-tag type="info" effect="plain">共 {{ filteredPermissions.length }} 条</el-tag>
      </div>

      <div class="filter-bar">
        <el-input
          v-model="keyword"
          clearable
          placeholder="搜索楼栋、房间或门禁区域"
          class="search-input"
        />
        <el-select v-model="statusFilter" clearable placeholder="全部状态" class="status-select">
          <el-option label="全部状态" value="" />
          <el-option
            v-for="option in statusOptions"
            :key="option.value"
            :label="option.label"
            :value="option.value"
          />
        </el-select>
        <el-button @click="resetFilters">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="filteredPermissions" stripe class="data-table" empty-text="暂无门禁授权记录">
        <el-table-column label="房屋信息" min-width="150">
          <template #default="{ row }">
            <div class="primary-cell">{{ roomLabel(row) }}</div>
            <div class="secondary-cell">入住记录 #{{ row.stayId ?? '-' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="授权区域" min-width="170">
          <template #default="{ row }">
            <span>{{ row.areaName || scopeLabel(row.accessScope) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="授权范围" min-width="130">
          <template #default="{ row }">{{ scopeLabel(row.accessScope) }}</template>
        </el-table-column>
        <el-table-column label="生效时间" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.effectiveAt) }}</template>
        </el-table-column>
        <el-table-column label="失效时间" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.expireAt) }}</template>
        </el-table-column>
        <el-table-column label="权限状态" width="120" fixed="right">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(permissionStatusMap, row.permissionStatus)" effect="light">
              {{ labelOf(permissionStatusMap, row.permissionStatus) }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="!loading && permissions.length === 0" description="暂无门禁授权记录">
        <template #default>
          <p class="empty-tip">入住信息确认后，物业会为您配置对应的门禁权限。</p>
        </template>
      </el-empty>
    </section>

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
import { listPermissions } from '@/api'
import { permissionStatusMap, labelOf, tagTypeOf, optionsOf } from '@/utils/dict'
import { formatDateTime } from '@/utils/format'

const loading = ref(false)
const permissions = ref([])
const keyword = ref('')
const statusFilter = ref('')
const statusOptions = optionsOf(permissionStatusMap)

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

function scopeLabel(value) {
  if (!value) return '-'
  const labels = {
    ALL: '全部区域',
    BUILDING: '楼栋范围',
    ROOM: '房屋范围',
    COMMON_AREA: '公共区域',
    UNIT: '单元范围'
  }
  return labels[value] || value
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
.owner-page { display: flex; flex-direction: column; gap: 20px; color: var(--el-text-color-primary); }
.page-heading, .section-heading { display: flex; align-items: center; justify-content: space-between; gap: 16px; }
.eyebrow { margin: 0 0 7px; color: var(--el-color-primary); font-size: 11px; font-weight: 700; letter-spacing: 1.4px; }
h2, h3, p { margin-top: 0; }
.page-heading h2 { margin-bottom: 7px; font-size: 24px; font-weight: 700; }
.page-description, .section-heading p { margin-bottom: 0; color: var(--el-text-color-secondary); font-size: 13px; line-height: 1.7; }
.stat-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 14px; }
.stat-card, .content-card { padding: 20px; border: 1px solid var(--el-border-color-lighter); border-radius: 12px; background: var(--el-bg-color); }
.stat-card { display: flex; min-height: 118px; flex-direction: column; gap: 8px; }
.stat-label { color: var(--el-text-color-secondary); font-size: 13px; }
.stat-card strong { font-size: 27px; line-height: 1.1; }
.stat-note, .secondary-cell { color: var(--el-text-color-secondary); font-size: 12px; }
.stat-success strong { color: var(--el-color-success); }
.stat-warning strong { color: var(--el-color-warning); }
.stat-muted strong { color: var(--el-text-color-secondary); }
.content-card { min-width: 0; }
.section-heading { margin-bottom: 18px; }
.section-heading h3 { margin-bottom: 6px; font-size: 17px; }
.filter-bar { display: flex; gap: 10px; margin-bottom: 16px; }
.search-input { max-width: 320px; }
.status-select { width: 150px; }
.data-table { width: 100%; }
.primary-cell { font-weight: 600; }
.secondary-cell { margin-top: 5px; }
.empty-tip { margin: 0; color: var(--el-text-color-secondary); font-size: 13px; }
.notice-strip { display: flex; align-items: flex-start; gap: 12px; padding: 16px 18px; border: 1px solid var(--el-color-info-light-7); border-radius: 10px; background: var(--el-color-info-light-9); }
.notice-mark { display: flex; width: 22px; height: 22px; flex: 0 0 22px; align-items: center; justify-content: center; border-radius: 50%; background: var(--el-color-info); color: #fff; font-weight: 700; }
.notice-strip strong { font-size: 13px; }
.notice-strip p { margin: 5px 0 0; color: var(--el-text-color-regular); font-size: 12px; line-height: 1.7; }
@media (max-width: 900px) { .stat-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
@media (max-width: 600px) { .page-heading, .section-heading { align-items: flex-start; flex-direction: column; } .filter-bar { flex-wrap: wrap; } .search-input { max-width: none; width: 100%; } .stat-grid { gap: 10px; } .stat-card { padding: 15px; } }
</style>
