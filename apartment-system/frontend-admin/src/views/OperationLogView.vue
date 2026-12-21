<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">操作日志</h2>
        <p class="page-desc">记录管理员与运营人员在后台的关键业务操作，只读查询，用于问题追溯</p>
      </div>
    </div>

    <div class="panel">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="操作动作 / 操作人"
          clearable
          style="width: 220px"
          @keyup.enter="search"
          @clear="search"
        />
        <el-select v-model="query.module" placeholder="业务模块" clearable style="width: 160px" @change="search">
          <el-option v-for="item in moduleOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-select v-model="query.result" placeholder="处理结果" clearable style="width: 140px" @change="search">
          <el-option v-for="item in resultOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="RefreshLeft" @click="reset">重置</el-button>
        <div class="spacer"></div>
        <span class="muted">共 {{ total }} 条记录</span>
      </div>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column label="操作时间" width="170">
          <template #default="{ row }">{{ formatTime(row.operatedAt) }}</template>
        </el-table-column>
        <el-table-column label="操作人" min-width="150">
          <template #default="{ row }">
            <div class="cell-main">{{ row.operatorName || '-' }}</div>
            <div class="cell-sub">{{ labelOf(roleMap, row.operatorRole) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="业务模块" width="130">
          <template #default="{ row }">{{ bizModuleMap[row.bizModule] || row.bizModule }}</template>
        </el-table-column>
        <el-table-column label="操作动作" min-width="170" prop="actionName" />
        <el-table-column label="业务编号" width="110">
          <template #default="{ row }">{{ row.bizId || '-' }}</template>
        </el-table-column>
        <el-table-column label="处理结果" width="110">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(processResultMap, row.processResult)" effect="light" size="small">
              {{ labelOf(processResultMap, row.processResult) }}
            </el-tag>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无操作日志" />
        </template>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          background
          @current-change="load"
          @size-change="search"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Search, RefreshLeft } from '@element-plus/icons-vue'
import { pageOperationLogs } from '@/api'
import { roleMap, processResultMap, bizModuleMap, labelOf, tagTypeOf, optionsOf } from '@/utils/dict'

const resultOptions = optionsOf(processResultMap)
const moduleOptions = Object.keys(bizModuleMap).map((key) => ({ value: key, label: bizModuleMap[key] }))

const loading = ref(false)
const list = ref([])
const total = ref(0)

const query = reactive({
  keyword: '',
  module: '',
  result: '',
  pageNum: 1,
  pageSize: 10
})

function formatTime(value) {
  if (!value) {
    return '-'
  }
  return String(value).replace('T', ' ').slice(0, 19)
}

async function load() {
  loading.value = true
  try {
    const data = await pageOperationLogs({ ...query })
    list.value = data.list || []
    total.value = data.total || 0
  } catch (e) {
    // 请求层已统一提示
  } finally {
    loading.value = false
  }
}

function search() {
  query.pageNum = 1
  load()
}

function reset() {
  query.keyword = ''
  query.module = ''
  query.result = ''
  search()
}

onMounted(load)
</script>
