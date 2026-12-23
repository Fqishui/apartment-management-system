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
        meta: {
          title: '首页',
          icon: 'HomeFilled',
          menuGroup: '首页',
          menuOrder: 1,
          showInMenu: true
        }
      },
      {
        path: 'stays',
        name: 'stays',
        component: () => import('@/views/StayListView.vue'),
        meta: {
          title: '我的入住',
          icon: 'House',
          menuGroup: '我的',
          menuOrder: 1,
          showInMenu: true
        }
      },
      {
        path: 'applications',
        name: 'applications',
        component: () => import('@/views/ApplicationListView.vue'),
        meta: {
          title: '我的申请',
          icon: 'Tickets',
          menuGroup: '我的',
          menuOrder: 2,
          showInMenu: true
        }
      },
      {
        path: 'rooms',
        name: 'rooms',
        component: () => import('@/views/RoomListView.vue'),
        meta: {
          title: '房源中心',
          icon: 'OfficeBuilding',
          menuGroup: '房源中心',
          menuOrder: 1,
          showInMenu: true
        }
      },
      {
        // 智能推荐已并入房源中心，保留旧地址兼容，跳转到内嵌视图
        path: 'recommend',
        name: 'recommend',
        redirect: { path: '/rooms', query: { tab: 'recommend' } },
        meta: {
          title: '智能推荐',
          icon: 'MagicStick',
          menuGroup: '房源中心',
          menuOrder: 2,
          showInMenu: false
        }
      },
      {
        path: 'access',
        name: 'access',
        component: () => import('@/views/AccessView.vue'),
        meta: {
          title: '门禁授权',
          icon: 'Lock',
          menuGroup: '生活服务',
          menuOrder: 1,
          showInMenu: true
        }
      },
      {
        path: 'notices',
        name: 'notices',
        component: () => import('@/views/NoticeView.vue'),
        meta: {
          title: '公告',
          icon: 'BellFilled',
          menuGroup: '公告',
          menuOrder: 1,
          showInMenu: true
        }
      },
      {
        path: 'visitors',
        name: 'visitors',
        component: () => import('@/views/VisitorView.vue'),
        meta: {
          title: '访客预约',
          icon: 'User',
          menuGroup: '生活服务',
          menuOrder: 2,
          showInMenu: true
        }
      },
      {
        path: 'vehicles',
        name: 'vehicles',
        component: () => import('@/views/VehicleView.vue'),
        meta: {
          title: '车辆登记',
          icon: 'Van',
          menuGroup: '生活服务',
          menuOrder: 3,
          showInMenu: true
        }
      },
      {
        path: 'bills',
        name: 'bills',
        component: () => import('@/views/BillCenterView.vue'),
        meta: {
          title: '缴费中心',
          icon: 'Money',
          menuGroup: '我的',
          menuOrder: 3,
          showInMenu: true
        }
      },
      {
        path: 'bills/:id',
        name: 'bill-detail',
        component: () => import('@/views/BillDetailView.vue'),
        meta: {
          title: '账单详情',
          icon: 'Money',
          menuGroup: '我的',
          menuOrder: 0,
          showInMenu: false
        }
      },
      {
        path: 'payments',
        name: 'payments',
        component: () => import('@/views/PaymentListView.vue'),
        meta: {
          title: '缴费记录',
          icon: 'Tickets',
          menuGroup: '我的',
          menuOrder: 4,
          showInMenu: true
        }
      },
      {
        path: 'consultation',
        name: 'consultation',
        component: () => import('@/views/ConsultationView.vue'),
        meta: {
          title: '智能咨询',
          icon: 'ChatDotRound',
          menuGroup: '智能咨询',
          menuOrder: 1,
          showInMenu: true
        }
      },
      {
        path: 'profile',
        name: 'profile',
        component: () => import('@/views/ProfileView.vue'),
        meta: {
          title: '个人资料',
          icon: 'Setting',
          menuGroup: '我的',
          menuOrder: 5,
          showInMenu: true
        }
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
