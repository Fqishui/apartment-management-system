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
        meta: { title: '全局工作台', icon: 'Odometer' }
      },
      {
        path: 'accounts',
        name: 'accounts',
        component: () => import('@/views/AccountsView.vue'),
        meta: { title: '运营人员账号', icon: 'User' }
      },
      {
        path: 'users',
        name: 'users',
        component: () => import('@/views/UserView.vue'),
        meta: { title: '业主账号', icon: 'UserFilled' }
      },
      {
        path: 'rooms',
        name: 'rooms',
        component: () => import('@/views/RoomView.vue'),
        meta: { title: '楼宇房间', icon: 'OfficeBuilding' }
      },
      {
        path: 'access',
        name: 'access',
        component: () => import('@/views/AccessView.vue'),
        meta: { title: '门禁区域', icon: 'Lock' }
      },
      {
        path: 'knowledge',
        name: 'knowledge',
        component: () => import('@/views/KnowledgeView.vue'),
        meta: { title: '咨询知识库', icon: 'ChatDotRound' }
      },
      {
        path: 'applications',
        name: 'applications',
        component: () => import('@/views/ApplicationView.vue'),
        meta: { title: '入住与退房监管', icon: 'Tickets' }
      },
      {
        path: 'residents',
        name: 'residents',
        component: () => import('@/views/ResidentView.vue'),
        meta: { title: '访客与车辆', icon: 'Van' }
      },
      {
        path: 'notices',
        name: 'notices',
        component: () => import('@/views/NoticeView.vue'),
        meta: { title: '公告管理', icon: 'BellFilled' }
      },
      {
        path: 'statistics',
        name: 'statistics',
        component: () => import('@/views/StatisticsView.vue'),
        meta: { title: '综合统计与数据分析', icon: 'PieChart' }
      },
      {
        path: 'logs/login',
        name: 'loginLogs',
        component: () => import('@/views/LoginLogView.vue'),
        meta: { title: '登录日志', icon: 'Document' }
      },
      {
        path: 'logs/operation',
        name: 'operationLogs',
        component: () => import('@/views/OperationLogView.vue'),
        meta: { title: '操作日志', icon: 'Tickets' }
      },
      {
        path: 'finance',
        name: 'finance',
        component: () => import('@/views/FinanceView.vue'),
        meta: { title: '收费规则与财务监管', icon: 'Money' }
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
