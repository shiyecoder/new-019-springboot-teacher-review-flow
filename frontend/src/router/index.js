import { createRouter, createWebHashHistory } from 'vue-router'
import { getToken, role, roleHome } from '../store/user'

// 路由表：后台端与教师门户共用一张表，靠 meta.roles 控制可访问角色
// 侧边栏菜单不读这张表，而是读后端 /api/auth/menus（菜单由库驱动）
const routes = [
  { path: '/login', component: () => import('../views/Login.vue') },
  {
    path: '/',
    component: () => import('../layout/AdminLayout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', component: () => import('../views/Dashboard.vue'), meta: { roles: ['admin', 'hr', 'college'], title: '评审工作台' } },
      { path: 'review-notices', component: () => import('../views/ReviewNotices.vue'), meta: { roles: ['admin', 'hr'], title: '评审通知' } },
      { path: 'audit/college', component: () => import('../views/AuditCollege.vue'), meta: { roles: ['admin', 'college'], title: '学院初审' } },
      { path: 'audit/hr', component: () => import('../views/AuditHr.vue'), meta: { roles: ['admin', 'hr'], title: '人事复审' } },
      { path: 'experts', component: () => import('../views/Experts.vue'), meta: { roles: ['admin', 'hr'], title: '专家库' } },
      { path: 'expert-draw', component: () => import('../views/ExpertDraw.vue'), meta: { roles: ['admin', 'hr'], title: '专家抽取' } },
      { path: 'review-result', component: () => import('../views/ReviewResult.vue'), meta: { roles: ['admin', 'hr', 'expert'], title: '结果汇总' } },
      { path: 'my-tasks', component: () => import('../views/MyTasks.vue'), meta: { roles: ['admin', 'expert'], title: '我的评审' } },
      { path: 'my-tasks/:id', component: () => import('../views/TaskScore.vue'), meta: { roles: ['admin', 'expert'], title: '盲审打分' } },
      { path: 'system/users', component: () => import('../views/system/Users.vue'), meta: { roles: ['admin'], title: '用户管理' } },
      { path: 'system/roles', component: () => import('../views/system/Roles.vue'), meta: { roles: ['admin'], title: '角色管理' } },
      { path: 'system/menus', component: () => import('../views/system/Menus.vue'), meta: { roles: ['admin'], title: '菜单管理' } },
      { path: 'system/colleges', component: () => import('../views/system/Colleges.vue'), meta: { roles: ['admin'], title: '学院管理' } },
      { path: 'system/notices', component: () => import('../views/system/Notices.vue'), meta: { roles: ['admin', 'hr'], title: '公告管理' } },
      { path: 'system/logs', component: () => import('../views/system/OpLogs.vue'), meta: { roles: ['admin'], title: '操作日志' } },
      { path: 'profile', component: () => import('../views/Profile.vue'), meta: { title: '个人信息' } }
    ]
  },
  {
    path: '/portal',
    component: () => import('../layout/PortalLayout.vue'),
    redirect: '/portal/home',
    children: [
      { path: 'home', component: () => import('../views/portal/Home.vue'), meta: { roles: ['teacher'], title: '首页' } },
      { path: 'applications', component: () => import('../views/portal/Applications.vue'), meta: { roles: ['teacher'], title: '我的申报' } },
      { path: 'apply', component: () => import('../views/portal/Apply.vue'), meta: { roles: ['teacher'], title: '在线填报' } },
      { path: 'result', component: () => import('../views/portal/Result.vue'), meta: { roles: ['teacher'], title: '评审结果' } },
      { path: 'notices', component: () => import('../views/portal/Notices.vue'), meta: { roles: ['teacher'], title: '通知公告' } },
      { path: 'profile', component: () => import('../views/Profile.vue'), meta: { title: '个人信息' } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({ history: createWebHashHistory(), routes })

// 路由守卫：未登录去登录页；角色不符回到各自首页
router.beforeEach((to) => {
  if (to.path === '/login') {
    return true
  }
  if (!getToken()) {
    return '/login'
  }
  const need = to.meta?.roles
  const current = role()
  if (need && current && !need.includes(current)) {
    return roleHome(current)
  }
  return true
})

export default router
