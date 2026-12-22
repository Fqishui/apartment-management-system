<template>
  <div class="page profile-page">
    <div class="page-head">
      <div>
        <h2 class="page-title">个人资料</h2>
        <p class="page-desc">管理账户资料与登录密码，真实姓名和手机号用于入住业务资料核验。</p>
      </div>
      <el-button :icon="Refresh" :loading="profileLoading" @click="load">刷新资料</el-button>
    </div>

    <div v-if="profileError" class="load-error">
      <el-alert title="个人资料加载失败" description="请检查网络连接后重试。" type="error" :closable="false" show-icon />
      <el-button type="primary" plain @click="load">重新加载</el-button>
    </div>

    <div v-loading="profileLoading" class="profile-layout">
      <aside class="profile-aside">
        <div class="panel profile-card">
          <div class="profile-card-heading">账户概览</div>
          <el-avatar :size="76" class="avatar">{{ avatarText }}</el-avatar>
          <div class="profile-name">{{ profile.displayName || profile.realName || profile.username || '业主用户' }}</div>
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
              <span class="meta-value">{{ labelOf(auditStatusMap, profile.verifyStatus) }}</span>
            </div>
            <div class="meta-row">
              <span class="meta-label">账号编号</span>
              <span class="meta-value">{{ profile.accountId ? `#${profile.accountId}` : '-' }}</span>
            </div>
            <div class="meta-row">
              <span class="meta-label">登录账号</span>
              <span class="meta-value">{{ profile.username || '-' }}</span>
            </div>
          </div>
        </div>

        <div class="profile-notice">
          <div class="notice-icon"><el-icon><Lock /></el-icon></div>
          <div>
            <div class="notice-title">账户安全提示</div>
            <p>请妥善保管登录密码，不要向他人透露验证码或账户凭据。</p>
          </div>
        </div>
      </aside>

      <main class="profile-content">
        <section class="panel edit-card">
          <div class="section-heading">
            <div>
              <div class="panel-title">基本信息</div>
              <div class="section-desc">更新后将同步用于业主端页面展示及业务联系。</div>
            </div>
            <el-tag effect="plain" size="small">资料维护</el-tag>
          </div>

          <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="edit-form">
            <div class="form-grid">
              <el-form-item label="用户名">
                <el-input :model-value="profile.username || ''" disabled>
                  <template #prefix><el-icon><User /></el-icon></template>
                </el-input>
                <div class="field-hint">用户名用于登录，暂不支持修改。</div>
              </el-form-item>
              <el-form-item label="显示名称" prop="displayName">
                <el-input v-model="form.displayName" maxlength="50" show-word-limit placeholder="请输入页面显示名称">
                  <template #prefix><el-icon><EditPen /></el-icon></template>
                </el-input>
              </el-form-item>
              <el-form-item label="真实姓名" prop="realName">
                <el-input v-model="form.realName" maxlength="50" placeholder="请输入真实姓名">
                  <template #prefix><el-icon><UserFilled /></el-icon></template>
                </el-input>
              </el-form-item>
              <el-form-item label="手机号" prop="phone">
                <el-input v-model="form.phone" maxlength="11" placeholder="请输入 11 位手机号">
                  <template #prefix><el-icon><Iphone /></el-icon></template>
                </el-input>
              </el-form-item>
            </div>
            <div class="form-actions">
              <el-button type="primary" :loading="saving" @click="save">保存修改</el-button>
              <el-button :disabled="saving" @click="reset">重置</el-button>
            </div>
          </el-form>
        </section>

        <section class="panel password-card">
          <div class="section-heading">
            <div>
              <div class="panel-title">登录密码</div>
              <div class="section-desc">定期更新密码有助于保护账户安全。</div>
            </div>
            <el-tag type="warning" effect="plain" size="small">安全设置</el-tag>
          </div>

          <el-form ref="passwordFormRef" :model="passwordForm" :rules="passwordRules" label-position="top" class="password-form">
            <el-form-item label="当前密码" prop="oldPassword">
              <el-input v-model="passwordForm.oldPassword" type="password" show-password autocomplete="current-password" placeholder="请输入当前登录密码" />
            </el-form-item>
            <div class="form-grid password-grid">
              <el-form-item label="新密码" prop="newPassword">
                <el-input v-model="passwordForm.newPassword" type="password" show-password autocomplete="new-password" placeholder="至少 6 位字符" />
              </el-form-item>
              <el-form-item label="确认新密码" prop="confirmPassword">
                <el-input v-model="passwordForm.confirmPassword" type="password" show-password autocomplete="new-password" placeholder="请再次输入新密码" />
              </el-form-item>
            </div>
            <div class="password-actions">
              <span class="field-hint">确认密码仅用于前端校验，不会提交给服务器。</span>
              <el-button type="primary" plain :loading="passwordSaving" @click="savePassword">修改密码</el-button>
            </div>
          </el-form>
        </section>
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { EditPen, Iphone, Lock, Refresh, User, UserFilled } from '@element-plus/icons-vue'
import { changePassword, getProfile, updateProfile } from '@/api'
import { useAuthStore } from '@/store/auth'
import { accountStatusMap, auditStatusMap, labelOf, tagTypeOf } from '@/utils/dict'

const auth = useAuthStore()
const profile = ref({})
const formRef = ref(null)
const passwordFormRef = ref(null)
const profileLoading = ref(false)
const profileError = ref(false)
const saving = ref(false)
const passwordSaving = ref(false)

const form = reactive({
  displayName: '',
  realName: '',
  phone: ''
})

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const rules = {
  displayName: [
    { required: true, message: '请输入显示名称', trigger: 'blur' },
    { max: 50, message: '显示名称不能超过 50 个字符', trigger: 'blur' }
  ],
  realName: [
    { required: true, message: '请输入真实姓名', trigger: 'blur' },
    { max: 50, message: '真实姓名不能超过 50 个字符', trigger: 'blur' }
  ],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ]
}

