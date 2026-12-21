<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">访客与车辆</h2>
        <p class="page-desc">业主提交访客预约与车辆登记后，由物业人员核对确认</p>
      </div>
    </div>

    <div class="panel">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="访客预约" name="visitor">
          <div class="toolbar">
            <el-input
              v-model="visitorQuery.keyword"
              placeholder="访客姓名 / 手机号"
              clearable
              style="width: 220px"
              @keyup.enter="searchVisitor"
              @clear="searchVisitor"
            />
            <el-select v-model="visitorQuery.recordStatus" placeholder="记录状态" clearable style="width: 140px" @change="searchVisitor">
              <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-button type="primary" :icon="Search" @click="searchVisitor">查询</el-button>
            <div class="spacer"></div>
            <span class="muted">共 {{ visitorTotal }} 条预约</span>
          </div>

          <el-table v-loading="visitorLoading" :data="visitors" stripe>
            <el-table-column label="访客" min-width="140">
              <template #default="{ row }">
                <div class="cell-main">{{ row.visitorName }}</div>
                <div class="cell-sub">{{ row.visitorPhone }}</div>
              </template>
            </el-table-column>
            <el-table-column label="业主" width="120">
              <template #default="{ row }">{{ row.ownerName || '-' }}</template>
            </el-table-column>
            <el-table-column label="房源" min-width="150">
              <template #default="{ row }">{{ row.buildingName }} · {{ row.roomNumber }}</template>
            </el-table-column>
            <el-table-column label="预计到访" width="170">
              <template #default="{ row }">{{ row.expectedArriveAt || '-' }}</template>
            </el-table-column>
            <el-table-column label="来访事由" min-width="180">
              <template #default="{ row }">{{ row.visitReason || '-' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag :type="tagTypeOf(recordStatusMap, row.recordStatus)" effect="light" size="small">
                  {{ labelOf(recordStatusMap, row.recordStatus) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <template v-if="row.recordStatus === 'SUBMITTED'">
                  <el-button link type="success" @click="handleVisitor(row, true)">确认</el-button>
                  <el-button link type="danger" @click="handleVisitor(row, false)">取消</el-button>
                </template>
                <span v-else class="muted">已处理</span>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="暂无访客预约" />
            </template>
          </el-table>

          <div class="pager">
            <el-pagination
              v-model:current-page="visitorQuery.pageNum"
              v-model:page-size="visitorQuery.pageSize"
              :total="visitorTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
              @current-change="loadVisitors"
              @size-change="searchVisitor"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="车辆登记" name="vehicle">
          <div class="toolbar">
            <el-input
              v-model="vehicleQuery.keyword"
              placeholder="车牌号 / 车辆类型"
              clearable
              style="width: 220px"
              @keyup.enter="searchVehicle"
              @clear="searchVehicle"
            />
            <el-select v-model="vehicleQuery.recordStatus" placeholder="记录状态" clearable style="width: 140px" @change="searchVehicle">
              <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-button type="primary" :icon="Search" @click="searchVehicle">查询</el-button>
            <div class="spacer"></div>
            <span class="muted">共 {{ vehicleTotal }} 条登记</span>
          </div>

          <el-table v-loading="vehicleLoading" :data="vehicles" stripe>
            <el-table-column label="车牌号" min-width="140">
              <template #default="{ row }">
                <span class="plate">{{ row.plateNumber }}</span>
              </template>
            </el-table-column>
            <el-table-column label="车辆类型" width="120">
              <template #default="{ row }">{{ row.vehicleType || '-' }}</template>
            </el-table-column>
            <el-table-column label="业主" width="120">
              <template #default="{ row }">{{ row.ownerName || '-' }}</template>
            </el-table-column>
            <el-table-column label="房源" min-width="150">
              <template #default="{ row }">{{ row.buildingName }} · {{ row.roomNumber }}</template>
            </el-table-column>
            <el-table-column label="入场时间" width="170">
              <template #default="{ row }">{{ row.entryAt || '-' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag :type="tagTypeOf(recordStatusMap, row.recordStatus)" effect="light" size="small">
                  {{ labelOf(recordStatusMap, row.recordStatus) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <template v-if="row.recordStatus === 'SUBMITTED'">
                  <el-button link type="success" @click="handleVehicle(row, true)">确认</el-button>
                  <el-button link type="danger" @click="handleVehicle(row, false)">取消</el-button>
                </template>
                <span v-else class="muted">已处理</span>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="暂无车辆登记" />
            </template>
          </el-table>

          <div class="pager">
            <el-pagination
              v-model:current-page="vehicleQuery.pageNum"
              v-model:page-size="vehicleQuery.pageSize"
              :total="vehicleTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
              @current-change="loadVehicles"
              @size-change="searchVehicle"
            />
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import {
  pageVisitors,
  confirmVisitor,
  cancelVisitor,
  pageVehicles,
  confirmVehicle,
  cancelVehicle
} from '@/api'
import { recordStatusMap, labelOf, tagTypeOf, optionsOf } from '@/utils/dict'

const statusOptions = optionsOf(recordStatusMap)

const activeTab = ref('visitor')

const visitors = ref([])
const visitorTotal = ref(0)
const visitorLoading = ref(false)
const visitorQuery = reactive({ keyword: '', recordStatus: '', pageNum: 1, pageSize: 10 })

const vehicles = ref([])
const vehicleTotal = ref(0)
const vehicleLoading = ref(false)
const vehicleQuery = reactive({ keyword: '', recordStatus: '', pageNum: 1, pageSize: 10 })

async function loadVisitors() {
  visitorLoading.value = true
  try {
    const params = { ...visitorQuery }
    if (!params.recordStatus) {
      delete params.recordStatus
    }
    const data = await pageVisitors(params)
    visitors.value = data.list || []
    visitorTotal.value = data.total || 0
  } catch (e) {
    // 拦截器已提示
  } finally {
    visitorLoading.value = false
  }
}

function searchVisitor() {
  visitorQuery.pageNum = 1
  loadVisitors()
}

async function loadVehicles() {
  vehicleLoading.value = true
  try {
    const params = { ...vehicleQuery }
    if (!params.recordStatus) {
      delete params.recordStatus
    }
    const data = await pageVehicles(params)
    vehicles.value = data.list || []
    vehicleTotal.value = data.total || 0
  } catch (e) {
    // 拦截器已提示
  } finally {
    vehicleLoading.value = false
  }
}

function searchVehicle() {
  vehicleQuery.pageNum = 1
  loadVehicles()
}

async function handleVisitor(row, confirm) {
  const action = confirm ? '确认' : '取消'
  try {
    await ElMessageBox.confirm(`确定${action}访客「${row.visitorName}」的预约吗？`, `${action}预约`, {
      confirmButtonText: action,
      cancelButtonText: '再想想',
      type: confirm ? 'info' : 'warning'
    })
  } catch (e) {
    return
  }
  try {
    if (confirm) {
      await confirmVisitor(row.id)
    } else {
      await cancelVisitor(row.id)
    }
    ElMessage.success(`已${action}`)
    loadVisitors()
  } catch (e) {
    // 拦截器已提示
  }
}

async function handleVehicle(row, confirm) {
  const action = confirm ? '确认' : '取消'
  try {
    await ElMessageBox.confirm(`确定${action}车辆「${row.plateNumber}」的登记吗？`, `${action}登记`, {
      confirmButtonText: action,
      cancelButtonText: '再想想',
      type: confirm ? 'info' : 'warning'
    })
  } catch (e) {
    return
  }
  try {
    if (confirm) {
      await confirmVehicle(row.id)
    } else {
      await cancelVehicle(row.id)
    }
    ElMessage.success(`已${action}`)
    loadVehicles()
  } catch (e) {
    // 拦截器已提示
  }
}

onMounted(() => {
  loadVisitors()
  loadVehicles()
})
</script>

<style scoped>
.plate {
  font-family: Consolas, monospace;
  font-weight: 600;
  letter-spacing: 1px;
  color: #1f2d3d;
}
</style>
