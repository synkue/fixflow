<template>
  <div class="layout">
    <aside class="sidebar" :class="{ open: sidebarOpen }">
      <div class="brand">
        <div class="brand-logo">F</div>
        <div>
          <div class="brand-name">FixFlow</div>
          <div class="brand-sub">维修服务管理平台</div>
        </div>
      </div>
      <el-menu
        :default-active="activePath"
        router
        class="side-menu"
        background-color="transparent"
        text-color="#cbd5e1"
        active-text-color="#ffffff"
        :default-openeds="['/system', '/platform']"
        @select="sidebarOpen = false"
      >
        <template v-for="m in sidebarMenus" :key="m.path || m.id">
          <el-sub-menu v-if="m.children && m.children.length" :index="m.path">
            <template #title>
              <el-icon><component :is="m.icon || 'Menu'" /></el-icon>
              <span>{{ m.name }}</span>
            </template>
            <el-menu-item v-for="c in m.children" :key="c.path" :index="c.path">
              <el-icon><component :is="c.icon || 'Document'" /></el-icon>
              <span>{{ c.name }}</span>
            </el-menu-item>
          </el-sub-menu>
          <el-menu-item v-else :index="m.path">
            <el-icon><component :is="m.icon || 'Document'" /></el-icon>
            <span>{{ m.name }}</span>
          </el-menu-item>
        </template>
        <el-menu-item v-if="auth.isTechnician" index="/mobile">
          <el-icon><Cellphone /></el-icon>
          <span>技师工作台</span>
        </el-menu-item>
      </el-menu>
      <div class="sidebar-foot">
        <div class="tenant-badge">{{ auth.user?.tenantName || 'FixFlow' }}</div>
        <div class="plan-tag">{{ auth.user?.planName || '标准版' }}</div>
      </div>
    </aside>
    <div class="sidebar-mask" v-if="sidebarOpen" @click="sidebarOpen = false"></div>

    <div class="main-wrap">
      <header class="topbar">
        <div class="topbar-left">
          <button class="icon-btn menu-toggle" @click="sidebarOpen = !sidebarOpen">
            <el-icon :size="20"><Fold /></el-icon>
          </button>
          <div class="page-title">{{ pageTitle }}</div>
        </div>
        <div class="topbar-right">
          <a class="public-link" :href="publicLink" target="_blank">
            <el-icon><Link /></el-icon>
            <span>在线报修入口</span>
          </a>
          <el-tooltip content="通知消息" placement="bottom">
            <button class="icon-btn bell-btn" @click="goNotifications">
              <el-icon :size="19"><Bell /></el-icon>
              <span v-if="unread > 0" class="bell-dot">{{ unread > 99 ? '99+' : unread }}</span>
            </button>
          </el-tooltip>
          <el-dropdown trigger="click" @command="onCommand">
            <div class="user-chip">
              <span class="avatar-circle">{{ avatarText }}</span>
              <div class="user-meta">
                <div class="user-name">{{ auth.user?.nickname || auth.user?.username }}</div>
                <div class="user-role">{{ roleLabel }}</div>
              </div>
              <el-icon class="chev"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item disabled>
                  <div style="line-height: 1.5">
                    <div style="font-weight: 600; color: #0f172a">{{ auth.user?.username }}</div>
                    <div class="muted">{{ auth.user?.tenantName }}</div>
                  </div>
                </el-dropdown-item>
                <el-dropdown-item divided command="password">修改密码</el-dropdown-item>
                <el-dropdown-item v-if="auth.isTechnician" command="mobile">技师移动工作台</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>
      <main class="content">
        <router-view :key="$route.fullPath === '/work-order' || $route.fullPath === '/service' ? $route.fullPath : $route.name" />
      </main>
    </div>

    <el-dialog v-model="pwdVisible" title="修改密码" width="420px" destroy-on-close>
      <el-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-width="90px">
        <el-form-item label="原密码" prop="oldPassword">
          <el-input v-model="pwdForm.oldPassword" type="password" show-password placeholder="请输入原密码" />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="6-32 位新密码" />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirm">
          <el-input v-model="pwdForm.confirm" type="password" show-password placeholder="请再次输入新密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdVisible = false">取消</el-button>
        <el-button type="primary" :loading="pwdLoading" @click="submitPassword">确认修改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { http } from '@/api/request'
