<template>
  <div class="owner-layout">
    <header class="site-header">
      <div class="shell header-inner">
        <div class="brand" @click="router.push('/dashboard')">
          <div class="brand-mark">寓</div>
          <div class="brand-text">
            <div class="brand-name">住宅公寓服务</div>
            <div class="brand-sub">业主服务平台</div>
          </div>
        </div>

        <nav class="site-nav">
          <template v-for="group in navGroups" :key="group.name">
            <!-- 单页分组直接是链接 -->
            <router-link
              v-if="group.items.length === 1"
              :to="group.items[0].path"
              class="nav-link"
              :class="{ active: group.active }"
            >
              {{ group.label }}
            </router-link>

            <!-- 多页分组：悬浮展开 -->
            <div v-else class="nav-item" :class="{ active: group.active }">
              <span class="nav-link">{{ group.label }}</span>
              <div class="nav-drop">
                <router-link
                  v-for="item in group.items"
                  :key="item.path"
                  :to="item.path"
                  class="nav-drop-link"
                  :class="{ active: item.path === route.path }"
                >
                  <el-icon><component :is="item.icon" /></el-icon>
                  <span>{{ item.title }}</span>
                </router-link>
              </div>
            </div>
          </template>
        </nav>

        <div class="header-right">
          <el-tag
            v-if="auth.auditStatus === 'PENDING'"
            type="warning"
            effect="light"
            size="small"
          >
            账号待审核
          </el-tag>

          <button class="icon-btn" type="button" title="公告通知" @click="router.push('/notices')">
            <el-icon><Bell /></el-icon>
          </button>

          <el-dropdown trigger="hover" placement="bottom-end" @command="onCommand">
            <span class="my-entry" :class="{ active: isMineActive }">
              <el-icon><User /></el-icon>
              <span>我的</span>
              <el-icon class="my-caret"><ArrowDown /></el-icon>
            </span>

            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item disabled>
                  {{ auth.displayName || (auth.user && auth.user.username) }}
                </el-dropdown-item>
                <el-dropdown-item
                  v-for="item in myItems"
                  :key="item.path"
                  :command="item.path"
                >
                  {{ item.title }}
                </el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </header>

    <main class="site-main">
      <div class="shell main-inner">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </div>
    </main>

    <footer class="site-footer">
      <div class="shell footer-inner">
        <div class="footer-brand">
          <div class="footer-mark">寓</div>
          <div>
            <div class="footer-name">住宅公寓管理系统</div>
            <div class="footer-sub">让租房、入住与生活服务都在一个地方完成</div>
          </div>
        </div>

        <div class="footer-links">
          <router-link to="/rooms">找房</router-link>
          <router-link to="/stays">我的入住</router-link>
          <router-link to="/bills">缴费中心</router-link>
          <router-link to="/notices">公告通知</router-link>
          <router-link to="/consultation">智能咨询</router-link>
        </div>

        <div class="footer-copy">© 2026 住宅公寓管理系统 · 业主服务端</div>
      </div>
    </footer>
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

// 顶部导航分组：房源中心已合并智能推荐，公告独立成一级，个人相关业务收进「我的」
const GROUP_LABEL = {
  首页: '首页',
  房源中心: '房源中心',
  生活服务: '生活服务',
  智能咨询: '智能咨询',
  公告: '公告',
  我的: '我的'
}

// 导航顺序，未列出的分组不出现在顶部导航里
const GROUP_ORDER = ['首页', '房源中心', '生活服务', '智能咨询', '公告', '我的']

// 从路由 meta 读取菜单项，保证菜单与路由始终同源
const menuItems = computed(() => {
  return router
    .getRoutes()
    .filter(item => {
      return (
        item.meta?.showInMenu === true &&
        item.meta?.menuGroup &&
        item.meta?.title &&
        item.name
      )
    })
    .map(item => ({
      name: item.name,
      path: router.resolve({ name: item.name }).path,
      title: item.meta.title,
      icon: item.meta.icon,
      menuGroup: item.meta.menuGroup,
      menuOrder: Number(item.meta.menuOrder) || 0
    }))
})

const navGroups = computed(() => {
  const groups = new Map()

  menuItems.value.forEach(item => {
    if (!GROUP_LABEL[item.menuGroup]) {
      return
    }
    if (!groups.has(item.menuGroup)) {
      groups.set(item.menuGroup, [])
    }
    groups.get(item.menuGroup).push(item)
  })

  // 「我的」不再占用导航中的位置，改为右侧入口，取代原头像下拉
  return GROUP_ORDER.filter(name => groups.has(name) && name !== '我的').map(name => {
    const items = [...groups.get(name)].sort((a, b) => a.menuOrder - b.menuOrder)
    const active =
      route.meta?.menuGroup === name ||
      items.some(item => {
        if (item.path === '/dashboard') {
          return route.path === '/dashboard'
        }
        return route.path === item.path || route.path.startsWith(`${item.path}/`)
      })

    return {
      name,
      label: GROUP_LABEL[name],
      items,
      active
    }
  })
})

// 「我的」入口下的菜单项，直接复用路由 meta 的标题与排序
const myItems = computed(() => {
  return menuItems.value
    .filter(item => item.menuGroup === '我的')
    .sort((a, b) => a.menuOrder - b.menuOrder)
})

const isMineActive = computed(() => {
  return (
    route.meta?.menuGroup === '我的' ||
    myItems.value.some(item => route.path === item.path || route.path.startsWith(`${item.path}/`))
  )
})

