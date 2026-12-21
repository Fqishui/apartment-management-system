<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">组织与账号管理</h2>
        <p class="page-desc">管理员统一查看三类角色账号；公寓运营人员由管理员开通，业主通过注册后进入审核流程</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreate">新建运营人员</el-button>
    </div>

    <div class="panel">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="用户名 / 显示名称 / 手机号"
          clearable
          style="width: 240px"
          @keyup.enter="search"
          @clear="search"
        />
        <el-select v-model="query.role" placeholder="全部角色" clearable style="width: 160px" @change="search">
          <el-option v-for="item in roleOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-select v-model="query.accountStatus" placeholder="账号状态" clearable style="width: 140px" @change="search">
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="RefreshLeft" @click="reset">重置</el-button>
        <div class="spacer"></div>
        <span class="muted">共 {{ total }} 个账号</span>
      </div>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column label="账号" min-width="180">
          <template #default="{ row }">
            <div class="cell-main">{{ row.displayName || row.username }}</div>
            <div class="cell-sub">{{ row.username }}</div>
          </template>
        </el-table-column>
        <el-table-column label="角色" width="130">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(roleMap, row.role)" effect="light" size="small">
              {{ labelOf(roleMap, row.role) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="审核状态" width="110">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(auditStatusMap, row.auditStatus)" effect="plain" size="small">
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
        <el-table-column label="联系人" width="130">
          <template #default="{ row }">{{ row.realName || '-' }}</template>
        </el-table-column>
        <el-table-column label="手机号" width="130">
          <template #default="{ row }">{{ row.phone || '-' }}</template>
        </el-table-column>
        <el-table-column label="创建时间" width="170">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.role !== 'ADMIN'"
              link
              :type="row.accountStatus === 'ENABLED' ? 'warning' : 'success'"
              @click="toggleStatus(row)"
            >
              {{ row.accountStatus === 'ENABLED' ? '停用' : '启用' }}
            </el-button>
            <span v-else class="muted">系统内置</span>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无账号数据" />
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

    <el-dialog v-model="createVisible" title="新建公寓运营人员" width="460px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="86px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="4-20 位字母、数字或下划线" />
        </el-form-item>
        <el-form-item label="显示名称" prop="displayName">
          <el-input v-model="form.displayName" placeholder="如：公寓运营员小王" />
        </el-form-item>
        <el-form-item label="初始密码" prop="password">
          <el-input v-model="form.password" type="password" show-password placeholder="6-32 位，创建后可告知本人" />
        </el-form-item>
      </el-form>
      <div class="create-tip">运营人员创建后审核与启停状态直接生效，可立即登录物业服务工作台。</div>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitCreate">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, RefreshLeft, Plus } from '@element-plus/icons-vue'
import { pageAccounts, createOperator, changeAccountStatus } from '@/api'
import {
  roleMap,
  accountStatusMap,
  auditStatusMap,
  labelOf,
  tagTypeOf,
  optionsOf
} from '@/utils/dict'

const roleOptions = optionsOf(roleMap)
const statusOptions = optionsOf(accountStatusMap)

const loading = ref(false)
const submitting = ref(false)
const list = ref([])
const total = ref(0)

const query = reactive({
  keyword: '',
  role: '',
  accountStatus: '',
  pageNum: 1,
  pageSize: 10
})

const createVisible = ref(false)
const formRef = ref(null)
const form = reactive({ username: '', displayName: '', password: '' })

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]{4,20}$/, message: '用户名为 4-20 位字母、数字或下划线', trigger: 'blur' }
  ],
  displayName: [{ required: true, message: '请输入显示名称', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入初始密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度为 6-32 位', trigger: 'blur' }
  ]
}

function formatTime(value) {
  if (!value) {
    return '-'
  }
  return String(value).replace('T', ' ').slice(0, 16)
}

async function load() {
  loading.value = true
  try {
    const data = await pageAccounts({ ...query })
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
  query.role = ''
  query.accountStatus = ''
  search()
}

function openCreate() {
  form.username = ''
  form.displayName = ''
  form.password = ''
  createVisible.value = true
}

async function submitCreate() {
  if (!formRef.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    await createOperator({ ...form })
    ElMessage.success('运营人员账号已创建')
    createVisible.value = false
    load()
  } catch (e) {
    // 请求层已统一提示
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
    await changeAccountStatus(row.id, enable)
    ElMessage.success(`已${text}`)
    load()
  } catch (e) {
    // 请求层已统一提示
  }
}

onMounted(load)
</script>

<style scoped>
.create-tip {
  font-size: 12px;
  color: var(--text-sub);
  background: #f7f9fe;
  border-radius: 8px;
  padding: 10px 12px;
}
</style>