import type { MenuNode } from '@/types'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const sidebarOpen = ref(false)
const unread = ref(0)
let timer: number | undefined

const publicLink = computed(() => `/repair/${auth.user?.tenantCode || 'demo'}`)
const activePath = computed(() => route.path)
const pageTitle = computed(() => (route.meta.title as string) || 'FixFlow')

const sidebarMenus = computed<MenuNode[]>(() => {
  const list = auth.menus || []
  const filterTree = (nodes: MenuNode[]): MenuNode[] =>
    nodes
      .filter((n) => n.visible !== 0 && n.type !== 'BUTTON')
      .map((n) => ({ ...n, children: filterTree(n.children || []) }))
      .filter((n) => n.type !== 'DIR' || (n.children && n.children.length > 0))
  return filterTree(list)
})

const roleMap: Record<string, string> = {
  SUPER_ADMIN: '平台超级管理员',
  OPERATOR: '平台运营',
  BOSS: '企业负责人',
  ADMIN: '企业管理员',
  SUPERVISOR: '维修主管',
  DISPATCHER: '调度员',
  TECHNICIAN: '维修技师',
  WAREHOUSE: '仓库管理员',
  FINANCE: '财务人员',
  CUSTOMER_SERVICE: '客服人员',
  CUSTOMER: '客户'
}
const roleLabel = computed(() => {
  const role = (auth.user?.roles || [])[0]
  return role ? roleMap[role] || role : ''
})
const avatarText = computed(() => {
  const name = auth.user?.nickname || auth.user?.username || 'U'
  return name.slice(0, 1).toUpperCase()
})

async function loadUnread() {
  if (!auth.token) return
  try {
    const data = await http.get<{ count: number }>('/api/notifications/unread-count')
    unread.value = data.count || 0
  } catch {
    // ignore
  }
}

function goNotifications() {
  if (route.path !== '/notification') router.push('/notification')
}

const pwdVisible = ref(false)
const pwdLoading = ref(false)
const pwdFormRef = ref<FormInstance>()
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirm: '' })
const pwdRules: FormRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 32, message: '新密码长度须为 6-32 位', trigger: 'blur' }
  ],
  confirm: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (_r, val, cb) => {
        if (val !== pwdForm.newPassword) cb(new Error('两次输入的新密码不一致'))
        else cb()
      },
      trigger: 'blur'
    }
  ]
}

async function submitPassword() {
  await pwdFormRef.value?.validate()
  pwdLoading.value = true
  try {
    await http.put('/api/auth/password', { oldPassword: pwdForm.oldPassword, newPassword: pwdForm.newPassword })
    ElMessage.success('密码修改成功，请重新登录')
    pwdVisible.value = false
    await auth.logout()
    router.replace('/login')
  } finally {
    pwdLoading.value = false
  }
}

async function onCommand(cmd: string) {
  if (cmd === 'password') {
    pwdForm.oldPassword = ''
    pwdForm.newPassword = ''
    pwdForm.confirm = ''
    pwdVisible.value = true
  } else if (cmd === 'mobile') {
    router.push('/mobile')
  } else if (cmd === 'logout') {
    try {
      await ElMessageBox.confirm('确定要退出登录吗？', '提示', { type: 'warning' })
    } catch {
      return
    }
    await auth.logout()
    router.replace('/login')
  }
}

onMounted(() => {
  loadUnread()
  timer = window.setInterval(loadUnread, 30000)
})

onBeforeUnmount(() => {
  if (timer) window.clearInterval(timer)
})
</script>

<style scoped>
.layout {
  display: flex;
  min-height: 100vh;
  background: var(--ff-bg);
}

