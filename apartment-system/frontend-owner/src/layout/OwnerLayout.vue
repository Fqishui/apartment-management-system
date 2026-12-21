<template>
  <div class="owner-layout">
    <aside class="sidebar">
      <div class="brand">
        <div class="brand-mark">寓</div>
        <div class="brand-text">
          <div class="brand-name">住宅公寓服务</div>
          <div class="brand-sub">业主服务平台</div>
        </div>
      </div>

      <el-menu
        :default-active="activeMenu"
        router
        class="side-menu"
        background-color="transparent"
        text-color="#b9c7e2"
        active-text-color="#ffffff"
      >
        <el-menu-item v-for="item in menus" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>

      <div class="side-footer">© 2026 住宅公寓管理系统</div>
    </aside>

    <div class="main">
      <header class="topbar">
        <div class="topbar-title">{{ route.meta.title }}</div>
        <div class="topbar-right">
          <span class="today">{{ today }}</span>
          <el-tag v-if="auth.auditStatus === 'PENDING'" type="warning" effect="light" size="small">
            账号待审核
          </el-tag>
          <el-dropdown trigger="click" @command="onCommand">
            <span class="user">
              <el-avatar :size="30" class="avatar">{{ avatarText }}</el-avatar>
              <span class="user-name">{{ auth.displayName }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item disabled>{{ auth.user && auth.user.username }}</el-dropdown-item>
                <el-dropdown-item command="profile">个人资料</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="content">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox, ElMessage } from 'element-plus'
import { useAuthStore } from '@/store/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const menus = [
  { path: '/dashboard', title: '我的工作台', icon: 'HomeFilled' },
  { path: '/stays', title: '我的入住', icon: 'House' },
  { path: '/applications', title: '我的申请', icon: 'Tickets' },
  { path: '/rooms', title: '房源中心', icon: 'OfficeBuilding' },
  { path: '/recommend', title: '智能推荐', icon: 'MagicStick' },
  { path: '/access', title: '门禁授权', icon: 'Lock' },
  { path: '/notices', title: '公告通知', icon: 'BellFilled' },
  { path: '/visitors', title: '访客预约', icon: 'User' },
  { path: '/vehicles', title: '车辆登记', icon: 'Van' },
  { path: '/consultation', title: '智能咨询', icon: 'ChatDotRound' },
  { path: '/profile', title: '个人资料', icon: 'Setting' }
]

const activeMenu = computed(() => route.path)

const avatarText = computed(() => {
  const name = auth.displayName
  return name ? name.slice(0, 1) : '业'
})

const today = new Date().toLocaleDateString('zh-CN', {
  year: 'numeric',
  month: 'long',
  day: 'numeric',
  weekday: 'long'
})

async function onCommand(command) {
  if (command === 'profile') {
    router.push('/profile')
    return
  }
  if (command !== 'logout') {
    return
  }
  try {
    await ElMessageBox.confirm('确定退出登录吗？', '提示', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  auth.logout()
  ElMessage.success('已退出登录')
  router.replace('/login')
}
</script>

<style scoped>
.owner-layout {
  display: flex;
  height: 100vh;
  overflow: hidden;
}

.sidebar {
  width: 226px;
  flex-shrink: 0;
  background: linear-gradient(180deg, var(--sidebar-bg) 0%, var(--sidebar-bg-2) 100%);
  display: flex;
  flex-direction: column;
  padding: 18px 12px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 4px 8px 20px;
}

.brand-mark {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  background: linear-gradient(135deg, #4a7dff, #2f63f2);
  color: #fff;
  font-size: 18px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 6px 16px rgba(47, 99, 242, 0.35);
}

.brand-name {
  color: #fff;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.5px;
}

.brand-sub {
  color: #7f90b2;
  font-size: 11px;
  margin-top: 3px;
  letter-spacing: 1px;
}

.side-menu {
  border-right: none;
  flex: 1;
  overflow-y: auto;
}

.side-menu :deep(.el-menu-item) {
  height: 44px;
  line-height: 44px;
  margin-bottom: 4px;
  border-radius: 8px;
  font-size: 14px;
}

.side-menu :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.08);
}

.side-menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(90deg, #2f63f2, #4a7dff);
  box-shadow: 0 6px 14px rgba(47, 99, 242, 0.35);
}

.side-footer {
  color: #5d6d8c;
  font-size: 11px;
  text-align: center;
  padding-top: 12px;
}

.main {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.topbar {
  height: 60px;
  flex-shrink: 0;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  box-shadow: 0 1px 8px rgba(20, 40, 90, 0.06);
  z-index: 10;
}

.topbar-title {
  font-size: 16px;
  font-weight: 600;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 18px;
}

.today {
  font-size: 12px;
  color: var(--text-sub);
}

.user {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: var(--text-main);
  font-size: 14px;
  outline: none;
}

.avatar {
  background: var(--brand-light);
  color: var(--brand);
  font-weight: 600;
}

.content {
  flex: 1;
  overflow-y: auto;
  background: var(--page-bg);
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.18s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

/* 1280 宽屏下收窄侧栏与顶栏，给内容区留出足够空间 */
@media (max-width: 1366px) {
  .sidebar {
    width: 200px;
    padding: 14px 10px;
  }

  .brand-name {
    font-size: 14px;
  }

  .side-menu :deep(.el-menu-item) {
    height: 42px;
    line-height: 42px;
    font-size: 13px;
  }

  .topbar {
    padding: 0 18px;
  }

  .today {
    display: none;
  }
}
</style>
