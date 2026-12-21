<template>
  <div class="page dashboard-page">
    <!-- 欢迎区域 -->
    <div class="welcome">
      <div>
        <h2>{{ greeting }}，{{ auth.displayName || '业主' }}</h2>
        <p>欢迎使用住宅公寓服务平台，及时了解房屋状态和物业服务动态。</p>
      </div>

      <div class="welcome-badge">
        <span class="badge-label">账号状态</span>
        <el-tag
          :type="tagTypeOf(auditStatusMap, currentAuditStatus)"
          effect="light"
        >
          {{ labelOf(auditStatusMap, currentAuditStatus) }}
        </el-tag>
      </div>
    </div>

    <!-- 账号审核提醒 -->
    <el-alert
      v-if="currentAuditStatus === 'PENDING'"
      class="audit-alert"
      type="warning"
      :closable="false"
      show-icon
      title="账号正在审核中"
      description="审核通过前可以浏览房源，但暂时不能提交入住申请。你可以先完善个人资料。"
    >
      <template #default>
        <el-button link type="primary" @click="router.push('/profile')">
          完善个人资料
        </el-button>
      </template>
    </el-alert>

    <el-alert
      v-else-if="currentAuditStatus === 'REJECTED'"
      class="audit-alert"
      type="error"
      :closable="false"
      show-icon
      title="账号审核未通过"
      description="请前往个人资料页面检查并完善认证信息。"
    >
      <template #default>
        <el-button link type="primary" @click="router.push('/profile')">
          查看个人资料
        </el-button>
      </template>
    </el-alert>

    <!-- 当前业务状态 -->
    <div class="panel status-panel" v-loading="loading.stays || loading.applications">
      <div class="panel-head">
        <span class="panel-title">我的房屋与业务状态</span>
        <el-button link type="primary" @click="router.push('/stays')">
          入住记录
        </el-button>
      </div>

      <!-- 当前有正式入住记录 -->
      <template v-if="activeStay">
        <div class="home-card">
          <div class="home-card-main">
            <div class="home-card-icon">
              <el-icon><House /></el-icon>
            </div>

            <div class="home-card-info">
              <div class="home-card-label">当前居住房屋</div>
              <div class="home-card-address">
                {{ activeStay.buildingName || '公寓' }}
                ·
                {{ activeStay.roomNumber || '房间信息' }}
              </div>
              <div class="home-card-time">
                入住时间：{{ formatDate(activeStay.actualCheckinAt) }}
              </div>
            </div>
          </div>

          <div class="home-card-status">
            <el-tag
              v-if="currentCheckoutApplication"
              type="warning"
              effect="light"
            >
              正在办理退房
            </el-tag>
            <el-tag
              v-else
              :type="tagTypeOf(stayStatusMap, activeStay.stayStatus)"
              effect="light"
            >
              {{ labelOf(stayStatusMap, activeStay.stayStatus) }}
            </el-tag>
          </div>
        </div>

        <div class="home-detail-grid">
          <div class="home-detail-item">
            <span class="detail-label">入住时长</span>
            <strong>{{ daysFrom(activeStay.actualCheckinAt) }} 天</strong>
          </div>

          <div class="home-detail-item">
            <span class="detail-label">入住凭证</span>
            <strong>{{ labelOf(voucherStatusMap, activeStay.voucherStatus) }}</strong>
          </div>

          <div class="home-detail-item">
            <span class="detail-label">入住状态</span>
            <strong>{{ labelOf(stayStatusMap, activeStay.stayStatus) }}</strong>
          </div>
        </div>

        <!-- 退房申请状态 -->
        <div
          v-if="currentCheckoutApplication"
          class="business-notice checkout-notice"
        >
          <div class="business-notice-content">
            <div class="business-notice-title">
              <el-icon><Clock /></el-icon>
              退房申请办理中
            </div>
            <div class="business-notice-desc">
              当前退房申请：
              {{ labelOf(applicationStatusMap, currentCheckoutApplication.applicationStatus) }}
              <span v-if="currentCheckoutApplication.submittedAt">
                · 提交于 {{ formatDateTime(currentCheckoutApplication.submittedAt) }}
              </span>
            </div>
          </div>
          <el-button
            type="primary"
            link
            @click="router.push('/applications')"
          >
            查看进度
          </el-button>
        </div>
      </template>

      <!-- 没有正式入住记录 -->
      <template v-else>
        <div class="empty-home">
          <div class="empty-home-icon">
            <el-icon><House /></el-icon>
          </div>

          <div class="empty-home-content">
            <div class="empty-home-title">{{ businessStatus.title }}</div>
            <div class="empty-home-desc">{{ businessStatus.description }}</div>
          </div>

          <div class="empty-home-actions">
            <el-button
              v-if="businessStatus.showApplications"
              type="primary"
              @click="router.push('/applications')"
            >
              查看申请
            </el-button>
            <el-button
              v-if="businessStatus.showRooms"
              type="primary"
              @click="router.push('/rooms')"
            >
              浏览房源
            </el-button>
            <el-button
              v-if="businessStatus.showRecommend"
              plain
              @click="router.push('/recommend')"
            >
              智能推荐
            </el-button>
          </div>
        </div>
      </template>

      <el-alert
        v-if="stayError"
        class="section-error"
        type="error"
        :closable="false"
        show-icon
        title="入住信息暂时无法加载"
        description="请稍后刷新页面，或前往我的入住查看记录。"
      />
    </div>

    <!-- 业务待办 -->
    <div class="panel todo-panel" v-loading="loading.applications">
      <div class="panel-head">
        <span class="panel-title">业务办理</span>
        <el-button link type="primary" @click="router.push('/applications')">
          全部申请
        </el-button>
      </div>

      <div class="todo-summary">
        <div class="todo-summary-main">
          <span class="todo-summary-label">待关注业务</span>
          <strong>{{ todoItems.length }}</strong>
          <span class="todo-summary-desc">
            {{ todoItems.length > 0 ? '有业务需要关注' : '目前没有待关注业务' }}
          </span>
        </div>
        <div class="todo-summary-icon">
          <el-icon><Tickets /></el-icon>
        </div>
      </div>

      <div v-if="todoItems.length" class="todo-list">
        <div
          v-for="item in todoItems"
          :key="item.id"
          class="todo-item"
          @click="router.push('/applications')"
        >
          <div class="todo-item-icon" :class="item.typeClass">
            <el-icon>
              <component :is="item.icon" />
            </el-icon>
          </div>

          <div class="todo-item-content">
            <div class="todo-item-title">{{ item.title }}</div>
            <div class="todo-item-desc">{{ item.description }}</div>
          </div>

          <el-tag :type="item.tagType" effect="light" size="small">
            {{ item.statusText }}
          </el-tag>

          <el-icon class="todo-arrow"><ArrowRight /></el-icon>
        </div>
      </div>

      <el-empty
        v-else
        :image-size="56"
        description="暂无需要关注的申请"
      />

      <el-alert
        v-if="applicationError"
        class="section-error"
        type="warning"
        :closable="false"
        show-icon
        title="申请信息暂时无法加载"
        description="请前往我的申请页面重新查询。"
      />
    </div>

    <!-- 常用服务 -->
    <div class="panel service-panel">
      <div class="panel-head">
        <span class="panel-title">生活服务</span>
        <span class="panel-subtitle">常用物业服务入口</span>
      </div>

      <div class="service-grid">
        <div
          v-for="item in serviceEntries"
          :key="item.path"
          class="service-item"
          @click="router.push(item.path)"
        >
          <div class="service-icon" :class="item.colorClass">
            <el-icon><component :is="item.icon" /></el-icon>
          </div>
          <div class="service-name">{{ item.title }}</div>
          <div class="service-desc">{{ item.desc }}</div>
        </div>
      </div>
    </div>

    <!-- 物业公告 -->
    <div class="panel notice-panel" v-loading="loading.notices">
      <div class="panel-head">
        <span class="panel-title">物业公告</span>
        <el-button link type="primary" @click="router.push('/notices')">
          查看全部
        </el-button>
      </div>

      <div v-if="notices.length" class="notice-list">
        <div
          v-for="notice in notices"
          :key="notice.id"
          class="notice-item"
          @click="router.push('/notices')"
        >
          <div class="notice-item-main">
            <div class="notice-item-title">
              <el-tag
                v-if="notice.noticeStatus"
                size="small"
                effect="plain"
                type="info"
              >
                {{ labelOf(noticeStatusMap, notice.noticeStatus) }}
              </el-tag>
              <span>{{ notice.title }}</span>
            </div>
            <div class="notice-item-content">
              {{ notice.content || '暂无公告摘要' }}
            </div>
          </div>

          <span class="notice-item-date">
            {{ formatDate(notice.publishAt || notice.effectiveAt) }}
          </span>
        </div>
      </div>

      <el-empty
        v-else
        :image-size="56"
        description="暂无公告"
      />

      <el-alert
        v-if="noticeError"
        class="section-error"
        type="warning"
        :closable="false"
        show-icon
        title="公告暂时无法加载"
        description="你仍然可以通过公告通知页面查看物业信息。"
      />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/store/auth'