.sidebar {
  width: 232px;
  flex-shrink: 0;
  background: linear-gradient(180deg, #0f172a 0%, #111c36 60%, #0b1428 100%);
  color: #cbd5e1;
  display: flex;
  flex-direction: column;
  position: fixed;
  top: 0;
  bottom: 0;
  left: 0;
  z-index: 100;
  transition: transform 0.25s ease;
}

.brand {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 20px 18px 16px;
}

.brand-logo {
  width: 38px;
  height: 38px;
  border-radius: 11px;
  background: linear-gradient(135deg, #60a5fa, #2563eb);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  font-weight: 800;
  box-shadow: 0 6px 16px rgba(37, 99, 235, 0.45);
}

.brand-name {
  font-size: 18px;
  font-weight: 700;
  color: #fff;
  letter-spacing: 0.2px;
  line-height: 1.2;
}

.brand-sub {
  font-size: 11px;
  color: #94a3b8;
  margin-top: 3px;
}

.side-menu {
  flex: 1;
  overflow-y: auto;
  border-right: none;
  padding: 4px 8px;
}

.side-menu::-webkit-scrollbar-thumb {
  background: #334155;
}

.side-menu :deep(.el-menu-item),
.side-menu :deep(.el-sub-menu__title) {
  height: 44px;
  line-height: 44px;
  border-radius: 9px;
  margin: 2px 0;
  font-size: 13.5px;
}

.side-menu :deep(.el-menu-item:hover),
.side-menu :deep(.el-sub-menu__title:hover) {
  background: rgba(148, 163, 184, 0.12) !important;
}

.side-menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(90deg, #2563eb, #3b82f6) !important;
  color: #fff !important;
  box-shadow: 0 4px 12px rgba(37, 99, 235, 0.35);
}

.side-menu :deep(.el-menu) {
  background: transparent;
}

.sidebar-foot {
  padding: 14px 16px 18px;
  border-top: 1px solid rgba(148, 163, 184, 0.15);
}

.tenant-badge {
  font-size: 12px;
  color: #e2e8f0;
  line-height: 1.5;
  margin-bottom: 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.plan-tag {
  display: inline-block;
  font-size: 11px;
  padding: 2px 9px;
  border-radius: 999px;
  background: rgba(59, 130, 246, 0.22);
  color: #93c5fd;
}

.sidebar-mask {
  display: none;
}

.main-wrap {
  flex: 1;
  margin-left: 232px;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.topbar {
  height: 62px;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid #e7ecf5;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 22px;
  position: sticky;
  top: 0;
  z-index: 50;
}

.topbar-left {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.page-title {
  font-size: 16px;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 14px;
}

.icon-btn {
  border: none;
  background: transparent;
  width: 36px;
  height: 36px;
  border-radius: 10px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: #475569;
  position: relative;
}

.icon-btn:hover {
  background: #f1f5f9;
  color: #2563eb;
}

.menu-toggle {
  display: none;
}

.public-link {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 12.5px;
  color: #2563eb;
  padding: 6px 12px;
  border-radius: 999px;
  background: #eff6ff;
}

.public-link:hover {
  background: #dbeafe;
}

.bell-btn {
  margin-right: -4px;
}

.bell-dot {
  position: absolute;
  top: 2px;
  right: -2px;
  min-width: 17px;
  height: 17px;
  padding: 0 4px;
  border-radius: 999px;
  background: #ef4444;
  color: #fff;
  font-size: 10px;
  line-height: 17px;
  text-align: center;
  font-weight: 600;
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 4px 8px 4px 4px;
  border-radius: 12px;
  cursor: pointer;
  outline: none;
}

.user-chip:hover {
  background: #f1f5f9;
}

.user-meta {
  line-height: 1.25;
}

.user-name {
  font-size: 13px;
  font-weight: 600;
}

.user-role {
  font-size: 11px;
  color: #64748b;
  margin-top: 2px;
}

.chev {
  color: #94a3b8;
  font-size: 12px;
}

.content {
  flex: 1;
  min-width: 0;
}

@media (max-width: 992px) {
  .sidebar {
    transform: translateX(-100%);
  }
  .sidebar.open {
    transform: translateX(0);
    box-shadow: 0 0 40px rgba(0, 0, 0, 0.35);
  }
  .sidebar-mask {
    display: block;
    position: fixed;
    inset: 0;
    background: rgba(15, 23, 42, 0.45);
    z-index: 90;
  }
  .main-wrap {
    margin-left: 0;
  }
  .menu-toggle {
    display: inline-flex;
  }
  .public-link span {
    display: none;
  }
  .topbar {
    padding: 0 12px;
  }
  .topbar-right {
    gap: 6px;
  }
  .user-meta {
    display: none;
  }
}
</style>
