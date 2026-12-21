<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">公告与服务</h2>
        <p class="page-desc">公告发布后业主端可见，下线后立即不再展示</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openEdit()">新建公告</el-button>
    </div>

    <div class="panel">
      <div class="toolbar">
        <el-input
          v-model="query.title"
          placeholder="公告标题"
          clearable
          style="width: 240px"
          @keyup.enter="search"
          @clear="search"
        />
        <el-select v-model="query.noticeStatus" placeholder="公告状态" clearable style="width: 150px" @change="search">
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <div class="spacer"></div>
        <span class="muted">共 {{ total }} 条公告</span>
      </div>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column label="标题" min-width="240">
          <template #default="{ row }">
            <el-button link type="primary" class="title-link" @click="openView(row)">{{ row.title }}</el-button>
            <div class="cell-sub">{{ row.content }}</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(noticeStatusMap, row.noticeStatus)" effect="light" size="small">
              {{ labelOf(noticeStatusMap, row.noticeStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="发布人" width="120">
          <template #default="{ row }">{{ row.publisherName || '-' }}</template>
        </el-table-column>
        <el-table-column label="发布时间" width="170">
          <template #default="{ row }">{{ row.publishAt || '未发布' }}</template>
        </el-table-column>
        <el-table-column label="有效期" width="200">
          <template #default="{ row }">
            <div class="cell-sub">起 {{ row.effectiveAt || '-' }}</div>
            <div class="cell-sub">止 {{ row.expireAt || '长期有效' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="row.noticeStatus !== 'PUBLISHED'" link type="success" @click="publish(row)">发布</el-button>
            <el-button v-else link type="warning" @click="offline(row)">下线</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无公告" />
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

    <el-dialog v-model="editVisible" :title="form.id ? '编辑公告' : '新建公告'" width="600px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="82px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" maxlength="120" show-word-limit placeholder="请输入公告标题" />
        </el-form-item>
        <el-form-item label="正文" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="7" placeholder="请输入公告正文" />
        </el-form-item>
        <el-form-item label="生效时间">
          <el-date-picker
            v-model="form.effectiveAt"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="不填表示立即生效"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="失效时间">
          <el-date-picker
            v-model="form.expireAt"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="不填表示长期有效"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item v-if="!form.id" label="立即发布">
          <el-switch v-model="form.publish" />
          <span class="muted" style="margin-left: 10px">关闭则保存为草稿</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="viewVisible" :title="viewing.title" width="560px">
      <div class="view-meta">
        <span>{{ viewing.publisherName }}</span>
        <span>{{ viewing.publishAt || '未发布' }}</span>
      </div>
      <div class="view-content">{{ viewing.content }}</div>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import {
  pageNotices,
  createNotice,
  updateNotice,
  publishNotice,
  offlineNotice,
  deleteNotice
} from '@/api'
import { noticeStatusMap, labelOf, tagTypeOf, optionsOf } from '@/utils/dict'

const statusOptions = optionsOf(noticeStatusMap)

const loading = ref(false)
const submitting = ref(false)
const list = ref([])
const total = ref(0)

const query = reactive({
  title: '',
  noticeStatus: '',
  pageNum: 1,
  pageSize: 10
})

const editVisible = ref(false)
const formRef = ref(null)
const form = reactive({
  id: null,
  title: '',
  content: '',
  effectiveAt: '',
  expireAt: '',
  publish: true
})

const rules = {
  title: [{ required: true, message: '请输入公告标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入公告正文', trigger: 'blur' }]
}

const viewVisible = ref(false)
const viewing = ref({})

async function load() {
  loading.value = true
  try {
    const params = { ...query }
    if (!params.noticeStatus) {
      delete params.noticeStatus
    }
    const data = await pageNotices(params)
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

function openEdit(row) {
  form.id = row ? row.id : null
  form.title = row ? row.title : ''
  form.content = row ? row.content : ''
  form.effectiveAt = row ? row.effectiveAt : ''
  form.expireAt = row ? row.expireAt : ''
  form.publish = true
  editVisible.value = true
}

async function submit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    const payload = {
      title: form.title,
      content: form.content,
      effectiveAt: form.effectiveAt || null,
      expireAt: form.expireAt || null,
      publish: form.id ? null : form.publish
    }
    if (form.id) {
      await updateNotice(form.id, payload)
    } else {
      await createNotice(payload)
    }
    ElMessage.success('保存成功')
    editVisible.value = false
    load()
  } catch (e) {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

async function publish(row) {
  try {
    await ElMessageBox.confirm(`确定发布公告「${row.title}」吗？发布后业主端立即可见。`, '发布公告', {
      confirmButtonText: '发布',
      cancelButtonText: '取消',
      type: 'info'
    })
  } catch (e) {
    return
  }
  try {
    await publishNotice(row.id)
    ElMessage.success('已发布')
    load()
  } catch (e) {
    // 拦截器已提示
  }
}

async function offline(row) {
  try {
    await ElMessageBox.confirm(`确定下线公告「${row.title}」吗？`, '下线公告', {
      confirmButtonText: '下线',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await offlineNotice(row.id)
    ElMessage.success('已下线')
    load()
  } catch (e) {
    // 拦截器已提示
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除公告「${row.title}」吗？`, '删除公告', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteNotice(row.id)
    ElMessage.success('已删除')
    load()
  } catch (e) {
    // 拦截器已提示
  }
}

function openView(row) {
  viewing.value = row
  viewVisible.value = true
}

onMounted(load)
</script>

<style scoped>
.title-link {
  font-weight: 600;
}

.view-meta {
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: var(--text-sub);
  padding-bottom: 12px;
  border-bottom: 1px solid #eef1f7;
  margin-bottom: 14px;
}

.view-content {
  white-space: pre-wrap;
  line-height: 1.9;
  font-size: 14px;
  color: #33415c;
}
</style>