import {
  getProfile,
  listStays,
  pageApplications,
  pageNotices
} from '@/api'
import {
  auditStatusMap,
  stayStatusMap,
  voucherStatusMap,
  applicationStatusMap,
  applicationTypeMap,
  noticeStatusMap,
  labelOf,
  tagTypeOf
} from '@/utils/dict'
import {
  daysFrom,
  formatDate,
  formatDateTime
} from '@/utils/format'

const router = useRouter()
const auth = useAuthStore()

const stays = ref([])
const applications = ref([])
const notices = ref([])

const currentAuditStatus = ref(auth.auditStatus || 'PENDING')

const loading = ref({
  profile: false,
  stays: false,
  applications: false,
  notices: false
})

const stayError = ref(false)
const applicationError = ref(false)
const noticeError = ref(false)

// 当前正式入住记录：正式入住只认 ACTIVE
const activeStay = computed(() => {
  return stays.value.find(item => item.stayStatus === 'ACTIVE') || null
})

// 当前房屋对应的退房申请
const currentCheckoutApplication = computed(() => {
  if (!activeStay.value) return null

  const matched = applications.value.filter(item => {
    return (
      item.applicationType === 'CHECK_OUT' &&
      item.roomId === activeStay.value.roomId &&
      ['SUBMITTED', 'APPROVED'].includes(item.applicationStatus)
    )
  })

  return matched.sort((a, b) => {
    return new Date(b.updatedAt || b.submittedAt || 0)
      - new Date(a.updatedAt || a.submittedAt || 0)
  })[0] || null
})

