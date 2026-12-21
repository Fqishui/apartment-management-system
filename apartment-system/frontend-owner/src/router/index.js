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
    path: '/register',
    name: 'register',
    component: () => import('@/views/RegisterView.vue'),
    meta: { public: true, title: '注册' }
  },
  {
    path: '/',
    component: () => import('@/layout/OwnerLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('@/views/DashboardView.vue'),
        meta: { title: '我的工作台', icon: 'HomeFilled' }
      },
      {
        path: 'stays',
        name: 'stays',
        component: () => import('@/views/StayListView.vue'),
        meta: { title: '我的入住', icon: 'House' }
      },
      {
        path: 'applications',
        name: 'applications',
        component: () => import('@/views/ApplicationListView.vue'),
        meta: { title: '我的申请', icon: 'Tickets' }
      },
      {
        path: 'rooms',
        name: 'rooms',
        component: () => import('@/views/RoomListView.vue'),
        meta: { title: '房源中心', icon: 'OfficeBuilding' }
      },
      {
        path: 'recommend',
        name: 'recommend',
        component: () => import('@/views/RecommendView.vue'),
        meta: { title: '智能推荐', icon: 'MagicStick' }
      },
      {
        path: 'access',
        name: 'access',
        component: () => import('@/views/AccessView.vue'),
        meta: { title: '门禁授权', icon: 'Lock' }
      },
      {
        path: 'notices',
        name: 'notices',
        component: () => import('@/views/NoticeView.vue'),
        meta: { title: '公告通知', icon: 'BellFilled' }
      },
      {
        path: 'visitors',
        name: 'visitors',
        component: () => import('@/views/VisitorView.vue'),
        meta: { title: '访客预约', icon: 'User' }
      },
      {
        path: 'vehicles',
        name: 'vehicles',
        component: () => import('@/views/VehicleView.vue'),
        meta: { title: '车辆登记', icon: 'Van' }
      },
      {
        path: 'consultation',
        name: 'consultation',
        component: () => import('@/views/ConsultationView.vue'),
        meta: { title: '智能咨询', icon: 'ChatDotRound' }
      },
      {
        path: 'profile',
        name: 'profile',
        component: () => import('@/views/ProfileView.vue'),
        meta: { title: '个人资料', icon: 'Setting' }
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

// 浏览器标签页标题跟随当前页面，便于多端同时演示时区分
router.afterEach((to) => {
  const title = to.meta.title ? `${to.meta.title} · 业主服务` : '业主服务'
  document.title = title
})

export default router
