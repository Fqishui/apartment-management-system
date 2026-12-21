<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">房源运营</h2>
        <p class="page-desc">维护楼宇信息与房间状态，房间停用后业主无法再申请</p>
      </div>
    </div>

    <div class="panel">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="楼宇管理" name="building">
          <div class="toolbar">
            <span class="muted">共 {{ buildings.length }} 栋楼宇</span>
            <div class="spacer"></div>
            <el-button type="primary" :icon="Plus" @click="openBuilding()">新增楼宇</el-button>
          </div>

          <el-table v-loading="buildingLoading" :data="buildings" stripe>
            <el-table-column label="楼宇编码" prop="buildingCode" width="130" />
            <el-table-column label="楼宇名称" prop="buildingName" min-width="150" />
            <el-table-column label="地址说明" prop="addressDesc" min-width="220">
              <template #default="{ row }">{{ row.addressDesc || '-' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag :type="row.buildingStatus === 'ENABLED' ? 'success' : 'info'" effect="light" size="small">
                  {{ row.buildingStatus === 'ENABLED' ? '启用' : '停用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openBuilding(row)">编辑</el-button>
                <el-button link type="danger" @click="removeBuilding(row)">删除</el-button>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="还没有楼宇" />
            </template>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="房间管理" name="room">
          <div class="toolbar">
            <el-select v-model="roomQuery.buildingId" placeholder="全部楼宇" clearable style="width: 170px" @change="searchRoom">
              <el-option v-for="item in buildings" :key="item.id" :label="item.buildingName" :value="item.id" />
            </el-select>
            <el-select v-model="roomQuery.useStatus" placeholder="房间状态" clearable style="width: 140px" @change="searchRoom">
              <el-option v-for="item in roomOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-input
              v-model="roomQuery.keyword"
              placeholder="房间号"
              clearable
              style="width: 180px"
              @keyup.enter="searchRoom"
              @clear="searchRoom"
            />
            <el-button type="primary" :icon="Search" @click="searchRoom">查询</el-button>
            <el-button :icon="RefreshLeft" @click="resetRoom">重置</el-button>
            <div class="spacer"></div>
            <el-button type="primary" :icon="Plus" @click="openRoom()">新增房间</el-button>
          </div>

          <el-table v-loading="roomLoading" :data="rooms" stripe>
            <el-table-column label="房间" min-width="150">
              <template #default="{ row }">
                <div class="cell-main">{{ row.buildingName }} · {{ row.roomNumber }}</div>
                <div class="cell-sub">{{ row.layoutDesc || '未填写户型' }}</div>
              </template>
            </el-table-column>
            <el-table-column label="房源说明" min-width="240">
              <template #default="{ row }">{{ row.publicDesc || '-' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag :type="tagTypeOf(roomStatusMap, row.useStatus)" effect="light" size="small">
                  {{ labelOf(roomStatusMap, row.useStatus) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="200" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openRoom(row)">编辑</el-button>
                <el-button
                  link
                  :type="row.useStatus === 'DISABLED' ? 'success' : 'warning'"
                  :disabled="row.useStatus === 'OCCUPIED'"
                  @click="toggleRoom(row)"
                >
                  {{ row.useStatus === 'DISABLED' ? '启用' : '停用' }}
                </el-button>
                <el-button link type="danger" :disabled="row.useStatus !== 'VACANT'" @click="removeRoom(row)">
                  删除
                </el-button>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="暂无房间数据" />
            </template>
          </el-table>

          <div class="pager">
            <el-pagination
              v-model:current-page="roomQuery.pageNum"
              v-model:page-size="roomQuery.pageSize"
              :total="roomTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
              @current-change="loadRooms"
              @size-change="searchRoom"
            />
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <!-- 楼宇编辑 -->
    <el-dialog v-model="buildingVisible" :title="buildingForm.id ? '编辑楼宇' : '新增楼宇'" width="460px">
      <el-form ref="buildingFormRef" :model="buildingForm" :rules="buildingRules" label-width="88px">
        <el-form-item label="楼宇编码" prop="buildingCode">
          <el-input v-model="buildingForm.buildingCode" :disabled="!!buildingForm.id" placeholder="如 A" />
        </el-form-item>
        <el-form-item label="楼宇名称" prop="buildingName">
          <el-input v-model="buildingForm.buildingName" placeholder="如 A 栋" />
        </el-form-item>
        <el-form-item label="地址说明">
          <el-input v-model="buildingForm.addressDesc" type="textarea" :rows="2" placeholder="园区位置、单元说明等" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="buildingForm.buildingStatus">
            <el-radio value="ENABLED">启用</el-radio>
            <el-radio value="DISABLED">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="buildingVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitBuilding">保存</el-button>
      </template>
    </el-dialog>

    <!-- 房间编辑 -->
    <el-dialog v-model="roomVisible" :title="roomForm.id ? '编辑房间' : '新增房间'" width="500px">
      <el-form ref="roomFormRef" :model="roomForm" :rules="roomRules" label-width="88px">
        <el-form-item label="所属楼宇" prop="buildingId">
          <el-select v-model="roomForm.buildingId" :disabled="!!roomForm.id" placeholder="请选择楼宇" style="width: 100%">
            <el-option v-for="item in buildings" :key="item.id" :label="item.buildingName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="房间号" prop="roomNumber">
          <el-input v-model="roomForm.roomNumber" placeholder="如 101" />
        </el-form-item>
        <el-form-item label="户型说明">
          <el-input v-model="roomForm.layoutDesc" placeholder="如 一室一厅 / 45㎡" />
        </el-form-item>
        <el-form-item label="房源说明">
          <el-input
            v-model="roomForm.publicDesc"
            type="textarea"
            :rows="3"
            placeholder="面向业主展示的房源介绍"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="roomVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitRoom">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, RefreshLeft } from '@element-plus/icons-vue'
import {
  listBuildings,
  createBuilding,
  updateBuilding,
  deleteBuilding,
  pageRooms,
  createRoom,
  updateRoom,
  changeRoomStatus,
  deleteRoom
} from '@/api'
import { roomStatusMap, labelOf, tagTypeOf, optionsOf } from '@/utils/dict'

const roomOptions = optionsOf(roomStatusMap)

const activeTab = ref('building')
const submitting = ref(false)

// ---------- 楼宇 ----------
const buildings = ref([])
const buildingLoading = ref(false)

const buildingVisible = ref(false)
const buildingFormRef = ref(null)
const buildingForm = reactive({
  id: null,
  buildingCode: '',
  buildingName: '',
  addressDesc: '',
  buildingStatus: 'ENABLED'
})

const buildingRules = {
  buildingCode: [{ required: true, message: '请输入楼宇编码', trigger: 'blur' }],
  buildingName: [{ required: true, message: '请输入楼宇名称', trigger: 'blur' }]
}

async function loadBuildings() {
  buildingLoading.value = true
  try {
    buildings.value = (await listBuildings()) || []
  } catch (e) {
    // 拦截器已提示
  } finally {
    buildingLoading.value = false
  }
}

function openBuilding(row) {
  buildingForm.id = row ? row.id : null
  buildingForm.buildingCode = row ? row.buildingCode : ''
  buildingForm.buildingName = row ? row.buildingName : ''
  buildingForm.addressDesc = row ? row.addressDesc : ''
  buildingForm.buildingStatus = row ? row.buildingStatus : 'ENABLED'
  buildingVisible.value = true
}

async function submitBuilding() {
  const valid = await buildingFormRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    const payload = {
      buildingCode: buildingForm.buildingCode,
      buildingName: buildingForm.buildingName,
      addressDesc: buildingForm.addressDesc,
      buildingStatus: buildingForm.buildingStatus
    }
    if (buildingForm.id) {
      await updateBuilding(buildingForm.id, payload)
    } else {
      await createBuilding(payload)
    }
    ElMessage.success('保存成功')
    buildingVisible.value = false
    loadBuildings()
    loadRooms()
  } catch (e) {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

async function removeBuilding(row) {
  try {
    await ElMessageBox.confirm(`确定删除楼宇「${row.buildingName}」吗？`, '删除楼宇', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteBuilding(row.id)
    ElMessage.success('已删除')
    loadBuildings()
  } catch (e) {
    // 拦截器已提示
  }
}

// ---------- 房间 ----------
const rooms = ref([])
const roomTotal = ref(0)
const roomLoading = ref(false)

const roomQuery = reactive({
  buildingId: null,
  useStatus: '',
  keyword: '',
  pageNum: 1,
  pageSize: 10
})

const roomVisible = ref(false)
const roomFormRef = ref(null)
const roomForm = reactive({
  id: null,
  buildingId: null,
  roomNumber: '',
  layoutDesc: '',
  publicDesc: ''
})

const roomRules = {
  buildingId: [{ required: true, message: '请选择楼宇', trigger: 'change' }],
  roomNumber: [{ required: true, message: '请输入房间号', trigger: 'blur' }]
}

async function loadRooms() {
  roomLoading.value = true
  try {
    const params = { ...roomQuery }
    if (!params.buildingId) {
      delete params.buildingId
    }
    if (!params.useStatus) {
      delete params.useStatus
    }
    const data = await pageRooms(params)
    rooms.value = data.list || []
    roomTotal.value = data.total || 0
  } catch (e) {
    // 拦截器已提示
  } finally {
    roomLoading.value = false
  }
}

function searchRoom() {
  roomQuery.pageNum = 1
  loadRooms()
}

function resetRoom() {
  roomQuery.buildingId = null
  roomQuery.useStatus = ''
  roomQuery.keyword = ''
  searchRoom()
}

function openRoom(row) {
  roomForm.id = row ? row.id : null
  roomForm.buildingId = row ? row.buildingId : null
  roomForm.roomNumber = row ? row.roomNumber : ''
  roomForm.layoutDesc = row ? row.layoutDesc : ''
  roomForm.publicDesc = row ? row.publicDesc : ''
  roomVisible.value = true
}

async function submitRoom() {
  const valid = await roomFormRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    const payload = {
      buildingId: roomForm.buildingId,
      roomNumber: roomForm.roomNumber,
      layoutDesc: roomForm.layoutDesc,
      publicDesc: roomForm.publicDesc
    }
    if (roomForm.id) {
      await updateRoom(roomForm.id, payload)
    } else {
      await createRoom(payload)
    }
    ElMessage.success('保存成功')
    roomVisible.value = false
    loadRooms()
  } catch (e) {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

async function toggleRoom(row) {
  const disable = row.useStatus !== 'DISABLED'
  const text = disable ? '停用' : '启用'
  try {
    await ElMessageBox.confirm(`确定${text}房间「${row.buildingName} ${row.roomNumber}」吗？`, '提示', {
      confirmButtonText: text,
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await changeRoomStatus(row.id, disable)
    ElMessage.success(`已${text}`)
    loadRooms()
  } catch (e) {
    // 拦截器已提示
  }
}

async function removeRoom(row) {
  try {
    await ElMessageBox.confirm(`确定删除房间「${row.buildingName} ${row.roomNumber}」吗？`, '删除房间', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteRoom(row.id)
    ElMessage.success('已删除')
    loadRooms()
  } catch (e) {
    // 拦截器已提示
  }
}

onMounted(() => {
  loadBuildings()
  loadRooms()
})
</script>
