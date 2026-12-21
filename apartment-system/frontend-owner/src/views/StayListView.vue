<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">我的入住</h2>
        <p class="page-desc">查看入住记录、下载入住凭证，入住中的房源可直接发起退房申请。</p>
      </div>
      <el-button :icon="Refresh" :loading="loading" @click="loadAll">刷新</el-button>
    </div>

    <div class="panel">
      <div class="toolbar">
        <el-radio-group v-model="filter" @change="loadStays">
          <el-radio-button label="">全部</el-radio-button>
          <el-radio-button label="ACTIVE">入住中</el-radio-button>
          <el-radio-button label="CLOSED">已退房</el-radio-button>
        </el-radio-group>
        <span class="spacer"></span>
        <span class="muted">共 {{ stays.length }} 条记录</span>
      </div>

      <el-table v-loading="loading" :data="stays" stripe>
        <el-table-column label="房源" min-width="150">
          <template #default="{ row }">
            <div class="cell-main">{{ row.buildingName || '公寓' }} · {{ row.roomNumber || '-' }}</div>
            <div class="cell-sub">入住记录 #{{ row.id }}</div>
          </template>
        </el-table-column>

        <el-table-column label="入住时间" width="170">
          <template #default="{ row }">
            {{ formatDateTime(row.actualCheckinAt) }}
          </template>
        </el-table-column>

        <el-table-column label="退房时间" width="170">
          <template #default="{ row }">
            {{ formatDateTime(row.actualCheckoutAt) }}
          </template>
        </el-table-column>

        <el-table-column label="入住状态" width="120">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(stayStatusMap, row.stayStatus)" effect="light" size="small">
              {{ labelOf(stayStatusMap, row.stayStatus) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="入住凭证" width="180">
          <template #default="{ row }">
            <div v-if="row.voucherCode" class="cell-main">{{ row.voucherCode }}</div>
            <el-tag
              :type="tagTypeOf(voucherStatusMap, row.voucherStatus)"
              effect="light"
              size="small"
              class="voucher-tag"
            >
              {{ labelOf(voucherStatusMap, row.voucherStatus) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.voucherStatus === 'VALID'"
              link
              type="primary"
              :loading="downloadingId === row.id"
              @click="handleDownload(row)"
            >
              下载凭证
            </el-button>

            <el-tag
              v-if="pendingCheckout[String(row.roomId)]"
              :type="pendingCheckout[String(row.roomId)].applicationStatus === 'APPROVED' ? 'success' : 'warning'"
              effect="light"
              size="small"
              class="pending-tag"
            >
              {{ pendingCheckout[String(row.roomId)].applicationStatus === 'APPROVED' ? '退房待办结' : '退房审核中' }}
            </el-tag>

            <el-button
              v-else-if="row.stayStatus === 'ACTIVE'"
              link
              type="warning"
              @click="openCheckout(row)"
            >
              申请退房
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-empty
        v-if="!loading && stays.length === 0"
        description="暂无入住记录"
        :image-size="80"
      />
    </div>

    <el-dialog v-model="checkoutVisible" title="申请退房" width="480px">
      <div class="checkout-tip">
        <div class="cell-main">
          {{ currentStay?.buildingName || '公寓' }} · {{ currentStay?.roomNumber || '-' }}
        </div>
        <div class="cell-sub">
          入住时间：{{ formatDateTime(currentStay?.actualCheckinAt) }}
        </div>
      </div>

      <el-form label-position="top">
        <el-form-item label="退房说明">
          <el-input
            v-model="checkoutRemark"
            type="textarea"
            :rows="3"
            maxlength="255"
            show-word-limit
            placeholder="可填写预计退房时间或退房原因（选填）"
          />
        </el-form-item>
      </el-form>

      <div class="dialog-tip">
        提交后需物业审批，审批通过后还需物业办结，入住状态才会变更。
      </div>

      <template #footer>
        <el-button @click="checkoutVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitCheckout">
          提交申请
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import {
  listStays,
  pageApplications,
  downloadVoucher,
  submitCheckOut
} from '@/api'
import {
  stayStatusMap,
  voucherStatusMap,
  labelOf,
  tagTypeOf
} from '@/utils/dict'
import { formatDateTime } from '@/utils/format'
import { saveBlobResponse, newRequestKey } from '@/utils/download'

const stays = ref([])
const filter = ref('')
const loading = ref(false)
const downloadingId = ref(null)

/**
 * roomId -> 退房申请
 * 申请列表真实字段包含 roomId，不包含 relatedStayId。
 * SUBMITTED 表示审核中，APPROVED 表示已审批但尚未办结。
 */
const pendingCheckout = ref({})

const checkoutVisible = ref(false)
const checkoutRemark = ref('')
const currentStay = ref(null)
const submitting = ref(false)

async function loadStays() {
  try {
    const result = await listStays(filter.value ? { stayStatus: filter.value } : {})
    stays.value = Array.isArray(result) ? result : []
  } catch (e) {
    stays.value = []
  }
}

/**
 * 分页读取退房申请，避免固定读取第一页导致历史申请遗漏。
 * 这里只保留当前仍未完成的退房申请。
 */
async function loadPendingCheckout() {
  const pageSize = 50
  let pageNum = 1
  let total = 0
  const applications = []

  try {
    do {
      const result = await pageApplications({
        applicationType: 'CHECK_OUT',
        pageNum,
        pageSize
      })

      const list = Array.isArray(result?.list) ? result.list : []
      applications.push(...list)
      total = Number(result?.total || 0)

      if (list.length === 0 || list.length < pageSize) break
      pageNum += 1
    } while (applications.length < total)

    const map = {}

    applications.forEach(item => {
      if (
        item.roomId !== null &&
        item.roomId !== undefined &&
        ['SUBMITTED', 'APPROVED'].includes(item.applicationStatus)
      ) {
        const key = String(item.roomId)
        const previous = map[key]

        const currentTime = new Date(item.updatedAt || item.submittedAt || 0).getTime()
        const previousTime = previous
          ? new Date(previous.updatedAt || previous.submittedAt || 0).getTime()
          : -1

        if (!previous || currentTime >= previousTime) {
          map[key] = item
        }
      }
    })

    pendingCheckout.value = map
  } catch (e) {
    // 申请查询失败时不阻断入住记录展示。
    pendingCheckout.value = {}
  }
}

async function loadAll() {
  loading.value = true
  try {
    await Promise.all([loadStays(), loadPendingCheckout()])
  } finally {
    loading.value = false
  }
}

async function handleDownload(row) {
  if (downloadingId.value !== null) return

  downloadingId.value = row.id
  try {
    const response = await downloadVoucher(row.id)
    const filename = saveBlobResponse(
      response,
      `入住凭证-${row.voucherCode || row.id}.html`
    )
    ElMessage.success(`已开始下载：${filename}`)
  } catch (e) {
    // 请求拦截器统一处理错误提示。
  } finally {
    downloadingId.value = null
  }
}

function openCheckout(row) {
  if (row.stayStatus !== 'ACTIVE') {
    ElMessage.warning('只有入住中的房屋可以申请退房')
    return
  }

  if (pendingCheckout.value[String(row.roomId)]) {
    ElMessage.warning('该房屋已有未完成的退房申请，请先查看办理进度')
    return
  }

  currentStay.value = row
  checkoutRemark.value = ''
  checkoutVisible.value = true
}

async function submitCheckout() {
  if (!currentStay.value || submitting.value) return

  const stay = currentStay.value

  if (stay.stayStatus !== 'ACTIVE') {
    ElMessage.warning('当前入住记录已不是入住状态，无法提交退房申请')
    return
  }

  if (pendingCheckout.value[String(stay.roomId)]) {
    ElMessage.warning('该房屋已有未完成的退房申请')
    checkoutVisible.value = false
    return
  }

  submitting.value = true
  try {
    await submitCheckOut({
      stayId: stay.id,
      remark: checkoutRemark.value,
      requestKey: newRequestKey('pc-out')
    })

    ElMessage.success('退房申请已提交，请等待物业审批')
    checkoutVisible.value = false
    await loadAll()
  } catch (e) {
    // 请求拦截器统一处理错误提示。
  } finally {
    submitting.value = false
  }
}

onMounted(loadAll)
</script>

<style scoped>
.voucher-tag {
  margin-top: 6px;
}

.pending-tag {
  margin-left: 8px;
}

.checkout-tip {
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
