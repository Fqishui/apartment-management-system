<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">个人资料</h2>
        <p class="page-desc">维护显示名称、真实姓名与联系方式，真实姓名与手机号用于入住资料核验。</p>
      </div>
      <el-button :icon="Refresh" @click="load">刷新</el-button>
    </div>

    <div class="profile-layout">
      <div class="panel profile-card">
        <el-avatar :size="64" class="avatar">{{ avatarText }}</el-avatar>
        <div class="profile-name">{{ profile.displayName || '-' }}</div>
        <div class="profile-username">@{{ profile.username || '-' }}</div>
        <div class="profile-tags">
          <el-tag :type="tagTypeOf(auditStatusMap, profile.auditStatus)" effect="light" size="small">
            {{ labelOf(auditStatusMap, profile.auditStatus) }}
          </el-tag>
          <el-tag :type="tagTypeOf(accountStatusMap, profile.accountStatus)" effect="light" size="small">
            {{ labelOf(accountStatusMap, profile.accountStatus) }}
          </el-tag>
        </div>
        <el-divider />
        <div class="profile-meta">
          <div class="meta-row">
            <span class="meta-label">实名认证</span>
            <span>{{ labelOf(auditStatusMap, profile.verifyStatus) }}</span>
          </div>
          <div class="meta-row">
            <span class="meta-label">账号编号</span>
            <span>#{{ profile.accountId || '-' }}</span>
          </div>
        </div>
      </div>

      <div class="panel edit-card">
        <div class="panel-title">基本信息</div>
        <el-form ref="formRef" :model="form" :rules="rules" label-width="90px" class="edit-form">
          <el-form-item label="用户名">
            <el-input :model-value="profile.username" disabled />
          </el-form-item>
          <el-form-item label="显示名称" prop="displayName">
            <el-input v-model="form.displayName" maxlength="50" placeholder="用于页面展示" />
          </el-form-item>
          <el-form-item label="真实姓名" prop="realName">
            <el-input v-model="form.realName" maxlength="50" placeholder="用于入住资料核验" />
          </el-form-item>
          <el-form-item label="手机号" prop="phone">
            <el-input v-model="form.phone" maxlength="11" placeholder="11 位手机号" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="saving" @click="save">保存修改</el-button>
            <el-button @click="reset">重置</el-button>
          </el-form-item>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import { getProfile, updateProfile } from '@/api'
import { useAuthStore } from '@/store/auth'
import { auditStatusMap, accountStatusMap, labelOf, tagTypeOf } from '@/utils/dict'

const auth = useAuthStore()
const profile = ref({})
const formRef = ref(null)
const saving = ref(false)

const form = reactive({
  displayName: '',
  realName: '',
  phone: ''
})

const rules = {
  displayName: [{ required: true, message: '请输入显示名称', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ]
}

const avatarText = computed(() => {
  const name = profile.value.displayName
  return name ? name.slice(0, 1) : '业'
})

function fillForm() {
  form.displayName = profile.value.displayName || ''
  form.realName = profile.value.realName || ''
  form.phone = profile.value.phone || ''
}

async function load() {
  try {
    profile.value = await getProfile()
    fillForm()
  } catch (e) {
    profile.value = {}
  }
}

function reset() {
  fillForm()
}

async function save() {
  if (!formRef.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  saving.value = true
  try {
    await updateProfile({
      displayName: form.displayName,
      realName: form.realName,
      phone: form.phone
    })
    auth.updateUser({ displayName: form.displayName })
    ElMessage.success('资料已更新')
    await load()
  } catch (e) {
    // 错误提示已在请求拦截中统一处理
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.profile-layout {
  display: grid;
  grid-template-columns: 300px minmax(0, 1fr);
  gap: 16px;
  align-items: start;
}

.profile-card {
  text-align: center;
  padding: 28px 22px 20px;
}

.avatar {
  background: var(--brand-light);
  color: var(--brand);
  font-size: 24px;
  font-weight: 600;
}

.profile-name {
  margin-top: 14px;
  font-size: 18px;
  font-weight: 600;
}

.profile-username {
  margin-top: 4px;
  font-size: 12px;
  color: var(--text-sub);
}

.profile-tags {
  margin-top: 12px;
  display: flex;
  justify-content: center;
  gap: 8px;
}

.profile-meta {
  text-align: left;
}

.meta-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 13px;
  padding: 6px 0;
}

.meta-label {
  color: var(--text-sub);
}

.panel-title {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 18px;
}

.edit-form {
  max-width: 460px;
}
</style>
