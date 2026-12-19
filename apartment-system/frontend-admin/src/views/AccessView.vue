<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">门禁权限</h2>
        <p class="page-desc">入住确认后会自动生成待配置记录，在此为住户开通对应门禁区域</p>
      </div>
    </div>

    <div class="panel">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="门禁区域" name="area">
          <div class="toolbar">
            <span class="muted">共 {{ areas.length }} 个门禁区域</span>
            <div class="spacer"></div>
            <el-button type="primary" :icon="Plus" @click="openArea()">新增区域</el-button>
          </div>

          <el-table v-loading="areaLoading" :data="areas" stripe>
            <el-table-column label="区域编码" prop="areaCode" width="140" />
            <el-table-column label="区域名称" prop="areaName" min-width="160" />
            <el-table-column label="所属楼宇" min-width="140">
              <template #default="{ row }">{{ buildingName(row.buildingId) }}</template>
            </el-table-column>
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag :type="row.areaStatus === 'ENABLED' ? 'success' : 'info'" effect="light" size="small">
                  {{ row.areaStatus === 'ENABLED' ? '启用' : '停用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openArea(row)">编辑</el-button>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="暂无门禁区域" />
            </template>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="门禁授权" name="permission">
          <div class="toolbar">
            <el-select v-model="permQuery.permissionStatus" placeholder="权限状态" clearable style="width: 150px" @change="loadPermissions">
              <el-option v-for="item in permissionOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-input
              v-model="permQuery.ownerId"
              placeholder="住户ID"
              clearable
              style="width: 140px"
              @keyup.enter="loadPermissions"
              @clear="loadPermissions"
            />
            <el-button type="primary" :icon="Search" @click="loadPermissions">查询</el-button>
            <div class="spacer"></div>
            <el-button type="primary" :icon="Key" @click="openGrant()">配置授权</el-button>
          </div>

          <el-table v-loading="permLoading" :data="permissions" stripe>
            <el-table-column label="业主" min-width="110">
              <template #default="{ row }">{{ row.ownerName || '-' }}</template>
            </el-table-column>
            <el-table-column label="房源" min-width="150">
              <template #default="{ row }">
                <div class="cell-main">{{ row.buildingName || '-' }} · {{ row.roomNumber || '-' }}</div>
                <div class="cell-sub">入住记录 {{ row.stayId }}</div>
              </template>
            </el-table-column>
            <el-table-column label="授权区域" min-width="160">
              <template #default="{ row }">{{ row.areaName || row.accessScope || '待配置' }}</template>
            </el-table-column>
            <el-table-column label="生效时间" width="170">
              <template #default="{ row }">{{ row.effectiveAt || '-' }}</template>
            </el-table-column>
            <el-table-column label="失效时间" width="170">
              <template #default="{ row }">{{ row.expireAt || '长期有效' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag :type="tagTypeOf(permissionStatusMap, row.permissionStatus)" effect="light" size="small">
                  {{ labelOf(permissionStatusMap, row.permissionStatus) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button v-if="row.permissionStatus === 'PENDING'" link type="primary" @click="openGrant(row)">
                  配置
                </el-button>
                <el-button v-if="row.permissionStatus === 'VALID'" link type="danger" @click="revoke(row)">撤销</el-button>
                <span v-if="row.permissionStatus === 'INVALID'" class="muted">已失效</span>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="暂无授权记录" />
            </template>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>

    <!-- 区域编辑 -->
    <el-dialog v-model="areaVisible" :title="areaForm.id ? '编辑门禁区域' : '新增门禁区域'" width="460px">
      <el-form ref="areaFormRef" :model="areaForm" :rules="areaRules" label-width="88px">
        <el-form-item label="区域编码" prop="areaCode">
          <el-input v-model="areaForm.areaCode" :disabled="!!areaForm.id" placeholder="如 A-GATE" />
        </el-form-item>
        <el-form-item label="区域名称" prop="areaName">
          <el-input v-model="areaForm.areaName" placeholder="如 A 栋单元门" />
        </el-form-item>
        <el-form-item label="所属楼宇" prop="buildingId">
          <el-select v-model="areaForm.buildingId" :disabled="!!areaForm.id" placeholder="请选择楼宇" style="width: 100%">
            <el-option v-for="item in buildings" :key="item.id" :label="item.buildingName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="areaForm.areaStatus">
            <el-radio value="ENABLED">启用</el-radio>
            <el-radio value="DISABLED">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="areaVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitArea">保存</el-button>
      </template>
    </el-dialog>

    <!-- 授权配置 -->
    <el-dialog v-model="grantVisible" title="配置门禁授权" width="480px">
      <el-form ref="grantFormRef" :model="grantForm" :rules="grantRules" label-width="94px">
        <el-form-item label="入住记录ID" prop="stayId">
          <el-input v-model="grantForm.stayId" placeholder="正式入住记录的 ID" :disabled="!!grantForm.lockStay" />
        </el-form-item>
        <el-form-item label="授权区域" prop="accessScope">
          <el-select v-model="grantForm.accessScope" placeholder="请选择门禁区域" style="width: 100%">
            <el-option
              v-for="item in enabledAreas"
              :key="item.id"
              :label="`${item.areaName}（${buildingName(item.buildingId)}）`"
              :value="item.areaCode"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="生效时间">
          <el-date-picker
            v-model="grantForm.effectiveAt"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="默认立即生效"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="失效时间">
          <el-date-picker
            v-model="grantForm.expireAt"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="不填表示长期有效"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <el-alert
        title="授权区域需与入住房间所属楼宇一致，同一区域不能重复授权。"
        type="info"
        :closable="false"
        show-icon
      />
      <template #footer>
        <el-button @click="grantVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitGrant">确认授权</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Key } from '@element-plus/icons-vue'
import {
  listAccessAreas,
  createAccessArea,
  updateAccessArea,
  listPermissions,
  grantPermission,
  revokePermission,
  listBuildings
} from '@/api'
import { permissionStatusMap, labelOf, tagTypeOf, optionsOf } from '@/utils/dict'

const permissionOptions = optionsOf(permissionStatusMap)

const activeTab = ref('area')
const submitting = ref(false)
const buildings = ref([])
const areas = ref([])
const areaLoading = ref(false)

const permissions = ref([])
const permLoading = ref(false)
const permQuery = reactive({ permissionStatus: '', ownerId: '' })

const areaVisible = ref(false)
const areaFormRef = ref(null)
const areaForm = reactive({
  id: null,
  areaCode: '',
  areaName: '',
  buildingId: null,
  areaStatus: 'ENABLED'
})

const areaRules = {
  areaCode: [{ required: true, message: '请输入区域编码', trigger: 'blur' }],
  areaName: [{ required: true, message: '请输入区域名称', trigger: 'blur' }],
  buildingId: [{ required: true, message: '请选择楼宇', trigger: 'change' }]
}

const grantVisible = ref(false)
const grantFormRef = ref(null)
const grantForm = reactive({
  stayId: '',
  accessScope: '',
  effectiveAt: '',
  expireAt: '',
  lockStay: false
})

const grantRules = {
  stayId: [{ required: true, message: '请输入入住记录ID', trigger: 'blur' }],
  accessScope: [{ required: true, message: '请选择授权区域', trigger: 'change' }]
}

const enabledAreas = computed(() => areas.value.filter((item) => item.areaStatus === 'ENABLED'))

function buildingName(id) {
  const item = buildings.value.find((b) => b.id === id)
  return item ? item.buildingName : '未知楼宇'
}

async function loadBase() {
  try {
    const [buildingList, areaList] = await Promise.all([listBuildings(), listAccessAreas()])
    buildings.value = buildingList || []
    areas.value = areaList || []
  } catch (e) {
    // 拦截器已提示
  }
}

async function loadAreas() {
  areaLoading.value = true
  try {
    areas.value = (await listAccessAreas()) || []
  } catch (e) {
    // 拦截器已提示
  } finally {
    areaLoading.value = false
  }
}

async function loadPermissions() {
  permLoading.value = true
  try {
    const params = {}
    if (permQuery.permissionStatus) {
      params.permissionStatus = permQuery.permissionStatus
    }
    if (permQuery.ownerId) {
      params.ownerId = permQuery.ownerId
    }
    permissions.value = (await listPermissions(params)) || []
  } catch (e) {
    // 拦截器已提示
  } finally {
    permLoading.value = false
  }
}

function openArea(row) {
  areaForm.id = row ? row.id : null
  areaForm.areaCode = row ? row.areaCode : ''
  areaForm.areaName = row ? row.areaName : ''
  areaForm.buildingId = row ? row.buildingId : null
  areaForm.areaStatus = row ? row.areaStatus : 'ENABLED'
  areaVisible.value = true
}

async function submitArea() {
  const valid = await areaFormRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    const payload = {
      areaCode: areaForm.areaCode,
      areaName: areaForm.areaName,
      buildingId: areaForm.buildingId,
      areaStatus: areaForm.areaStatus
    }
    if (areaForm.id) {
      await updateAccessArea(areaForm.id, payload)
    } else {
      await createAccessArea(payload)
    }
    ElMessage.success('保存成功')
    areaVisible.value = false
    loadAreas()
  } catch (e) {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

function openGrant(row) {
  grantForm.stayId = row ? String(row.stayId) : ''
  grantForm.accessScope = row && row.accessScope ? row.accessScope : ''
  grantForm.effectiveAt = ''
  grantForm.expireAt = ''
  grantForm.lockStay = !!row
  grantVisible.value = true
}

async function submitGrant() {
  const valid = await grantFormRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    await grantPermission({
      stayId: Number(grantForm.stayId),
      accessScope: grantForm.accessScope,
      effectiveAt: grantForm.effectiveAt || null,
      expireAt: grantForm.expireAt || null
    })
    ElMessage.success('授权成功')
    grantVisible.value = false
    loadPermissions()
  } catch (e) {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

async function revoke(row) {
  try {
    await ElMessageBox.confirm(
      `确定撤销「${row.ownerName}」在「${row.areaName || row.accessScope}」的门禁授权吗？`,
      '撤销授权',
      { confirmButtonText: '撤销', cancelButtonText: '取消', type: 'warning' }
    )
  } catch (e) {
    return
  }
  try {
    await revokePermission(row.id)
    ElMessage.success('已撤销')
    loadPermissions()
  } catch (e) {
    // 拦截器已提示
  }
}

onMounted(async () => {
  await loadBase()
  loadPermissions()
})
</script>
