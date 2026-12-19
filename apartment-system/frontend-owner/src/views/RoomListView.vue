<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">房源中心</h2>
        <p class="page-desc">浏览小区房源，选择空置房源在线提交入住申请。</p>
      </div>
      <el-button :icon="Refresh" @click="load">刷新</el-button>
    </div>

    <el-alert
      v-if="auth.auditStatus !== 'APPROVED'"
      class="audit-alert"
      type="warning"
      :closable="false"
      show-icon
      title="账号尚未通过审核"
      description="审核通过后才能提交入住申请，当前可以浏览房源信息。"
    />

    <div class="panel">
      <div class="toolbar">
        <el-select v-model="query.buildingId" placeholder="全部楼宇" clearable style="width: 160px">
          <el-option
            v-for="item in buildings"
            :key="item.id"
            :label="item.buildingName"
            :value="item.id"
          />
        </el-select>
        <el-select v-model="query.useStatus" placeholder="全部状态" clearable style="width: 140px">
          <el-option label="空置" value="VACANT" />
          <el-option label="已入住" value="OCCUPIED" />
        </el-select>
        <el-input
          v-model="query.keyword"
          placeholder="搜索房间号或户型"
          clearable
          style="width: 220px"
          @keyup.enter="handleSearch"
        />
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" stripe empty-text="暂无符合条件的房源">
        <el-table-column label="楼栋" width="120">
          <template #default="{ row }">{{ row.buildingName }}</template>
        </el-table-column>
        <el-table-column label="房间号" width="110">
          <template #default="{ row }">
            <span class="cell-main">{{ row.roomNumber }}</span>
          </template>
        </el-table-column>
        <el-table-column label="户型" min-width="140">
          <template #default="{ row }">{{ row.layoutDesc || '-' }}</template>
        </el-table-column>
        <el-table-column label="房源说明" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">{{ row.publicDesc || '-' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(roomStatusMap, row.useStatus)" effect="light" size="small">
              {{ labelOf(roomStatusMap, row.useStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-tooltip
              :disabled="canApply(row)"
              content="仅空置房源可申请，且账号需审核通过"
              placement="top"
            >
              <span class="apply-wrap">
                <el-button
                  type="primary"
                  size="small"
                  :disabled="!canApply(row)"
                  @click="openApply(row)"
                >
                  申请入住
                </el-button>
              </span>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @size-change="load"
          @current-change="load"
        />
      </div>
    </div>

    <el-drawer v-model="detailVisible" title="房源详情" size="420px">
      <div v-if="currentRoom">
        <div class="detail-title">{{ currentRoom.buildingName }} · {{ currentRoom.roomNumber }}</div>
        <el-descriptions :column="1" border class="detail-desc">
          <el-descriptions-item label="户型">{{ currentRoom.layoutDesc || '-' }}</el-descriptions-item>
          <el-descriptions-item label="房源状态">
            <el-tag :type="tagTypeOf(roomStatusMap, currentRoom.useStatus)" effect="light" size="small">
              {{ labelOf(roomStatusMap, currentRoom.useStatus) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="房源说明">{{ currentRoom.publicDesc || '-' }}</el-descriptions-item>
        </el-descriptions>
        <el-button
          type="primary"
          class="detail-apply"
          :disabled="!canApply(currentRoom)"
          @click="openApply(currentRoom)"
        >
          申请入住
        </el-button>
      </div>
    </el-drawer>

    <el-dialog v-model="applyVisible" title="提交入住申请" width="480px">
      <div class="apply-room">
        <div class="cell-main">{{ currentRoom?.buildingName }} · {{ currentRoom?.roomNumber }}</div>
        <div class="cell-sub">{{ currentRoom?.layoutDesc || '户型信息待完善' }}</div>
      </div>
      <el-form label-position="top">
        <el-form-item label="申请说明">
          <el-input
            v-model="applyRemark"
            type="textarea"
            :rows="3"
            maxlength="255"
            show-word-limit
            placeholder="可填写入住人数、预计入住时间等信息（选填）"
          />
        </el-form-item>
      </el-form>
      <div class="dialog-tip">提交后由管理员审批，审批通过并确认入住后将生成入住记录与凭证。</div>
      <template #footer>
        <el-button @click="applyVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitApply">提交申请</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Refresh, Search } from '@element-plus/icons-vue'
import { listBuildings, pageRooms, submitCheckIn, getProfile } from '@/api'
import { useAuthStore } from '@/store/auth'
import { roomStatusMap, labelOf, tagTypeOf } from '@/utils/dict'
import { newRequestKey } from '@/utils/download'

const router = useRouter()
const auth = useAuthStore()

const buildings = ref([])
const list = ref([])
const total = ref(0)
const loading = ref(false)

const query = reactive({
  buildingId: '',
  useStatus: '',
  keyword: '',
  pageNum: 1,
  pageSize: 10
})

const detailVisible = ref(false)
const currentRoom = ref(null)

const applyVisible = ref(false)
const applyRemark = ref('')
const submitting = ref(false)

function canApply(row) {
  return row.useStatus === 'VACANT' && auth.auditStatus === 'APPROVED'
}

async function load() {
  loading.value = true
  try {
    const params = { pageNum: query.pageNum, pageSize: query.pageSize }
    if (query.buildingId) {
      params.buildingId = query.buildingId
    }
    if (query.useStatus) {
      params.useStatus = query.useStatus
    }
    if (query.keyword) {
      params.keyword = query.keyword
    }
    const result = await pageRooms(params)
    list.value = result.list || []
    total.value = result.total || 0
  } catch (e) {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

async function loadBuildings() {
  try {
    buildings.value = await listBuildings()
  } catch (e) {
    buildings.value = []
  }
}

/** 刷新账号审核状态，避免登录后管理员刚通过审核仍显示未认证 */
async function refreshProfile() {
  try {
    const profile = await getProfile()
    auth.updateUser({ auditStatus: profile.auditStatus, displayName: profile.displayName })
  } catch (e) {
    // 忽略，保持登录时状态
  }
}

function handleSearch() {
  query.pageNum = 1
  load()
}

function handleReset() {
  query.buildingId = ''
  query.useStatus = ''
  query.keyword = ''
  query.pageNum = 1
  load()
}

function openDetail(row) {
  currentRoom.value = row
  detailVisible.value = true
}

function openApply(row) {
  currentRoom.value = row
  applyRemark.value = ''
  applyVisible.value = true
}

async function submitApply() {
  if (!currentRoom.value) {
    return
  }
  submitting.value = true
  try {
    await submitCheckIn({
      roomId: currentRoom.value.id,
      remark: applyRemark.value,
      requestKey: newRequestKey('pc-in')
    })
    ElMessage.success('入住申请已提交，请等待管理员审批')
    applyVisible.value = false
    detailVisible.value = false
    router.push('/applications')
  } catch (e) {
    // 错误提示已在请求拦截中统一处理
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  await Promise.all([loadBuildings(), load(), refreshProfile()])
})
</script>

<style scoped>
.audit-alert {
  margin-bottom: 16px;
}

.apply-wrap {
  display: inline-block;
  margin-left: 6px;
}

.detail-title {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 16px;
}

.detail-desc {
  margin-bottom: 18px;
}

.detail-apply {
  width: 100%;
}

.apply-room {
  padding: 12px 14px;
  border-radius: 8px;
  background: #f7f9fd;
  margin-bottom: 16px;
}

.dialog-tip {
  font-size: 12px;
  color: var(--text-sub);
  line-height: 1.7;
}
</style>