// 入住申请处理中记录
const currentCheckinApplication = computed(() => {
  const matched = applications.value.filter(item => {
    return (
      item.applicationType === 'CHECK_IN' &&
      ['SUBMITTED', 'APPROVED'].includes(item.applicationStatus)
    )
  })

  return matched.sort((a, b) => {
    return new Date(b.updatedAt || b.submittedAt || 0)
      - new Date(a.updatedAt || a.submittedAt || 0)
  })[0] || null
})

// 最近一条已关闭的入住记录
const latestClosedStay = computed(() => {
  const matched = stays.value.filter(item => item.stayStatus === 'CLOSED')

  return matched.sort((a, b) => {
    return new Date(b.actualCheckoutAt || b.actualCheckinAt || 0)
      - new Date(a.actualCheckoutAt || a.actualCheckinAt || 0)
  })[0] || null
})

// 没有正式入住时的首页状态
const businessStatus = computed(() => {
  if (currentAuditStatus.value === 'PENDING') {
    return {
      title: '账号审核中',
      description: '账号审核通过后即可办理入住业务，你可以先浏览房源。',
      showApplications: false,
      showRooms: true,
      showRecommend: false
    }
  }

  if (currentAuditStatus.value === 'REJECTED') {
    return {
      title: '请先完善账号资料',
      description: '账号审核尚未通过，请检查个人资料和认证信息。',
      showApplications: false,
      showRooms: false,
      showRecommend: false
    }
  }

  if (currentCheckinApplication.value) {
    const approved = currentCheckinApplication.value.applicationStatus === 'APPROVED'

    return {
      title: approved ? '入住申请已通过' : '入住申请审核中',
      description: approved
        ? '申请已通过，请留意后续正式入住办理。正式入住以入住记录为准。'
        : '你的入住申请已提交，请在我的申请中查看办理进度。',
      showApplications: true,
      showRooms: false,
      showRecommend: false
    }
  }

  if (latestClosedStay.value) {
    return {
      title: '当前暂无入住中的房屋',
      description: '你可以查看历史入住记录，或重新浏览可申请房源。',
      showApplications: true,
      showRooms: true,
      showRecommend: true
    }
  }

  return {
    title: '欢迎使用业主服务',
    description: '当前暂无正式入住记录，可以浏览房源并选择合适的房屋。',
    showApplications: true,
    showRooms: true,
    showRecommend: true
  }
})

