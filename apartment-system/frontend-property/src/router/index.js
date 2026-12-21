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
    component: () => import('@/layout/PropertyLayout.vue'),
    redirect: '/workbench',
    children: [
      {
        path: 'workbench',
        name: 'workbench',
        component: () => import('@/views/WorkbenchView.vue'),
        meta: { title: '物业工作台', icon: 'Odometer' }
      },
      {
        path: 'owners',
        name: 'owners',
        component: () => import('@/views/OwnerView.vue'),
        meta: { title: '业主与住户服务', icon: 'UserFilled' }
      },
      {
        path: 'rooms',
        name: 'rooms',
        component: () => import('@/views/RoomView.vue'),
        meta: { title: '房源运营', icon: 'OfficeBuilding' }
      },
      {
        // 入住与退房共用同一业务页面，通过 fixedType 锁定申请类型
        path: 'checkin',
        name: 'checkin',
        component: () => import('@/views/ApplicationView.vue'),
        meta: { title: '入住办理', icon: 'Key', fixedType: 'CHECK_IN' }
      },
      {
        path: 'checkout',
        name: 'checkout',
        component: () => import('@/views/ApplicationView.vue'),
        meta: { title: '退房办理', icon: 'SwitchButton', fixedType: 'CHECK_OUT' }
      },
      {
        path: 'access',
        name: 'access',
        component: () => import('@/views/AccessView.vue'),
        meta: { title: '住户通行', icon: 'Lock' }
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
        meta: { title: '公告与服务', icon: 'BellFilled' }
      },
      {
        path: 'knowledge',
        name: 'knowledge',
        component: () => import('@/views/KnowledgeView.vue'),
        meta: { title: '智能咨询', icon: 'ChatDotRound' }
      },
      {
        path: 'statistics',
        name: 'statistics',
        component: () => import('@/views/StatisticsView.vue'),
        meta: { title: '运营统计', icon: 'PieChart' }
      },
      {
        path: 'finance',
        name: 'finance',
        component: () => import('@/views/FinanceView.vue'),
        meta: { title: '收费业务', icon: 'Money' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/workbench'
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
