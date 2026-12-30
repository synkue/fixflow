import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录', public: true }
  },
  {
    path: '/repair/:tenantCode',
    name: 'PublicRepair',
    component: () => import('@/views/PublicRepair.vue'),
    meta: { title: '在线报修', public: true }
  },
  {
    path: '/',
    component: () => import('@/layouts/Layout.vue'),
    children: [
      { path: 'dashboard', name: 'Dashboard', component: () => import('@/views/Dashboard.vue'), meta: { title: '经营看板', perm: 'dashboard:view' } },
      { path: 'customer', name: 'Customer', component: () => import('@/views/Customer.vue'), meta: { title: '客户管理', perm: 'cus:customer:list' } },
      { path: 'device', name: 'Device', component: () => import('@/views/Device.vue'), meta: { title: '设备资产', perm: 'ast:device:list' } },
      { path: 'work-order', name: 'WorkOrder', component: () => import('@/views/WorkOrder.vue'), meta: { title: '工单管理', perm: 'wko:order:list' } },
      { path: 'dispatch', name: 'Dispatch', component: () => import('@/views/Dispatch.vue'), meta: { title: '派单调度', perm: 'dsp:dispatch:view' } },
      { path: 'service', name: 'Service', component: () => import('@/views/Service.vue'), meta: { title: '上门服务', perm: 'srv:record:list' } },
      { path: 'inventory', name: 'Inventory', component: () => import('@/views/Inventory.vue'), meta: { title: '配件库存', perm: 'inv:stock:list' } },
      { path: 'finance', name: 'Finance', component: () => import('@/views/Finance.vue'), meta: { title: '财务结算', perm: 'fin:quote:list' } },
      { path: 'contract', name: 'Contract', component: () => import('@/views/Contract.vue'), meta: { title: '合同保修', perm: 'ctr:contract:list' } },
      { path: 'aftersale', name: 'AfterSale', component: () => import('@/views/AfterSale.vue'), meta: { title: '售后评价', perm: 'aft:review:list' } },
      { path: 'ai', name: 'Ai', component: () => import('@/views/Ai.vue'), meta: { title: 'AI 维修中心', perm: 'knw:article:list' } },
      { path: 'analysis', name: 'Analysis', component: () => import('@/views/Analysis.vue'), meta: { title: '经营分析', perm: 'rpt:analysis:view' } },
      { path: 'notification', name: 'Notification', component: () => import('@/views/Notification.vue'), meta: { title: '通知消息', perm: 'ntf:message:list' } },
      { path: 'mobile', name: 'Mobile', component: () => import('@/views/Mobile.vue'), meta: { title: '技师工作台', perm: 'wko:order:list' } },

      { path: 'system/user', name: 'SystemUser', component: () => import('@/views/system/User.vue'), meta: { title: '用户管理', perm: 'sys:user:list' } },
      { path: 'system/role', name: 'SystemRole', component: () => import('@/views/system/Role.vue'), meta: { title: '角色管理', perm: 'sys:role:list' } },
      { path: 'system/menu', name: 'SystemMenu', component: () => import('@/views/system/Menu.vue'), meta: { title: '菜单管理', perm: 'sys:menu:list' } },
      { path: 'system/dept', name: 'SystemDept', component: () => import('@/views/system/Dept.vue'), meta: { title: '部门管理', perm: 'sys:dept:list' } },
      { path: 'system/dict', name: 'SystemDict', component: () => import('@/views/system/Dict.vue'), meta: { title: '字典管理', perm: 'sys:dict:list' } },
      { path: 'system/operation-log', name: 'SystemOperationLog', component: () => import('@/views/system/OperationLog.vue'), meta: { title: '操作日志', perm: 'sys:log:list' } },
      { path: 'system/login-log', name: 'SystemLoginLog', component: () => import('@/views/system/LoginLog.vue'), meta: { title: '登录日志', perm: 'sys:log:list' } },
      { path: 'system/tenant', name: 'SystemTenant', component: () => import('@/views/system/Tenant.vue'), meta: { title: '企业设置', perm: 'sys:tenant:manage' } },

      { path: 'platform/tenant', name: 'PlatformTenant', component: () => import('@/views/platform/Tenant.vue'), meta: { title: '租户管理', perm: 'platform:tenant:manage' } },
      { path: 'platform/plan', name: 'PlatformPlan', component: () => import('@/views/platform/Plan.vue'), meta: { title: '套餐管理', perm: 'platform:plan:manage' } },
      { path: 'platform/order', name: 'PlatformOrder', component: () => import('@/views/platform/Order.vue'), meta: { title: '平台订单', perm: 'platform:order:manage' } },

      { path: '403', name: 'Forbidden', component: () => import('@/views/NotFound.vue'), meta: { title: '无权访问', forbidden: true } }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/NotFound.vue'),
    meta: { title: '页面不存在', public: true }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

function homePath(roles: string[], perms: string[], platform: boolean): string {
  if (platform) return perms.includes('platform:tenant:manage') ? '/platform/tenant' : '/403'
  const isTech = roles.includes('TECHNICIAN') && !roles.some((r) => ['ADMIN', 'BOSS', 'SUPERVISOR', 'DISPATCHER'].includes(r))
  if (isTech && perms.includes('wko:order:list')) return '/mobile'
  if (perms.includes('dashboard:view')) return '/dashboard'
  if (perms.includes('wko:order:list')) return '/work-order'
  if (perms.includes('cus:customer:list')) return '/customer'
  return '/403'
}

router.beforeEach(async (to) => {
  const auth = useAuthStore()
  if (to.meta.title) document.title = `${to.meta.title} - FixFlow`

  if (to.meta.public) {
    if (to.path === '/login' && auth.isLogin) {
      const user = auth.user
      if (user) return homePath(user.roles || [], user.perms || [], auth.isPlatform)
    }
    return true
  }

  if (!auth.isLogin) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  if (!auth.user) {
    try {
      await auth.fetchMe()
    } catch {
      auth.clear()
      return { path: '/login', query: { redirect: to.fullPath } }
    }
  }

  if (to.path === '/') {
    const user = auth.user!
    return homePath(user.roles || [], user.perms || [], auth.isPlatform)
  }

  const perm = to.meta.perm as string | undefined
  if (perm && !auth.hasPerm(perm)) {
    return { path: '/403', query: { from: to.path } }
  }
  return true
})

export default router