// 业务待办：只统计入住、退房申请中或已通过待办理的记录
const todoItems = computed(() => {
  return applications.value
    .filter(item => {
      return ['SUBMITTED', 'APPROVED'].includes(item.applicationStatus)
    })
    .map(item => {
      const isCheckout = item.applicationType === 'CHECK_OUT'
      const approved = item.applicationStatus === 'APPROVED'

      return {
        id: item.id,
        title: isCheckout ? '退房申请' : '入住申请',
        description: [
          item.buildingName,
          item.roomNumber,
          item.submittedAt ? formatDateTime(item.submittedAt) : ''
        ].filter(Boolean).join(' · '),
        statusText: approved ? '审核通过' : '审核中',
        tagType: approved ? 'success' : 'warning',
        icon: isCheckout ? 'House' : 'Document',
        typeClass: isCheckout ? 'todo-checkout' : 'todo-checkin'
      }
    })
    .sort((a, b) => {
      const first = applications.value.find(item => item.id === a.id)
      const second = applications.value.find(item => item.id === b.id)

      return new Date(second?.updatedAt || second?.submittedAt || 0)
        - new Date(first?.updatedAt || first?.submittedAt || 0)
    })
})

// 生活服务入口
const serviceEntries = computed(() => {
  const entries = [
    {
      path: '/access',
      title: '门禁授权',
      desc: '查看门禁权限',
      icon: 'Lock',
      colorClass: 'service-blue'
    },
    {
      path: '/visitors',
      title: '访客预约',
      desc: '登记来访亲友',
      icon: 'User',
      colorClass: 'service-green'
    },
    {
      path: '/vehicles',
      title: '车辆登记',
      desc: '管理常用车辆',
      icon: 'Van',
      colorClass: 'service-orange'
    },
    {
      path: '/notices',
      title: '公告通知',
      desc: '查看物业通知',
      icon: 'BellFilled',
      colorClass: 'service-purple'
    },
    {
      path: '/applications',
      title: '我的申请',
      desc: '跟踪业务办理',
      icon: 'Tickets',
      colorClass: 'service-cyan'
    },
    {
      path: '/consultation',
      title: '智能咨询',
      desc: '物业问题答疑',
      icon: 'ChatDotRound',
      colorClass: 'service-pink'
    }
  ]

  // 未正式入住时，房源浏览也是重要服务入口
  if (!activeStay.value) {
    entries.unshift({
      path: '/rooms',
      title: '房源中心',
      desc: '查看可申请房源',
      icon: 'OfficeBuilding',
      colorClass: 'service-blue'
    })
  }

  return entries
})

