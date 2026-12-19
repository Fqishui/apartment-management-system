<template>
  <div class="login-page">
    <section class="brand-side">
      <div class="glow glow-a"></div>
      <div class="glow glow-b"></div>

      <div class="brand-head">
        <div class="mark">寓</div>
        <span>住宅公寓管理系统</span>
      </div>

      <div class="brand-body">
        <h1>入住、门禁、公告<br />都在业主服务平台</h1>
        <p>查看入住信息与凭证、在线提交入住/退房申请、预约访客与车辆，遇到问题还能直接向智能客服咨询。</p>

        <ul class="feature-list">
          <li v-for="item in features" :key="item.title">
            <el-icon><component :is="item.icon" /></el-icon>
            <div>
              <div class="feature-title">{{ item.title }}</div>
              <div class="feature-desc">{{ item.desc }}</div>
            </div>
          </li>
        </ul>
      </div>

      <div class="brand-foot">毕业设计演示系统 · 业主 PC 端</div>
    </section>

    <section class="form-side">
      <div class="form-card">
        <h2>业主登录</h2>
        <p class="sub">请使用业主账号进入服务平台</p>

        <el-form ref="formRef" :model="form" :rules="rules" size="large" @keyup.enter="submit">
          <el-form-item prop="username">
            <el-input v-model="form.username" placeholder="请输入用户名" :prefix-icon="User" clearable />
          </el-form-item>
          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入密码"
              :prefix-icon="Lock"
              show-password
            />
          </el-form-item>

          <el-button type="primary" class="submit-btn" :loading="loading" @click="submit">
            登 录
          </el-button>
        </el-form>

        <div class="extra-row">
          <span>还没有账号？</span>
          <el-button link type="primary" @click="router.push('/register')">立即注册</el-button>
        </div>

        <div class="demo-tip">
          <span>演示账号：zhangwei / 123456</span>
          <el-button link type="primary" @click="fillDemo">一键填入</el-button>
        </div>
      </div>

      <div class="form-foot">© 2026 住宅公寓管理系统</div>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { useAuthStore } from '@/store/auth'

const router = useRouter()
const auth = useAuthStore()

const formRef = ref(null)
const loading = ref(false)

const form = reactive({
  username: 'zhangwei',
  password: '123456'
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const features = [
  { icon: 'House', title: '我的入住', desc: '入住信息、凭证下载、在线退房' },
  { icon: 'OfficeBuilding', title: '房源与申请', desc: '查看可申请房源并提交入住申请' },
  { icon: 'ChatDotRound', title: '智能咨询', desc: '常见问题即时答复，服务时间不受限' }
]

function fillDemo() {
  form.username = 'zhangwei'
  form.password = '123456'
}

async function submit() {
  if (!formRef.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  loading.value = true
  try {
    const data = await auth.login({ username: form.username, password: form.password })
    if (data.auditStatus === 'PENDING') {
      ElMessage.warning('账号正在审核中，可先浏览房源，审核通过后才能提交入住申请')
    } else {
      ElMessage.success('登录成功')
    }
    router.replace('/dashboard')
  } catch (e) {
    // 错误提示已在请求拦截中统一处理
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  display: flex;
  height: 100vh;
  background: #fff;
}

.brand-side {
  position: relative;
  width: 52%;
  min-width: 460px;
  background: linear-gradient(150deg, #0d1730 0%, #16233f 55%, #1c2f57 100%);
  color: #fff;
  padding: 42px 56px;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(2px);
  opacity: 0.55;
}

.glow-a {
  width: 420px;
  height: 420px;
  right: -140px;
  top: -120px;
  background: radial-gradient(circle, rgba(74, 125, 255, 0.55), transparent 65%);
}

.glow-b {
  width: 360px;
  height: 360px;
  left: -120px;
  bottom: -140px;
  background: radial-gradient(circle, rgba(47, 180, 160, 0.45), transparent 65%);
}

.brand-head {
  position: relative;
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 16px;
  letter-spacing: 1px;
  font-weight: 600;
}

.mark {
  width: 40px;
  height: 40px;
  border-radius: 11px;
  background: linear-gradient(135deg, #4a7dff, #2f63f2);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 19px;
  box-shadow: 0 8px 20px rgba(47, 99, 242, 0.45);
}

.brand-body {
  position: relative;
  margin-top: auto;
  margin-bottom: auto;
  max-width: 460px;
}

.brand-body h1 {
  font-size: 34px;
  line-height: 1.4;
  font-weight: 700;
  margin: 0 0 18px;
  letter-spacing: 1px;
}

.brand-body p {
  color: #9fb0cc;
  font-size: 14px;
  line-height: 1.9;
  margin: 0 0 34px;
}

.feature-list {
  list-style: none;
  padding: 0;
  margin: 0;
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.feature-list li {
  display: flex;
  gap: 14px;
  align-items: flex-start;
}

.feature-list .el-icon {
  width: 34px;
  height: 34px;
  border-radius: 9px;
  background: rgba(255, 255, 255, 0.09);
  color: #7ea6ff;
  font-size: 17px;
  flex-shrink: 0;
}

.feature-title {
  font-size: 14px;
  font-weight: 600;
}

.feature-desc {
  font-size: 12px;
  color: #8b9cb8;
  margin-top: 4px;
}

.brand-foot {
  position: relative;
  font-size: 12px;
  color: #6d7d99;
}

.form-side {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 32px;
  position: relative;
}

.form-card {
  width: 100%;
  max-width: 360px;
}

.form-card h2 {
  font-size: 26px;
  margin: 0 0 8px;
  letter-spacing: 1px;
}

.sub {
  color: var(--text-sub);
  font-size: 13px;
  margin: 0 0 30px;
}

.submit-btn {
  width: 100%;
  height: 46px;
  font-size: 15px;
  letter-spacing: 4px;
  margin-top: 6px;
  box-shadow: 0 10px 22px rgba(47, 99, 242, 0.25);
}

.extra-row {
  margin-top: 16px;
  font-size: 13px;
  color: var(--text-sub);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 2px;
}

.demo-tip {
  margin-top: 16px;
  padding: 10px 14px;
  background: var(--brand-light);
  border-radius: 8px;
  font-size: 12px;
  color: #4a5b76;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.form-foot {
  position: absolute;
  bottom: 24px;
  font-size: 12px;
  color: #a9b4c6;
}

@media (max-width: 900px) {
  .brand-side {
    display: none;
  }
}
</style>
