<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">业主与住户服务</h2>
        <p class="page-desc">业主注册后需审核通过，才能办理入住、门禁等日常业务</p>
      </div>
    </div>

    <div class="panel">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="用户名 / 姓名 / 手机号"
          clearable
          style="width: 240px"
          @keyup.enter="search"
          @clear="search"
        />
        <el-select v-model="query.auditStatus" placeholder="审核状态" clearable style="width: 150px" @change="search">
          <el-option v-for="item in auditOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="RefreshLeft" @click="reset">重置</el-button>
        <div class="spacer"></div>
        <span class="muted">共 {{ total }} 位业主账号</span>
      </div>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column label="账号" min-width="170">
          <template #default="{ row }">
            <div class="cell-main">{{ row.displayName || row.username }}</div>
            <div class="cell-sub">{{ row.username }}</div>
          </template>
        </el-table-column>
        <el-table-column label="真实姓名" width="110">
          <template #default="{ row }">{{ row.realName || '-' }}</template>
        </el-table-column>
        <el-table-column label="手机号" width="130">
          <template #default="{ row }">{{ row.phone || '-' }}</template>
        </el-table-column>
        <el-table-column label="审核状态" width="110">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(auditStatusMap, row.auditStatus)" effect="light" size="small">
              {{ labelOf(auditStatusMap, row.auditStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="账号状态" width="110">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(accountStatusMap, row.accountStatus)" effect="plain" size="small">
              {{ labelOf(accountStatusMap, row.accountStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="注册时间" width="170">
          <template #default="{ row }">{{ row.createdAt || '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openAudit(row)">审核</el-button>
            <el-button link :type="row.accountStatus === 'ENABLED' ? 'warning' : 'success'" @click="toggleStatus(row)">
              {{ row.accountStatus === 'ENABLED' ? '停用' : '启用' }}
            </el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无业主账号" />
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

    <el-dialog v-model="auditVisible" title="账号审核" width="440px">
      <div class="audit-target">
        <span class="audit-name">{{ current.displayName || current.username }}</span>
        <span class="muted">{{ current.username }} · {{ current.phone || '未填写手机号' }}</span>
      </div>
      <el-form label-width="82px">
        <el-form-item label="审核结果">
          <el-radio-group v-model="auditForm.approved">
            <el-radio :value="true">通过</el-radio>
            <el-radio :value="false">驳回</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="审核意见">
          <el-input
            v-model="auditForm.opinion"
            type="textarea"
            :rows="3"
            maxlength="120"
            show-word-limit
            placeholder="可填写审核说明，驳回时建议写明原因"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="auditVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitAudit">提交审核</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, RefreshLeft } from '@element-plus/icons-vue'
import { pageUsers, auditUser, changeUserStatus, deleteUser } from '@/api'
import { auditStatusMap, accountStatusMap, labelOf, tagTypeOf, optionsOf } from '@/utils/dict'

const auditOptions = optionsOf(auditStatusMap)

const loading = ref(false)
const submitting = ref(false)
const list = ref([])
const total = ref(0)

const query = reactive({
  keyword: '',
  auditStatus: '',
  pageNum: 1,
  pageSize: 10
})

const auditVisible = ref(false)
const current = ref({})
const auditForm = reactive({ approved: true, opinion: '' })

async function load() {
  loading.value = true
  try {
    const data = await pageUsers({ ...query })
    list.value = data.list || []
    total.value = data.total || 0
  } catch (e) {
    // 拦截器已提示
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
  query.auditStatus = ''
  search()
}

function openAudit(row) {
  current.value = row
  auditForm.approved = row.auditStatus !== 'REJECTED'
  auditForm.opinion = ''
  auditVisible.value = true
}

async function submitAudit() {
  submitting.value = true
  try {
    await auditUser(current.value.id, { ...auditForm })
    ElMessage.success('审核完成')
    auditVisible.value = false
    load()
  } catch (e) {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

async function toggleStatus(row) {
  const enable = row.accountStatus !== 'ENABLED'
  const text = enable ? '启用' : '停用'
  try {
    await ElMessageBox.confirm(`确定${text}账号「${row.displayName || row.username}」吗？`, '提示', {
      confirmButtonText: text,
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await changeUserStatus(row.id, enable)
    ElMessage.success(`已${text}`)
    load()
  } catch (e) {
    // 拦截器已提示
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(
      `删除后该账号将无法登录，确定删除「${row.displayName || row.username}」吗？`,
      '删除账号',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' }
    )
  } catch (e) {
    return
  }
  try {
    await deleteUser(row.id)
    ElMessage.success('已删除')
    load()
  } catch (e) {
    // 拦截器已提示
  }
}

onMounted(load)
</script>

<style scoped>
.audit-target {
  display: flex;
  flex-direction: column;
  gap: 4px;
  background: #f7f9fe;
  border-radius: 8px;
  padding: 12px 14px;
  margin-bottom: 16px;
}

.audit-name {
  font-weight: 600;
}
</style>