async function onCommand(command) {
  // 除退出登录外，命令值就是目标路由路径
  if (command !== 'logout') {
    router.push(command)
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
  flex-direction: column;
  min-height: 100vh;
  background: var(--page-bg);
}

.shell {
  width: 100%;
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px;
}

/* 顶部固定导航：站点式头部，而不是侧边栏后台 */
.site-header {
  position: sticky;
  top: 0;
  z-index: 30;
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid rgba(35, 45, 60, 0.07);
}

.header-inner {
  display: flex;
  align-items: center;
  gap: 28px;
  height: 72px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  flex-shrink: 0;
}

.brand-mark {
  width: 38px;
  height: 38px;
  border-radius: 11px;
  background: linear-gradient(135deg, #e78f4a, #d4702c);
  color: #fff;
  font-size: 18px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 6px 16px rgba(212, 112, 44, 0.32);
}

.brand-name {
  font-size: 15px;
  font-weight: 650;
  letter-spacing: 0.4px;
  color: var(--text-main);
}

.brand-sub {
  margin-top: 2px;
  font-size: 11px;
  letter-spacing: 1px;
  color: var(--text-sub);
}

.site-nav {
  display: flex;
  align-items: center;
  gap: 4px;
  flex: 1;
  min-width: 0;
}

.nav-link {
  display: inline-flex;
  align-items: center;
  height: 36px;
  padding: 0 14px;
  border-radius: 999px;
  color: var(--text-main);
  font-size: 14px;
  font-weight: 500;
  text-decoration: none;
  cursor: pointer;
  transition: background 0.16s ease, color 0.16s ease;
  white-space: nowrap;
}

.nav-link:hover {
  background: rgba(224, 124, 53, 0.09);
  color: #c1662a;
}

.nav-link.active {
  background: #fdf1e5;
  color: #c1662a;
  font-weight: 600;
}

.nav-item {
  position: relative;
}

.nav-item .nav-link::after {
  content: '';
  width: 0;
  height: 0;
  margin-left: 6px;
  border-left: 4px solid transparent;
  border-right: 4px solid transparent;
  border-top: 4px solid currentColor;
  opacity: 0.55;
}

.nav-item.active > .nav-link {
  color: #c1662a;
  font-weight: 600;
}

.nav-drop {
  position: absolute;
  left: 0;
  top: 100%;
  min-width: 168px;
  padding: 8px;
  border: 1px solid rgba(35, 45, 60, 0.08);
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 16px 32px rgba(26, 33, 44, 0.12);
  opacity: 0;
  visibility: hidden;
  transform: translateY(6px);
  transition: opacity 0.16s ease, transform 0.16s ease, visibility 0.16s;
}

.nav-item:hover .nav-drop,
.nav-item:focus-within .nav-drop {
  opacity: 1;
  visibility: visible;
  transform: translateY(0);
}

.nav-drop-link {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 9px 11px;
  border-radius: 8px;
  color: var(--text-main);
  font-size: 13.5px;
  text-decoration: none;
}

.nav-drop-link:hover {
  background: #f8f5f1;
  color: #c1662a;
}

.nav-drop-link.active {
  background: #fdf1e5;
  color: #c1662a;
  font-weight: 600;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-shrink: 0;
}

.icon-btn {
  width: 34px;
  height: 34px;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px solid rgba(35, 45, 60, 0.1);
  border-radius: 50%;
  background: #fff;
  color: var(--text-sub);
  cursor: pointer;
  transition: color 0.16s ease, border-color 0.16s ease;
}

.icon-btn:hover {
  color: #c1662a;
  border-color: rgba(224, 124, 53, 0.45);
}

/* 右侧「我的」入口：替代原来的头像下拉 */
.my-entry {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 36px;
  padding: 0 16px;
  border-radius: 999px;
  border: 1px solid rgba(35, 45, 60, 0.1);
  background: #fff;
  color: var(--text-main);
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  outline: none;
  transition: color 0.16s ease, border-color 0.16s ease, background 0.16s ease;
}

.my-entry:hover {
  color: #c1662a;
  border-color: rgba(224, 124, 53, 0.45);
  background: #fffaf5;
}

.my-entry.active {
  border-color: rgba(224, 124, 53, 0.45);
  background: #fdf1e5;
  color: #c1662a;
  font-weight: 600;
}

.my-caret {
  font-size: 12px;
  opacity: 0.6;
}

.site-main {
  flex: 1;
}

.main-inner {
  padding: 24px 24px 48px;
}

.site-footer {
  background: #232d3b;
  color: #c9d2de;
}

.footer-inner {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  padding: 26px 24px;
}

.footer-brand {
  display: flex;
  align-items: center;
  gap: 12px;
}

.footer-mark {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: linear-gradient(135deg, #e78f4a, #d4702c);
  color: #fff;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}

.footer-name {
  font-size: 14px;
  font-weight: 600;
  color: #fff;
}

.footer-sub {
  margin-top: 3px;
  font-size: 12px;
  color: #8d9aab;
}

.footer-links {
  display: flex;
  gap: 18px;
  font-size: 13px;
}

.footer-links a {
  color: #c9d2de;
  text-decoration: none;
}

.footer-links a:hover {
  color: #f0a868;
}

.footer-copy {
  font-size: 12px;
  color: #7f8b9c;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.18s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

@media (max-width: 1100px) {
  .header-inner {
    gap: 16px;
  }

  .nav-link {
    padding: 0 10px;
    font-size: 13.5px;
  }

  .icon-btn {
    display: none;
  }
}
</style>
