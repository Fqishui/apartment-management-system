<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">运营统计</h2>
        <p class="page-desc">按时间区间统计入住与申请情况，并支持导出 Excel 报表</p>
      </div>
      <div class="head-actions">
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          unlink-panels
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="YYYY-MM-DD"
          style="width: 260px"
        />
        <el-button type="primary" :icon="Search" :loading="loading" @click="loadAll">查询</el-button>
        <el-button type="success" :icon="Download" :loading="exporting" @click="exportExcel">导出报表</el-button>
      </div>
    </div>

    <div class="stat-grid">
      <StatCard label="区间内申请" :value="overview.applications || 0" unit="条" icon="Tickets" hint="提交时间在区间内" />
      <StatCard
        label="待处理申请"
        :value="overview.pendingApplications || 0"
        unit="条"
        icon="AlarmClock"
        tone="orange"
        hint="仍需审批的申请"
      />
      <StatCard label="新增入住" :value="overview.checkInCount || 0" unit="户" icon="CircleCheck" tone="green" hint="区间内确认入住" />
      <StatCard label="办结退房" :value="overview.checkOutCount || 0" unit="户" icon="SwitchButton" tone="purple" hint="区间内完成退房" />
    </div>

    <div class="chart-grid">
      <div class="panel">
        <div class="panel-head">
          <span>申请趋势</span>
          <span class="muted">{{ rangeText }}</span>
        </div>
        <div ref="trendRef" class="chart"></div>
      </div>
      <div class="panel">
        <div class="panel-head">
          <span>楼宇入住率</span>
          <span class="muted">当前存量</span>
        </div>
        <div ref="buildingRef" class="chart"></div>
      </div>
    </div>

    <div class="panel">
      <div class="panel-head">
        <span>导出记录</span>
        <span class="muted">仅展示本人导出的报表</span>
      </div>
      <el-table v-loading="exportLoading" :data="exports" stripe>
        <el-table-column label="统计区间" min-width="220">
          <template #default="{ row }">{{ statConditionText(row.statCondition) }}</template>
        </el-table-column>
        <el-table-column label="数据条数" width="110">
          <template #default="{ row }">{{ row.recordCount ?? '-' }}</template>
        </el-table-column>
        <el-table-column label="导出时间" width="170" prop="exportedAt" />
        <el-table-column label="结果" width="110">
          <template #default="{ row }">
            <el-tag :type="row.processResult === 'SUCCESS' ? 'success' : 'danger'" effect="light" size="small">
              {{ row.processResult === 'SUCCESS' ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="download(row)">下载</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无导出记录" />
        </template>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="exportQuery.pageNum"
          v-model:page-size="exportQuery.pageSize"
          :total="exportTotal"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          background
          @current-change="loadExports"
          @size-change="loadExports"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, Download } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import StatCard from '@/components/StatCard.vue'
import { statOverview, statTrend, statBuildings, exportReport, pageExports, downloadReport } from '@/api'
import { defaultRange, fillTrend } from '@/utils/date'

const loading = ref(false)
const exporting = ref(false)
const overview = reactive({})
const dateRange = ref([defaultRange().startDate, defaultRange().endDate])

const trendRef = ref(null)
const buildingRef = ref(null)
let trendChart = null
let buildingChart = null

const exportLoading = ref(false)
const exports = ref([])
const exportTotal = ref(0)
const exportQuery = reactive({ pageNum: 1, pageSize: 10 })

const rangeText = computed(() => {
  if (!dateRange.value || dateRange.value.length !== 2) {
    return '近 12 个月'
  }
  return `${dateRange.value[0]} 至 ${dateRange.value[1]}`
})

function queryParams() {
  if (!dateRange.value || dateRange.value.length !== 2) {
    return {}
  }
  return { startDate: dateRange.value[0], endDate: dateRange.value[1] }
}

function renderTrend(list) {
  if (!trendChart) {
    return
  }
  trendChart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { right: 0, top: 0, icon: 'roundRect', itemWidth: 10, itemHeight: 10 },
    grid: { left: 40, right: 16, top: 40, bottom: 30 },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: list.map((item) => item.statDate),
      axisLine: { lineStyle: { color: '#e3e8f2' } },
      axisLabel: { color: '#8b98ad', fontSize: 11 }
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      splitLine: { lineStyle: { color: '#eff2f8' } },
      axisLabel: { color: '#8b98ad', fontSize: 11 }
    },
    series: [
      {
        name: '提交',
        type: 'line',
        smooth: true,
        symbolSize: 6,
        data: list.map((item) => item.submitted),
        itemStyle: { color: '#2f63f2' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(47, 99, 242, 0.28)' },
            { offset: 1, color: 'rgba(47, 99, 242, 0.02)' }
          ])
        }
      },
      {
        name: '通过',
        type: 'line',
        smooth: true,
        symbolSize: 6,
        data: list.map((item) => item.approved),
        itemStyle: { color: '#17a67c' }
      },
      {
        name: '办结',
        type: 'line',
        smooth: true,
        symbolSize: 6,
        data: list.map((item) => item.completed),
        itemStyle: { color: '#e0a022' }
      }
    ]
  })
}

