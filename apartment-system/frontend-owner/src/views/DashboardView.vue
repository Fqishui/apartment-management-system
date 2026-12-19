<template>
  <div class="page">
    <div class="welcome">
      <div>
        <h2>{{ greeting }}，{{ auth.displayName }}</h2>
        <p>欢迎使用业主服务平台，这里可以查看入住信息、提交申请并办理日常事务。</p>
      </div>
      <div class="welcome-badge">
        <span class="badge-label">账号状态</span>
        <el-tag :type="tagTypeOf(auditStatusMap, auth.auditStatus)" effect="light">
          {{ labelOf(auditStatusMap, auth.auditStatus) }}
        </el-tag>
      </div>
    </div>

    <el-alert
      v-if="auth.auditStatus === 'PENDING'"
      class="audit-alert"
      type="warning"
      :closable="false"
      show-icon
      title="账号正在审核中"
      description="审核通过前可以浏览房源，但暂时不能提交入住申请。"
    />

    <div class="stat-grid">
      <div class="stat-card">
        <div class="stat-label">当前入住</div>
        <div class="stat-value">{{ activeStay ? activeStay.buildingName + ' · ' + activeStay.roomNumber : '暂未入住' }}</div>
        <div class="stat-sub">{{ activeStay ? '入住中' : '可前往房源中心提交入住申请' }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">入住天数</div>
        <div class="stat-value">{{ activeStay ? daysFrom(activeStay.actualCheckinAt) + ' 天' : '-' }}</div>
        <div class="stat-sub">自 {{ activeStay ? formatDate(activeStay.actualCheckinAt) : '—' }} 起</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">入住凭证</div>
        <div class="stat-value">{{ activeStay ? labelOf(voucherStatusMap, activeStay.voucherStatus) : '暂无凭证' }}</div>
        <div class="stat-sub">凭证在「我的入住」中下载</div>
      </div>
    </div>

    <div class="panel" v-loading="loading">
      <div class="panel-head">
        <span class="panel-title">入住信息</span>
        <el-button link type="primary" @click="router.push('/stays')">查看全部 ›</el-button>
      </div>
      <div v-if="activeStay" class="stay-info">
        <div class="info-item">
          <span class="info-label">房源</span>
          <span class="info-value">{{ activeStay.buildingName }} · {{ activeStay.roomNumber }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">入住时间</span>
          <span class="info-value">{{ formatDateTime(activeStay.actualCheckinAt) }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">入住状态</span>
          <el-tag :type="tagTypeOf(stayStatusMap, activeStay.stayStatus)" size="small" effect="light">
            {{ labelOf(stayStatusMap, activeStay.stayStatus) }}
          </el-tag>
        </div>
        <div class="info-item">
          <span class="info-label">凭证状态</span>
          <el-tag :type="tagTypeOf(voucherStatusMap, activeStay.voucherStatus)" size="small" effect="light">
            {{ labelOf(voucherStatusMap, activeStay.voucherStatus) }}
          </el-tag>
        </div>
      </div>
      <el-empty v-else description="当前没有有效的入住记录" :image-size="72" />
    </div>

    <div class="panel">
      <div class="panel-head">
        <span class="panel-title">常用服务</span>
      </div>
      <div class="entry-grid">
        <div v-for="item in entries" :key="item.path" class="entry-item" @click="router.push(item.path)">
          <el-icon class="entry-icon"><component :is="item.icon" /></el-icon>
          <div class="entry-name">{{ item.title }}</div>
          <div class="entry-desc">{{ item.desc }}</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/store/auth'
import { listStays } from '@/api'
import { auditStatusMap, stayStatusMap, voucherStatusMap, labelOf, tagTypeOf } from '@/utils/dict'
import { daysFrom, formatDate, formatDateTime } from '@/utils/format'

const router = useRouter()
const auth = useAuthStore()

const stays = ref([])
const loading = ref(false)

const activeStay = computed(() => stays.value.find((item) => item.stayStatus === 'ACTIVE') || null)

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) {
    return '夜深了'
  }
  if (hour < 12) {
    return '早上好'
  }
  if (hour < 18) {
    return '下午好'
  }
  return '晚上好'
})

const entries = [
  { path: '/rooms', title: '房源中心', desc: '查看可申请房源', icon: 'OfficeBuilding' },
  { path: '/applications', title: '我的申请', desc: '入住与退房申请', icon: 'Tickets' },
  { path: '/access', title: '门禁授权', desc: '查看门禁权限', icon: 'Lock' },
  { path: '/notices', title: '公告通知', desc: '物业最新通知', icon: 'BellFilled' },
  { path: '/visitors', title: '访客预约', desc: '登记来访亲友', icon: 'User' },
  { path: '/vehicles', title: '车辆登记', desc: '登记常用车辆', icon: 'Van' },
  { path: '/consultation', title: '智能咨询', desc: '常见问题答疑', icon: 'ChatDotRound' },
  { path: '/profile', title: '个人资料', desc: '修改联系方式', icon: 'Setting' }
]

onMounted(async () => {
  loading.value = true
  try {
    stays.value = await listStays()
  } catch (e) {
    stays.value = []
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.welcome {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 24px 26px;
  border-radius: var(--card-radius);
  background: linear-gradient(120deg, #1f4bd0 0%, #2f63f2 55%, #4a7dff 100%);
  color: #fff;
  box-shadow: 0 12px 28px rgba(47, 99, 242, 0.25);
}

.welcome h2 {
  margin: 0 0 8px;
  font-size: 22px;
  letter-spacing: 0.5px;
}

.welcome p {
  margin: 0;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.78);
}

.welcome-badge {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8px;
}

.badge-label {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.75);
}

.audit-alert {
  margin-top: 16px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
  margin-top: 16px;
}

.stat-card {
  background: #fff;
  border-radius: var(--card-radius);
  padding: 18px 20px;
  box-shadow: 0 2px 12px rgba(20, 40, 90, 0.06);
}

.stat-label {
  font-size: 13px;
  color: var(--text-sub);
}

.stat-value {
  margin-top: 10px;
  font-size: 20px;
  font-weight: 600;
  color: var(--text-main);
}

.stat-sub {
  margin-top: 6px;
  font-size: 12px;
  color: #93a0b5;
}

.panel {
  margin-top: 16px;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}

.panel-title {
  font-size: 15px;
  font-weight: 600;
}

.stay-info {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px 24px;
}

.info-item {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 14px;
}

.info-label {
  color: var(--text-sub);
  font-size: 13px;
  width: 72px;
  flex-shrink: 0;
}

.info-value {
  font-weight: 500;
}

.entry-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.entry-item {
  padding: 16px 18px;
  border-radius: 10px;
  background: #f7f9fd;
  cursor: pointer;
  transition: all 0.18s ease;
  border: 1px solid transparent;
}

.entry-item:hover {
  background: #fff;
  border-color: #c9d8ff;
  box-shadow: 0 8px 18px rgba(47, 99, 242, 0.12);
  transform: translateY(-2px);
}

.entry-icon {
  font-size: 20px;
  color: var(--brand);
}

.entry-name {
  margin-top: 10px;
  font-size: 14px;
  font-weight: 600;
}

.entry-desc {
  margin-top: 4px;
  font-size: 12px;
  color: var(--text-sub);
}
</style>