const greeting = computed(() => {
  const hour = new Date().getHours()

  if (hour < 6) return '夜深了'
  if (hour < 12) return '早上好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

// 分页读取全部申请，避免只读取第一页导致状态遗漏
async function loadAllApplications(applicationType) {
  const pageSize = 50
  let pageNum = 1
  let total = 0
  const result = []

  do {
    const response = await pageApplications({
      applicationType,
      pageNum,
      pageSize
    })

    const list = Array.isArray(response?.list) ? response.list : []

    result.push(...list)
    total = Number(response?.total || 0)

    if (list.length === 0) break

    pageNum += 1
  } while (result.length < total)

  return result
}

// 分区加载首页数据，一个区域失败不影响其他区域
async function loadDashboard() {
  loading.value = {
    profile: true,
    stays: true,
    applications: true,
    notices: true
  }

  const results = await Promise.allSettled([
    getProfile(),
    listStays(),
    Promise.all([
      loadAllApplications('CHECK_IN'),
      loadAllApplications('CHECK_OUT')
    ]),
    pageNotices({
      pageNum: 1,
      pageSize: 5
    })
  ])

  // 账号资料
  if (results[0].status === 'fulfilled') {
    const profile = results[0].value

    if (profile) {
      currentAuditStatus.value = profile.auditStatus || currentAuditStatus.value
      auth.updateUser(profile)
    }
  }

  // 入住记录
  if (results[1].status === 'fulfilled') {
    stays.value = Array.isArray(results[1].value)
      ? results[1].value
      : []
    stayError.value = false
  } else {
    stayError.value = true
  }

  // 入住与退房申请
  if (results[2].status === 'fulfilled') {
    applications.value = [
      ...results[2].value[0],
      ...results[2].value[1]
    ]
    applicationError.value = false
  } else {
    applicationError.value = true
  }

  // 公告
  if (results[3].status === 'fulfilled') {
    const response = results[3].value
    const list = Array.isArray(response?.list) ? response.list : []

    notices.value = [...list].sort((a, b) => {
      return new Date(b.publishAt || b.effectiveAt || 0)
        - new Date(a.publishAt || a.effectiveAt || 0)
    })
    noticeError.value = false
  } else {
    noticeError.value = true
  }

  loading.value = {
    profile: false,
    stays: false,
    applications: false,
    notices: false
  }
}

onMounted(() => {
  loadDashboard()
})
</script>

<style scoped>
.dashboard-page {
  padding-bottom: 24px;
}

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

.panel {
  margin-top: 16px;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.panel-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-main);
}

.panel-subtitle {
  color: var(--text-sub);
  font-size: 12px;
}

/* 当前房屋 */
.home-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 20px;
  border-radius: 12px;
  background: linear-gradient(110deg, #f1f5ff, #f7f9ff);
  border: 1px solid #e3eaff;
}

.home-card-main {
  display: flex;
  align-items: center;
  gap: 16px;
  min-width: 0;
}

.home-card-icon {
  width: 52px;
  height: 52px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 14px;
  background: #e2eaff;
  color: var(--brand);
  font-size: 25px;
}

.home-card-info {
  min-width: 0;
}

.home-card-label {
  color: var(--text-sub);
  font-size: 12px;
}

.home-card-address {
  margin-top: 5px;
  color: var(--text-main);
  font-size: 20px;
  font-weight: 650;
}

.home-card-time {
  margin-top: 7px;
  color: var(--text-sub);
  font-size: 12px;
}

.home-detail-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin-top: 14px;
}

.home-detail-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 14px 16px;
  border-radius: 10px;
  background: #f8faff;
}

.detail-label {
  color: var(--text-sub);
  font-size: 12px;
}

.home-detail-item strong {
  color: var(--text-main);
  font-size: 15px;
  font-weight: 600;
}

.business-notice {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 14px;
  padding: 14px 16px;
  border-radius: 10px;
}

.checkout-notice {
  background: #fff8eb;
  border: 1px solid #f6e4bf;
}

.business-notice-content {
  min-width: 0;
}

.business-notice-title {
  display: flex;
  align-items: center;
  gap: 7px;
  color: #a66a13;
  font-size: 14px;
  font-weight: 600;
}

.business-notice-desc {
  margin-top: 6px;
  color: var(--text-sub);
  font-size: 12px;
}

/* 无入住记录 */
.empty-home {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 22px;
  border-radius: 12px;
  background: #f8faff;
  border: 1px dashed #dce5f5;
}

.empty-home-icon {
  width: 48px;
  height: 48px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 12px;
  background: #eaf0ff;
  color: var(--brand);
  font-size: 23px;
}

.empty-home-content {
  flex: 1;
  min-width: 0;
}

.empty-home-title {
  color: var(--text-main);
  font-size: 16px;
  font-weight: 600;
}

.empty-home-desc {
  margin-top: 6px;
  color: var(--text-sub);
  font-size: 13px;
  line-height: 1.6;
}

.empty-home-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

/* 业务待办 */
.todo-summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 18px;
  border-radius: 10px;
  background: #f6f8fc;
}

.todo-summary-main {
  display: flex;
  align-items: baseline;
  gap: 12px;
  flex-wrap: wrap;
}

.todo-summary-label {
  color: var(--text-sub);
  font-size: 13px;
}

.todo-summary-main strong {
  color: var(--brand);
  font-size: 28px;
  font-weight: 700;
}

.todo-summary-desc {
  color: var(--text-sub);
  font-size: 12px;
}

.todo-summary-icon {
  width: 42px;
  height: 42px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 12px;
  background: #e8efff;
  color: var(--brand);
  font-size: 21px;
}

