import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/login',
    name: 'login',
    // meta.public 标记为「不需要登录就能访问」的页面
    meta: { public: true, title: '登录' },
    component: () => import('../views/Login.vue'),
  },
  {
    path: '/',
    component: () => import('../layout/MainLayout.vue'),
    redirect: '/messages',
    children: [
      {
        path: 'messages',
        name: 'messages',
        meta: { title: '消息中心' },
        component: () => import('../views/MessageCenter.vue'),
      },
      {
        path: 'reservations',
        name: 'reservations',
        meta: { title: '座位预约' },
        component: () => import('../views/ReservationManage.vue'),
      },
      {
        path: 'credit',
        name: 'credit',
        meta: { title: '信誉与申诉' },
        component: () => import('../views/CreditAppeal.vue'),
      },
      {
        path: 'teacher',
        name: 'teacher',
        meta: { title: '教师资料' },
        component: () => import('../views/TeacherInfo.vue'),
      },
      {
        path: 'templates',
        name: 'templates',
        meta: { title: '模板管理' },
        component: () => import('../views/TemplateManage.vue'),
      },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

// 路由守卫：没登录就跳登录页，已登录访问登录页就跳回消息中心
router.beforeEach((to) => {
  const token = localStorage.getItem('token')
  if (!to.meta.public && !token) {
    return { name: 'login' }
  }
  if (to.name === 'login' && token) {
    return { name: 'messages' }
  }
  return true
})

export default router
