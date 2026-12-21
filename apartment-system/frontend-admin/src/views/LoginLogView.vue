<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">登录日志</h2>
        <p class="page-desc">记录全部账号的登录结果与失败原因，只读查询，不提供修改与删除</p>
      </div>
    </div>

    <div class="panel">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="用户名 / 显示名称"
          clearable
          style="width: 240px"
          @keyup.enter="search"
          @clear="search"
        />
        <el-select v-model="query.result" placeholder="登录结果" clearable style="width: 150px" @change="search">
          <el-option v-for="item in resultOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="RefreshLeft" @click="reset">重置</el-button>
        <div class="spacer"></div>
        <span class="muted">共 {{ total }} 条记录</span>
      </div>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column label="登录时间" width="170">
          <template #default="{ row }">{{ formatTime(row.loginAt) }}</template>
        </el-table-column>
        <el-table-column label="登录账号" width="160" prop="loginIdentifier" />
        <el-table-column label="账号名称" width="150">
          <template #default="{ row }">{{ row.displayName || '-' }}</template>
        </el-table-column>
        <el-table-column label="角色" width="130">
          <template #default="{ row }">
            <el-tag v-if="row.role" :type="tagTypeOf(roleMap, row.role)" effect="plain" size="small">
              {{ labelOf(roleMap, row.role) }}
            </el-tag>
            <span v-else class="muted">-</span>
          </template>
        </el-table-column>
        <el-table-column label="结果" width="110">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(loginResultMap, row.loginResult)" effect="light" size="small">
              {{ labelOf(loginResultMap, row.loginResult) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="失败原因" min-width="160">
          <template #default="{ row }">{{ failReasonMap[row.failReasonCode] || row.failReasonCode || '-' }}</template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无登录日志" />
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
import { pageLoginLogs } from '@/api'
import { roleMap, loginResultMap, failReasonMap, labelOf, tagTypeOf, optionsOf } from '@/utils/dict'

const resultOptions = optionsOf(loginResultMap)

const loading = ref(false)
const list = ref([])
const total = ref(0)

const query = reactive({
  keyword: '',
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
    const data = await pageLoginLogs({ ...query })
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
  query.result = ''
  search()
}

onMounted(load)
</script>