.todo-list {
  margin-top: 10px;
}

.todo-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 13px 4px;
  border-bottom: 1px solid #edf0f5;
  cursor: pointer;
  transition: background 0.18s ease;
}

.todo-item:last-child {
  border-bottom: none;
}

.todo-item:hover {
  background: #fafbfe;
}

.todo-item-icon {
  width: 38px;
  height: 38px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 10px;
  font-size: 18px;
}

.todo-checkin {
  color: #3473e6;
  background: #eaf1ff;
}

.todo-checkout {
  color: #c18732;
  background: #fff4df;
}

.todo-item-content {
  flex: 1;
  min-width: 0;
}

.todo-item-title {
  color: var(--text-main);
  font-size: 13px;
  font-weight: 600;
}

.todo-item-desc {
  margin-top: 5px;
  color: var(--text-sub);
  font-size: 12px;
}

.todo-arrow {
  color: #a0aabe;
  font-size: 15px;
}

.section-error {
  margin-top: 12px;
}

/* 生活服务 */
.service-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 12px;
}

.service-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 17px 8px;
  border-radius: 10px;
  background: #f8faff;
  border: 1px solid transparent;
  cursor: pointer;
  transition: all 0.18s ease;
}

.service-item:hover {
  background: #fff;
  border-color: #dce6ff;
  box-shadow: 0 6px 16px rgba(47, 99, 242, 0.08);
  transform: translateY(-2px);
}

.service-icon {
  width: 42px;
  height: 42px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 12px;
  font-size: 21px;
}

.service-blue {
  color: #3974e8;
  background: #e9f0ff;
}

.service-green {
  color: #24a17a;
  background: #e6f7f0;
}

.service-orange {
  color: #d68a32;
  background: #fff2df;
}

.service-purple {
  color: #8865d8;
  background: #f1ebff;
}

.service-cyan {
  color: #2996b5;
  background: #e6f7fb;
}

.service-pink {
  color: #d56b91;
  background: #fff0f5;
}

.service-name {
  margin-top: 10px;
  color: var(--text-main);
  font-size: 13px;
  font-weight: 600;
}

.service-desc {
  margin-top: 5px;
  color: var(--text-sub);
  font-size: 11px;
  text-align: center;
}

/* 公告 */
.notice-list {
  display: flex;
  flex-direction: column;
}

.notice-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  padding: 14px 4px;
  border-bottom: 1px solid #edf0f5;
  cursor: pointer;
}

.notice-item:last-child {
  border-bottom: none;
}

.notice-item:hover .notice-item-title span {
  color: var(--brand);
}

.notice-item-main {
  flex: 1;
  min-width: 0;
}

.notice-item-title {
  display: flex;
  align-items: center;
  gap: 9px;
  color: var(--text-main);
  font-size: 13px;
  font-weight: 600;
}

.notice-item-title span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.notice-item-content {
  margin-top: 6px;
  color: var(--text-sub);
  font-size: 12px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.notice-item-date {
  flex-shrink: 0;
  color: #9aa5b6;
  font-size: 12px;
}

@media (max-width: 1100px) {
  .service-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 768px) {
  .welcome {
    align-items: flex-start;
    gap: 14px;
    padding: 20px;
  }

  .welcome h2 {
    font-size: 19px;
  }

  .welcome p {
    line-height: 1.6;
  }

  .home-card {
    align-items: flex-start;
    flex-direction: column;
  }

  .home-card-status {
    align-self: flex-start;
  }

  .home-detail-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .empty-home {
    align-items: flex-start;
    flex-wrap: wrap;
  }

  .empty-home-content {
    flex-basis: calc(100% - 64px);
  }

  .empty-home-actions {
    width: 100%;
    padding-left: 64px;
  }

  .service-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }

  .todo-item {
    gap: 8px;
  }
}

@media (max-width: 480px) {
  .welcome {
    flex-direction: column;
  }

  .welcome-badge {
    align-items: flex-start;
  }

  .home-detail-grid {
    grid-template-columns: 1fr 1fr;
  }

  .service-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .notice-item {
    align-items: flex-start;
    flex-direction: column;
    gap: 7px;
  }

  .notice-item-date {
    align-self: flex-end;
  }

  .todo-summary-main {
    gap: 8px;
  }

  .business-notice {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
