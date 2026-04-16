import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/',
    component: () => import('@/views/layout/index.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '首页', icon: 'HomeFilled' }
      },
      {
        path: 'organization-area',
        name: 'OrganizationArea',
        component: () => import('@/views/organization/area.vue'),
        meta: { title: '组织区域管理', icon: 'Share' }
      },
      {
        path: 'building',
        name: 'Building',
        component: () => import('@/views/building/index.vue'),
        meta: { title: '楼栋管理', icon: 'OfficeBuilding' }
      },
      {
        path: 'dormitory',
        name: 'Dormitory',
        component: () => import('@/views/dormitory/index.vue'),
        meta: { title: '寝室管理', icon: 'House' }
      },
      {
        path: 'allocation',
        name: 'Allocation',
        component: () => import('@/views/allocation/index.vue'),
        meta: { title: '住宿分配', icon: 'Connection' }
      },
      {
        path: 'pending-student',
        name: 'PendingStudent',
        component: () => import('@/views/allocation/pending.vue'),
        meta: { title: '待分配学生管理', icon: 'UserFilled' }
      },
      {
        path: 'student',
        name: 'Student',
        component: () => import('@/views/student/index.vue'),
        meta: { title: '学生信息管理', icon: 'User' }
      },
      {
        path: 'attendance-rule',
        name: 'AttendanceRule',
        component: () => import('@/views/attendance/rule.vue'),
        meta: { title: '考勤规则配置', icon: 'Setting' }
      },
      {
        path: 'attendance-point',
        name: 'AttendancePoint',
        component: () => import('@/views/attendance/point.vue'),
        meta: { title: '考勤点配置', icon: 'MapLocation' }
      },
      {
        path: 'attendance-record',
        name: 'AttendanceRecord',
        component: () => import('@/views/attendance/record.vue'),
        meta: { title: '考勤记录', icon: 'List' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  document.title = `${to.meta.title || ''} - 宿舍管理系统`
  const token = localStorage.getItem('token')
  if (to.path !== '/login' && !token) {
    next('/login')
  } else if (to.path === '/login' && token) {
    next('/')
  } else {
    next()
  }
})

export default router