const passwordRules = {
  oldPassword: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '新密码至少需要 6 位字符', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value && value === passwordForm.oldPassword) callback(new Error('新密码不能与当前密码相同'))
        else callback()
      },
      trigger: 'blur'
    }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== passwordForm.newPassword) callback(new Error('两次输入的新密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ]
}

const avatarText = computed(() => {
  const name = profile.value.displayName || profile.value.realName || profile.value.username
  return name ? String(name).slice(0, 1) : '业'
})

function fillForm() {
  form.displayName = profile.value.displayName || ''
  form.realName = profile.value.realName || ''
  form.phone = profile.value.phone || ''
}

async function load() {
  profileLoading.value = true
  profileError.value = false
  try {
    const result = await getProfile()
    profile.value = result && typeof result === 'object' ? result : {}
    fillForm()
  } catch (error) {
    profileError.value = true
  } finally {
    profileLoading.value = false
  }
}

function reset() {
  fillForm()
  formRef.value?.clearValidate()
}

async function save() {
  if (!formRef.value || saving.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    await updateProfile({
      displayName: form.displayName.trim(),
      realName: form.realName.trim(),
      phone: form.phone.trim()
    })
    auth.updateUser({ displayName: form.displayName.trim() })
    ElMessage.success('个人资料已更新')
    await load()
  } catch (error) {
    // 请求拦截器负责展示接口错误。
  } finally {
    saving.value = false
  }
}

function resetPasswordForm() {
  passwordForm.oldPassword = ''
  passwordForm.newPassword = ''
  passwordForm.confirmPassword = ''
  passwordFormRef.value?.clearValidate()
}

async function savePassword() {
  if (!passwordFormRef.value || passwordSaving.value) return
  const valid = await passwordFormRef.value.validate().catch(() => false)
  if (!valid) return

  passwordSaving.value = true
  try {
    // 后端仅接收旧密码和新密码，确认密码只在前端完成一致性校验。
    await changePassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    ElMessage.success('登录密码已修改')
    resetPasswordForm()
  } catch (error) {
    // 请求拦截器负责展示接口错误。
  } finally {
    passwordSaving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.profile-page { min-width: 0; }

.load-error {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.profile-layout {
  display: grid;
  grid-template-columns: 280px minmax(0, 1fr);
  gap: 18px;
  align-items: start;
}

.profile-aside,
.profile-content {
  min-width: 0;
}

.profile-card {
  padding: 22px 20px 18px;
  text-align: center;
}

.profile-card-heading {
  margin-bottom: 22px;
  color: var(--text-main);
  font-size: 14px;
  font-weight: 600;
  text-align: left;
}

.avatar {
  color: var(--brand);
  background: var(--brand-light);
  font-size: 28px;
  font-weight: 650;
}

.profile-name {
  margin-top: 13px;
  color: var(--text-main);
  font-size: 18px;
  font-weight: 650;
  overflow-wrap: anywhere;
}

.profile-username {
  margin-top: 5px;
  color: var(--text-sub);
  font-size: 12px;
}

.profile-tags {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 7px;
  margin-top: 13px;
}

.profile-meta { text-align: left; }

.meta-row {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  padding: 8px 0;
  font-size: 12px;
}

.meta-label { color: var(--text-sub); flex-shrink: 0; }
.meta-value { color: var(--text-main); text-align: right; overflow-wrap: anywhere; }

.profile-notice {
  display: flex;
  gap: 11px;
  margin-top: 14px;
  padding: 15px 14px;
  border: 1px solid #e8eefb;
  border-radius: 10px;
  background: #f7f9ff;
}

.notice-icon {
  width: 30px;
  height: 30px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  border-radius: 9px;
  color: var(--brand);
  background: #e9efff;
}

.notice-title { color: var(--text-main); font-size: 12px; font-weight: 600; }
.profile-notice p { margin: 5px 0 0; color: var(--text-sub); font-size: 11px; line-height: 1.7; }

.profile-content { display: flex; flex-direction: column; gap: 16px; }
.edit-card,
.password-card { padding: 21px 22px; }

.section-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 19px;
}

.panel-title { color: var(--text-main); font-size: 15px; font-weight: 650; }
.section-desc { margin-top: 5px; color: var(--text-sub); font-size: 12px; line-height: 1.6; }

.edit-form,
.password-form { max-width: 720px; }

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  column-gap: 18px;
}

.edit-form :deep(.el-form-item),
.password-form :deep(.el-form-item) { margin-bottom: 17px; }
.edit-form :deep(.el-form-item__label),
.password-form :deep(.el-form-item__label) { padding-bottom: 6px; color: #536176; font-size: 12px; }
.field-hint { display: block; margin-top: 5px; color: #9aa4b2; font-size: 11px; line-height: 1.5; }

.form-actions,
.password-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding-top: 4px;
}

.password-grid { max-width: 650px; }

@media (max-width: 900px) {
  .profile-layout { grid-template-columns: 230px minmax(0, 1fr); gap: 14px; }
  .edit-card, .password-card { padding: 18px; }
}

@media (max-width: 680px) {
  .profile-layout { grid-template-columns: 1fr; }
  .profile-card { padding: 18px; }
  .profile-card-heading { margin-bottom: 14px; }
  .profile-notice { margin-top: 10px; }
  .form-grid { grid-template-columns: 1fr; column-gap: 0; }
  .section-heading { margin-bottom: 15px; }
  .password-actions { align-items: flex-start; flex-direction: column; }
  .load-error { align-items: stretch; flex-direction: column; }
}
</style>