function renderBuilding(list) {
  if (!buildingChart) {
    return
  }
  buildingChart.setOption({
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      valueFormatter: (value) => `${value}%`
    },
    grid: { left: 12, right: 30, top: 16, bottom: 10, containLabel: true },
    xAxis: {
      type: 'value',
      max: 100,
      splitLine: { lineStyle: { color: '#eff2f8' } },
      axisLabel: { color: '#8b98ad', fontSize: 11, formatter: '{value}%' }
    },
    yAxis: {
      type: 'category',
      data: list.map((item) => item.buildingName),
      axisLine: { lineStyle: { color: '#e3e8f2' } },
      axisLabel: { color: '#5c6b83', fontSize: 12 }
    },
    series: [
      {
        type: 'bar',
        barWidth: 15,
        data: list.map((item) => item.occupancyRate),
        itemStyle: {
          borderRadius: [0, 7, 7, 0],
          color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
            { offset: 0, color: '#4a7dff' },
            { offset: 1, color: '#7ea6ff' }
          ])
        },
        label: { show: true, position: 'right', formatter: '{c}%', color: '#5c6b83', fontSize: 11 }
      }
    ]
  })
}

async function loadAll() {
  loading.value = true
  try {
    const params = queryParams()
    const [ov, trend, buildings] = await Promise.all([
      statOverview(params),
      statTrend(params),
      statBuildings()
    ])
    Object.assign(overview, ov || {})
    renderTrend(fillTrend(trend, params.startDate, params.endDate))
    renderBuilding(buildings || [])
  } catch (e) {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}

async function loadExports() {
  exportLoading.value = true
  try {
    const data = await pageExports({ ...exportQuery })
    exports.value = data.list || []
    exportTotal.value = data.total || 0
  } catch (e) {
    // 拦截器已提示
  } finally {
    exportLoading.value = false
  }
}

function saveBlob(blob, fileName) {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = fileName || '统计报表.xlsx'
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
}

async function exportExcel() {
  exporting.value = true
  try {
    const result = await exportReport(queryParams())
    const response = await downloadReport(result.fileToken)
    saveBlob(response.data, result.fileName)
    ElMessage.success(`导出成功，共 ${result.recordCount} 条数据`)
    exportQuery.pageNum = 1
    loadExports()
  } catch (e) {
    // 拦截器已提示
  } finally {
    exporting.value = false
  }
}

async function download(row) {
  try {
    const response = await downloadReport(row.fileToken)
    saveBlob(response.data, `统计报表-${row.fileToken}.xlsx`)
  } catch (e) {
    // 拦截器已提示
  }
}

function statConditionText(text) {
  if (!text) {
    return '-'
  }
  try {
    const obj = JSON.parse(text)
    if (obj.startDate && obj.endDate) {
      return `${obj.startDate} 至 ${obj.endDate}`
    }
  } catch (e) {
    return text
  }
  return text
}

function resizeCharts() {
  trendChart && trendChart.resize()
  buildingChart && buildingChart.resize()
}

onMounted(() => {
  trendChart = echarts.init(trendRef.value)
  buildingChart = echarts.init(buildingRef.value)
  window.addEventListener('resize', resizeCharts)
  loadAll()
  loadExports()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeCharts)
  trendChart && trendChart.dispose()
  buildingChart && buildingChart.dispose()
})
</script>

<style scoped>
.head-actions {
  display: flex;
  gap: 10px;
  align-items: center;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.chart-grid {
  display: grid;
  grid-template-columns: 1.5fr 1fr;
  gap: 16px;
  margin-top: 16px;
  margin-bottom: 16px;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 10px;
}

.chart {
  height: 300px;
}

@media (max-width: 1280px) {
  .stat-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .chart-grid {
    grid-template-columns: 1fr;
  }
}
</style>
