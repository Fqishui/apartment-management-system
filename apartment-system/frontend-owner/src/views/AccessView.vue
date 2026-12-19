<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">门禁授权</h2>
        <p class="page-desc">查看当前入住房源对应的门禁区域、有效期与授权状态。</p>
      </div>
      <el-button :icon="Refresh" @click="load">刷新</el-button>
    </div>

    <div class="panel">
      <div class="toolbar">
        <el-radio-group v-model="filter" @change="applyFilter">
          <el-radio-button label="">全部</el-radio-button>
          <el-radio-button label="VALID">有效</el-radio-button>
          <el-radio-button label="PENDING">待配置</el-radio-button>
          <el-radio-button label="INVALID">已失效</el-radio-button>
        </el-radio-group>
        <span class="spacer"></span>
        <span class="muted">共 {{ filtered.length }} 条授权</span>
      </div>

      <el-table v-loading="loading" :data="filtered" stripe>
        <el-table-column label="门禁区域" min-width="180">
          <template #default="{ row }">
            <div class="cell-main">{{ row.areaName || row.accessScope }}</div>
            <div class="cell-sub">{{ row.accessScope }}</div>
          </template>
        </el-table-column>
        <el-table-column label="关联房源" min-width="150">
          <template #default="{ row }">{{ row.buildingName }} · {{ row.roomNumber }}</template>
        </el-table-column>
        <el-table-column label="生效时间" width="170">
          <template #default="{ row }">{{ formatDateTime(row.effectiveAt) }}</template>
        </el-table-column>
        <el-table-column label="失效时间" width="170">
          <template #default="{ row }">{{ formatDateTime(row.expireAt) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(permissionStatusMap, row.permissionStatus)" effect="light" size="small">
              {{ labelOf(permissionStatusMap, row.permissionStatus) }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="!loading && filtered.length === 0" description="暂无门禁授权记录" :image-size="80" />

      <el-alert
        class="access-tip"
        type="info"
        :closable="false"
        show-icon
        title="说明"
        description="门禁授权由物业在确认入住后配置；状态为“待配置”时请联系物业前台，卡片遗失也可在此查看授权记录。"
      />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import { listPermissions } from '@/api'
import { permissionStatusMap, labelOf, tagTypeOf } from '@/utils/dict'
import { formatDateTime } from '@/utils/format'

const permissions = ref([])
const filter = ref('')
const loading = ref(false)

const filtered = computed(() => {
  if (!filter.value) {
    return permissions.value
  }
  return permissions.value.filter((item) => item.permissionStatus === filter.value)
})

async function load() {
  loading.value = true
  try {
    permissions.value = await listPermissions()
  } catch (e) {
    permissions.value = []
  } finally {
    loading.value = false
  }
}

function applyFilter() {
  // 过滤在前端完成，数据量小，避免多余请求
}

onMounted(load)
</script>

<style scoped>
.access-tip {
  margin-top: 16px;
}
</style>
