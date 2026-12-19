<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">咨询知识库</h2>
        <p class="page-desc">维护智能咨询的标准问答；未命中问题可在这里查看并补充知识</p>
      </div>
    </div>

    <div class="panel">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="知识条目" name="knowledge">
          <div class="toolbar">
            <el-select v-model="query.categoryId" placeholder="全部分类" clearable style="width: 160px" @change="search">
              <el-option v-for="item in categories" :key="item.id" :label="item.categoryName" :value="item.id" />
            </el-select>
            <el-select v-model="query.validStatus" placeholder="有效状态" clearable style="width: 140px" @change="search">
              <el-option v-for="item in validOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-input
              v-model="query.keyword"
              placeholder="标准问题 / 关键词"
              clearable
              style="width: 220px"
              @keyup.enter="search"
              @clear="search"
            />
            <el-button type="primary" :icon="Search" @click="search">查询</el-button>
            <div class="spacer"></div>
            <el-button type="primary" :icon="Plus" @click="openKnowledge()">新增知识</el-button>
          </div>

          <el-table v-loading="loading" :data="list" stripe>
            <el-table-column label="标准问题" min-width="220">
              <template #default="{ row }">
                <div class="cell-main">{{ row.standardQuestion }}</div>
                <div class="cell-sub">{{ row.keywords }}</div>
              </template>
            </el-table-column>
            <el-table-column label="分类" width="130">
              <template #default="{ row }">{{ row.categoryName || '-' }}</template>
            </el-table-column>
            <el-table-column label="适用范围" width="120">
              <template #default="{ row }">{{ scopeMap[row.applyScope] || '-' }}</template>
            </el-table-column>
            <el-table-column label="答复内容" min-width="240">
              <template #default="{ row }">
                <span class="answer-text">{{ row.answerText }}</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="tagTypeOf(validStatusMap, row.validStatus)" effect="light" size="small">
                  {{ labelOf(validStatusMap, row.validStatus) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="190" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openKnowledge(row)">编辑</el-button>
                <el-button
                  link
                  :type="row.validStatus === 'ENABLED' ? 'warning' : 'success'"
                  @click="toggle(row)"
                >
                  {{ row.validStatus === 'ENABLED' ? '停用' : '启用' }}
                </el-button>
                <el-button link type="danger" @click="remove(row)">删除</el-button>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="暂无知识条目" />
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
        </el-tab-pane>

        <el-tab-pane label="知识分类" name="category">
          <div class="toolbar">
            <span class="muted">共 {{ categories.length }} 个分类</span>
            <div class="spacer"></div>
            <el-button type="primary" :icon="Plus" @click="openCategory()">新增分类</el-button>
          </div>

          <el-table v-loading="categoryLoading" :data="categories" stripe>
            <el-table-column label="分类编码" prop="categoryCode" width="150" />
            <el-table-column label="分类名称" prop="categoryName" min-width="160" />
            <el-table-column label="排序" width="90">
              <template #default="{ row }">{{ row.displayOrder ?? '-' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag :type="row.categoryStatus === 'ENABLED' ? 'success' : 'info'" effect="light" size="small">
                  {{ row.categoryStatus === 'ENABLED' ? '启用' : '停用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openCategory(row)">编辑</el-button>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="暂无分类" />
            </template>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="未命中问题" name="unmatched">
          <div class="toolbar">
            <el-input
              v-model="unmatchedQuery.keyword"
              placeholder="问题内容"
              clearable
              style="width: 240px"
              @keyup.enter="searchUnmatched"
              @clear="searchUnmatched"
            />
            <el-button type="primary" :icon="Search" @click="searchUnmatched">查询</el-button>
            <div class="spacer"></div>
            <span class="muted">共 {{ unmatchedTotal }} 条未命中问题</span>
          </div>

          <el-table v-loading="unmatchedLoading" :data="unmatchedList" stripe>
            <el-table-column label="问题内容" min-width="300">
              <template #default="{ row }">{{ row.questionText }}</template>
            </el-table-column>
            <el-table-column label="提问业主" width="130">
              <template #default="{ row }">{{ row.ownerName || '-' }}</template>
            </el-table-column>
            <el-table-column label="提问时间" width="170" prop="dialogueAt" />
            <el-table-column label="操作" width="130" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="addFromUnmatched(row)">补充知识</el-button>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="暂无未命中问题" />
            </template>
          </el-table>

          <div class="pager">
            <el-pagination
              v-model:current-page="unmatchedQuery.pageNum"
              v-model:page-size="unmatchedQuery.pageSize"
              :total="unmatchedTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
              @current-change="loadUnmatched"
              @size-change="searchUnmatched"
            />
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="knowledgeVisible" :title="knowledgeForm.id ? '编辑知识' : '新增知识'" width="620px">
      <el-form ref="knowledgeFormRef" :model="knowledgeForm" :rules="knowledgeRules" label-width="92px">
        <el-form-item label="知识分类" prop="categoryId">
          <el-select v-model="knowledgeForm.categoryId" placeholder="请选择分类" style="width: 100%">
            <el-option v-for="item in categories" :key="item.id" :label="item.categoryName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="标准问题" prop="standardQuestion">
          <el-input v-model="knowledgeForm.standardQuestion" maxlength="120" show-word-limit placeholder="例如：入住申请需要准备什么材料" />
        </el-form-item>
        <el-form-item label="检索关键词" prop="keywords">
          <el-input v-model="knowledgeForm.keywords" placeholder="多个关键词用逗号分隔，例如：入住,材料,申请" />
        </el-form-item>
        <el-form-item label="答复内容" prop="answerText">
          <el-input v-model="knowledgeForm.answerText" type="textarea" :rows="6" placeholder="业主提问命中后展示的答复" />
        </el-form-item>
        <el-form-item label="适用范围">
          <el-select v-model="knowledgeForm.applyScope" style="width: 100%">
            <el-option v-for="(label, value) in scopeMap" :key="value" :label="label" :value="value" />
          </el-select>
        </el-form-item>
        <el-form-item label="有效状态">
          <el-radio-group v-model="knowledgeForm.validStatus">
            <el-radio value="ENABLED">启用</el-radio>
            <el-radio value="DISABLED">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="knowledgeVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitKnowledge">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="categoryVisible" :title="categoryForm.id ? '编辑分类' : '新增分类'" width="440px">
      <el-form ref="categoryFormRef" :model="categoryForm" :rules="categoryRules" label-width="82px">
        <el-form-item label="分类编码" prop="categoryCode">
          <el-input v-model="categoryForm.categoryCode" :disabled="!!categoryForm.id" placeholder="如 CHECK_IN" />
        </el-form-item>
        <el-form-item label="分类名称" prop="categoryName">
          <el-input v-model="categoryForm.categoryName" placeholder="如 入住退房" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="categoryForm.displayOrder" :min="0" :max="99" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="categoryVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitCategory">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import {
  listCategories,
  createCategory,
  updateCategory,
  pageKnowledge,
  createKnowledge,
  updateKnowledge,
  toggleKnowledge,
  deleteKnowledge,
  pageUnmatched
} from '@/api'
import { validStatusMap, scopeMap, labelOf, tagTypeOf, optionsOf } from '@/utils/dict'

const validOptions = optionsOf(validStatusMap)

const activeTab = ref('knowledge')
const submitting = ref(false)

const categories = ref([])
const categoryLoading = ref(false)

const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ categoryId: null, validStatus: '', keyword: '', pageNum: 1, pageSize: 10 })

const unmatchedList = ref([])
const unmatchedTotal = ref(0)
const unmatchedLoading = ref(false)
const unmatchedQuery = reactive({ keyword: '', pageNum: 1, pageSize: 10 })

const knowledgeVisible = ref(false)
const knowledgeFormRef = ref(null)
const knowledgeForm = reactive({
  id: null,
  categoryId: null,
  standardQuestion: '',
  keywords: '',
  answerText: '',
  applyScope: 'COMMON',
  validStatus: 'ENABLED'
})

const knowledgeRules = {
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
  standardQuestion: [{ required: true, message: '请输入标准问题', trigger: 'blur' }],
  keywords: [{ required: true, message: '请输入检索关键词', trigger: 'blur' }],
  answerText: [{ required: true, message: '请输入答复内容', trigger: 'blur' }]
}

const categoryVisible = ref(false)
const categoryFormRef = ref(null)
const categoryForm = reactive({
  id: null,
  categoryCode: '',
  categoryName: '',
  displayOrder: 0
})

const categoryRules = {
  categoryCode: [{ required: true, message: '请输入分类编码', trigger: 'blur' }],
  categoryName: [{ required: true, message: '请输入分类名称', trigger: 'blur' }]
}

async function loadCategories() {
  categoryLoading.value = true
  try {
    categories.value = (await listCategories()) || []
  } catch (e) {
    // 拦截器已提示
  } finally {
    categoryLoading.value = false
  }
}

async function load() {
  loading.value = true
  try {
    const params = { ...query }
    if (!params.categoryId) {
      delete params.categoryId
    }
    if (!params.validStatus) {
      delete params.validStatus
    }
    const data = await pageKnowledge(params)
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

async function loadUnmatched() {
  unmatchedLoading.value = true
  try {
    const data = await pageUnmatched({ ...unmatchedQuery })
    unmatchedList.value = data.list || []
    unmatchedTotal.value = data.total || 0
  } catch (e) {
    // 拦截器已提示
  } finally {
    unmatchedLoading.value = false
  }
}

function searchUnmatched() {
  unmatchedQuery.pageNum = 1
  loadUnmatched()
}

function openKnowledge(row) {
  knowledgeForm.id = row ? row.id : null
  knowledgeForm.categoryId = row ? row.categoryId : null
  knowledgeForm.standardQuestion = row ? row.standardQuestion : ''
  knowledgeForm.keywords = row ? row.keywords : ''
  knowledgeForm.answerText = row ? row.answerText : ''
  knowledgeForm.applyScope = row ? row.applyScope : 'COMMON'
  knowledgeForm.validStatus = row ? row.validStatus : 'ENABLED'
  knowledgeVisible.value = true
}

async function submitKnowledge() {
  const valid = await knowledgeFormRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    const payload = {
      categoryId: knowledgeForm.categoryId,
      standardQuestion: knowledgeForm.standardQuestion,
      keywords: knowledgeForm.keywords,
      answerText: knowledgeForm.answerText,
      applyScope: knowledgeForm.applyScope,
      validStatus: knowledgeForm.validStatus
    }
    if (knowledgeForm.id) {
      await updateKnowledge(knowledgeForm.id, payload)
    } else {
      await createKnowledge(payload)
    }
    ElMessage.success('保存成功')
    knowledgeVisible.value = false
    load()
  } catch (e) {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

async function toggle(row) {
  const enable = row.validStatus !== 'ENABLED'
  try {
    await toggleKnowledge(row.id, enable)
    ElMessage.success(enable ? '已启用' : '已停用')
    load()
  } catch (e) {
    // 拦截器已提示
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除知识「${row.standardQuestion}」吗？`, '删除知识', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteKnowledge(row.id)
    ElMessage.success('已删除')
    load()
  } catch (e) {
    // 拦截器已提示
  }
}

function openCategory(row) {
  categoryForm.id = row ? row.id : null
  categoryForm.categoryCode = row ? row.categoryCode : ''
  categoryForm.categoryName = row ? row.categoryName : ''
  categoryForm.displayOrder = row ? row.displayOrder ?? 0 : 0
  categoryVisible.value = true
}

async function submitCategory() {
  const valid = await categoryFormRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    const payload = { ...categoryForm }
    if (categoryForm.id) {
      await updateCategory(categoryForm.id, payload)
    } else {
      await createCategory(payload)
    }
    ElMessage.success('保存成功')
    categoryVisible.value = false
    loadCategories()
  } catch (e) {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

function addFromUnmatched(row) {
  openKnowledge()
  knowledgeForm.standardQuestion = row.questionText
  knowledgeForm.keywords = row.questionText
}

onMounted(() => {
  loadCategories()
  load()
  loadUnmatched()
})
</script>

<style scoped>
.answer-text {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  color: #55637a;
  font-size: 13px;
  line-height: 1.6;
}
</style>
