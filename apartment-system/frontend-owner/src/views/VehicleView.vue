<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">车辆登记</h2>
        <p class="page-desc">登记常用车辆信息，提交后由物业确认并录入道闸系统。</p>
      </div>
      <div>
        <el-button :icon="Refresh" @click="load">刷新</el-button>
        <el-button type="primary" :icon="Plus" :disabled="!activeStay" @click="openDialog">
          新增车辆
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
      description="只有入住中的业主可以登记车辆。"
    />

    <div class="panel">
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column label="车牌号" width="140">
          <template #default="{ row }">
            <span class="plate">{{ row.plateNumber }}</span>
          </template>
        </el-table-column>
        <el-table-column label="车辆类型" width="130">
          <template #default="{ row }">{{ row.vehicleType || '-' }}</template>
        </el-table-column>
        <el-table-column label="关联房源" min-width="150">
          <template #default="{ row }">{{ row.buildingName }} · {{ row.roomNumber }}</template>
        </el-table-column>
        <el-table-column label="登记时间" width="180">
          <template #default="{ row }">{{ formatDateTime(row.entryAt) }}</template>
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

      <el-empty v-if="!loading && list.length === 0" description="暂无车辆登记" :image-size="80" />
    </div>

    <el-dialog v-model="dialogVisible" title="新增车辆登记" width="480px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="车牌号" prop="plateNumber">
          <el-input v-model="form.plateNumber" placeholder="例如：京A12345" maxlength="10" />
        </el-form-item>
        <el-form-item label="车辆类型" prop="vehicleType">
          <el-select v-model="form.vehicleType" placeholder="请选择车辆类型" style="width: 100%">
            <el-option label="小型汽车" value="小型汽车" />
            <el-option label="新能源车" value="新能源车" />
            <el-option label="SUV" value="SUV" />
            <el-option label="其他" value="其他" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">提交登记</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh, Plus } from '@element-plus/icons-vue'
import { listVehicles, submitVehicle, cancelVehicle, listStays } from '@/api'
import { recordStatusMap, labelOf, tagTypeOf } from '@/utils/dict'
import { formatDateTime } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const activeStay = ref(null)

const dialogVisible = ref(false)
const formRef = ref(null)
const submitting = ref(false)

const form = reactive({
  plateNumber: '',
  vehicleType: '小型汽车'
})

const rules = {
  plateNumber: [
    { required: true, message: '请输入车牌号', trigger: 'blur' },
    {
      pattern: /^[\u4e00-\u9fa5][A-Z][A-Z0-9]{5,6}$/,
      message: '车牌号格式不正确，例如：京A12345',
      trigger: 'blur'
    }
  ],
  vehicleType: [{ required: true, message: '请选择车辆类型', trigger: 'change' }]
}

async function load() {
  loading.value = true
  try {
    list.value = await listVehicles()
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
  form.plateNumber = ''
  form.vehicleType = '小型汽车'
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
    await submitVehicle({
      stayId: activeStay.value.id,
      plateNumber: form.plateNumber.toUpperCase(),
      vehicleType: form.vehicleType
    })
    ElMessage.success('车辆登记已提交')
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
    await ElMessageBox.confirm(`确定取消车辆「${row.plateNumber}」的登记吗？`, '提示', {
      confirmButtonText: '取消登记',
      cancelButtonText: '返回',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await cancelVehicle(row.id)
    ElMessage.success('已取消登记')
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

.plate {
  font-family: 'Consolas', 'Courier New', monospace;
  font-weight: 600;
  letter-spacing: 1px;
}
</style>
