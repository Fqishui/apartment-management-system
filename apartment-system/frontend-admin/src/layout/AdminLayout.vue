<template>
  <div class="admin-layout">
    <aside class="sidebar">
      <div class="brand">
        <div class="brand-mark">寓</div>
        <div class="brand-text">
          <div class="brand-name">住宅公寓管理</div>
          <div class="brand-sub">管理后台</div>
        </div>
      </div>

      <el-menu
        :default-active="activeMenu"
        :default-openeds="openGroups"
        router
        class="side-menu"
        background-color="transparent"
        text-color="#b9c7e2"
        active-text-color="#ffffff"
      >
        <template v-for="item in menus" :key="item.path || item.title">
          <el-sub-menu v-if="item.children" :index="item.title">
            <template #title>
              <el-icon><component :is="item.icon" /></el-icon>
              <span>{{ item.title }}</span>
            </template>
            <el-menu-item v-for="child in item.children" :key="child.path" :index="child.path">
              {{ child.title }}
            </el-menu-item>
          </el-sub-menu>
          <el-menu-item v-else :index="item.path">
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.title }}</span>
          </el-menu-item>
        </template>
      </el-menu>

      <div class="side-footer">© 2026 住宅公寓管理系统</div>
    </aside>

    <div class="main">
      <header class="topbar">
        <div class="topbar-title">{{ route.meta.title }}</div>
        <div class="topbar-right">
          <span class="today">{{ today }}</span>
          <el-dropdown trigger="click" @command="onCommand">
            <span class="user">
              <el-avatar :size="30" class="avatar">{{ avatarText }}</el-avatar>
              <span class="user-name">{{ auth.displayName }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item disabled>{{ auth.user && auth.user.username }}</el-dropdown-item>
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
  { path: '/dashboard', title: '全局工作台', icon: 'Odometer' },
  {
    title: '组织与账号管理',
    icon: 'UserFilled',
    children: [
      { path: '/accounts', title: '运营人员账号' },
      { path: '/users', title: '业主账号' }
    ]
  },
  {
    title: '房产资源档案',
    icon: 'OfficeBuilding',
    children: [{ path: '/rooms', title: '楼宇与房间' }]
  },
  {
    title: '业务基础配置',
    icon: 'Setting',
    children: [
      { path: '/access', title: '门禁区域' },
      { path: '/knowledge', title: '咨询知识库' }
    ]
  },
  {
    title: '全局业务监管',
    icon: 'Monitor',
    children: [
      { path: '/applications', title: '入住与退房' },
      { path: '/residents', title: '访客与车辆' },
      { path: '/notices', title: '公告管理' }
    ]
  },
  { path: '/statistics', title: '综合统计分析', icon: 'PieChart' },
  {
    title: '安全审计与运维',
    icon: 'Document',
    children: [
      { path: '/logs/login', title: '登录日志' },
      { path: '/logs/operation', title: '操作日志' }
    ]
  },
  { path: '/finance', title: '收费规则与财务监管', icon: 'Money' }
]

const openGroups = menus.filter((item) => item.children).map((item) => item.title)

const activeMenu = computed(() => route.path)

const avatarText = computed(() => {
  const name = auth.displayName
  return name ? name.slice(0, 1) : '管'
})

const today = new Date().toLocaleDateString('zh-CN', {
  year: 'numeric',
  month: 'long',
  day: 'numeric',
  weekday: 'long'
})

async function onCommand(command) {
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
.admin-layout {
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

.side-menu :deep(.el-sub-menu__title) {
  height: 44px;
  line-height: 44px;
  border-radius: 8px;
  font-size: 14px;
}

.side-menu :deep(.el-sub-menu__title:hover) {
  background: rgba(255, 255, 255, 0.08);
}

.side-menu :deep(.el-sub-menu .el-menu-item) {
  height: 38px;
  line-height: 38px;
  padding-left: 44px !important;
  min-width: auto;
  font-size: 13px;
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
</style>
