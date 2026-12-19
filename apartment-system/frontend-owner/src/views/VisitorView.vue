<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">访客预约</h2>
        <p class="page-desc">提前登记来访亲友信息，提交后由物业确认放行。</p>
      </div>
      <div>
        <el-button :icon="Refresh" @click="load">刷新</el-button>
        <el-button type="primary" :icon="Plus" :disabled="!activeStay" @click="openDialog">
          新增预约
        </el-button>
      </div>
    </div>

    <el-alert
      v-if="!activeStay"
      class="stay-alert"
      type="info"
      :closable="false"
      show-icon
      title="当前没有有效入住记录"
      description="只有入住中的业主可以提交访客预约。"
    />

    <div class="panel">
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column label="访客" min-width="130">
          <template #default="{ row }">
            <div class="cell-main">{{ row.visitorName }}</div>
            <div class="cell-sub">{{ row.visitorPhone }}</div>
          </template>
        </el-table-column>
        <el-table-column label="来访时间" width="180">
          <template #default="{ row }">{{ formatDateTime(row.expectedArriveAt) }}</template>
        </el-table-column>
        <el-table-column label="来访事由" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">{{ row.visitReason || '-' }}</template>
        </el-table-column>
        <el-table-column label="关联房源" min-width="140">
          <template #default="{ row }">{{ row.buildingName }} · {{ row.roomNumber }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(recordStatusMap, row.recordStatus)" effect="light" size="small">
              {{ labelOf(recordStatusMap, row.recordStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.recordStatus === 'SUBMITTED'"
              link
              type="danger"
              @click="handleCancel(row)"
            >
              取消
            </el-button>
            <span v-else class="muted">-</span>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="!loading && list.length === 0" description="暂无访客预约" :image-size="80" />
    </div>

    <el-dialog v-model="dialogVisible" title="新增访客预约" width="500px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="访客姓名" prop="visitorName">
          <el-input v-model="form.visitorName" placeholder="请输入访客姓名" maxlength="50" />
        </el-form-item>
        <el-form-item label="联系电话" prop="visitorPhone">
          <el-input v-model="form.visitorPhone" placeholder="11 位手机号" maxlength="11" />
        </el-form-item>
        <el-form-item label="来访时间" prop="expectedArriveAt">
          <el-date-picker
            v-model="form.expectedArriveAt"
            type="datetime"
            placeholder="选择到访时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="来访事由" prop="visitReason">
          <el-input
            v-model="form.visitReason"
            type="textarea"
            :rows="2"
            maxlength="100"
            show-word-limit
            placeholder="例如：探亲访友、家政保洁"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">提交预约</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh, Plus } from '@element-plus/icons-vue'
import { listVisitors, submitVisitor, cancelVisitor, listStays } from '@/api'
import { recordStatusMap, labelOf, tagTypeOf } from '@/utils/dict'
import { formatDateTime } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const activeStay = ref(null)

const dialogVisible = ref(false)
const formRef = ref(null)
const submitting = ref(false)

const form = reactive({
  visitorName: '',
  visitorPhone: '',
  expectedArriveAt: '',
  visitReason: ''
})

const rules = {
  visitorName: [{ required: true, message: '请输入访客姓名', trigger: 'blur' }],
  visitorPhone: [
    { required: true, message: '请输入联系电话', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  expectedArriveAt: [{ required: true, message: '请选择来访时间', trigger: 'change' }]
}

async function load() {
  loading.value = true
  try {
    list.value = await listVisitors()
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

async function loadStay() {
  try {
    const stays = await listStays({ stayStatus: 'ACTIVE' })
    activeStay.value = stays[0] || null
  } catch (e) {
    activeStay.value = null
  }
}

function openDialog() {
  form.visitorName = ''
  form.visitorPhone = ''
  form.expectedArriveAt = ''
  form.visitReason = ''
  dialogVisible.value = true
}

async function submit() {
  if (!formRef.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    await submitVisitor({
      stayId: activeStay.value.id,
      visitorName: form.visitorName,
      visitorPhone: form.visitorPhone,
      expectedArriveAt: form.expectedArriveAt,
      visitReason: form.visitReason
    })
    ElMessage.success('访客预约已提交')
    dialogVisible.value = false
    await load()
  } catch (e) {
    // 错误提示已在请求拦截中统一处理
  } finally {
    submitting.value = false
  }
}

async function handleCancel(row) {
  try {
    await ElMessageBox.confirm(`确定取消「${row.visitorName}」的访客预约吗？`, '提示', {
      confirmButtonText: '取消预约',
      cancelButtonText: '返回',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await cancelVisitor(row.id)
    ElMessage.success('已取消预约')
    await load()
  } catch (e) {
    // 错误提示已在请求拦截中统一处理
  }
}

onMounted(async () => {
  await Promise.all([load(), loadStay()])
})
</script>

<style scoped>
.stay-alert {
  margin-bottom: 16px;
}
</style>
