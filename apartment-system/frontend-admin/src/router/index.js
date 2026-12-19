import { createRouter, createWebHashHistory } from 'vue-router'
import { getToken } from '@/utils/auth'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/',
    component: () => import('@/layout/AdminLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('@/views/DashboardView.vue'),
        meta: { title: '数据概览', icon: 'DataLine' }
      },
      {
        path: 'users',
        name: 'users',
        component: () => import('@/views/UserView.vue'),
        meta: { title: '账号审核', icon: 'UserFilled' }
      },
      {
        path: 'rooms',
        name: 'rooms',
        component: () => import('@/views/RoomView.vue'),
        meta: { title: '楼宇房间', icon: 'OfficeBuilding' }
      },
      {
        path: 'applications',
        name: 'applications',
        component: () => import('@/views/ApplicationView.vue'),
        meta: { title: '入住审批', icon: 'Tickets' }
      },
      {
        path: 'access',
        name: 'access',
        component: () => import('@/views/AccessView.vue'),
        meta: { title: '门禁权限', icon: 'Lock' }
      },
      {
        path: 'notices',
        name: 'notices',
        component: () => import('@/views/NoticeView.vue'),
        meta: { title: '公告管理', icon: 'BellFilled' }
      },
      {
        path: 'residents',
        name: 'residents',
        component: () => import('@/views/ResidentView.vue'),
        meta: { title: '访客车辆', icon: 'Van' }
      },
      {
        path: 'statistics',
        name: 'statistics',
        component: () => import('@/views/StatisticsView.vue'),
        meta: { title: '统计报表', icon: 'PieChart' }
      },
      {
        path: 'knowledge',
        name: 'knowledge',
        component: () => import('@/views/KnowledgeView.vue'),
        meta: { title: '咨询知识库', icon: 'ChatDotRound' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/dashboard'
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.beforeEach((to) => {
  if (to.meta.public) {
    return true
  }
  if (!getToken()) {
    return { path: '/login' }
  }
  return true
})

export default router
