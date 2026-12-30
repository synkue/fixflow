<template>
  <div class="login-page">
    <div class="login-left">
      <div class="hero-top">
        <div class="hero-logo">F</div>
        <span class="hero-brand">FixFlow</span>
      </div>
      <div class="hero-body">
        <h1>让每一次维修服务<br />都清晰、准时、可追溯</h1>
        <p>面向维修服务企业的全流程数字化平台：从在线报修、智能派单、上门服务、配件库存到财务结算与售后回访。</p>
        <div class="feature-list">
          <div class="feature-item">
            <span class="fi-icon"><el-icon><Tickets /></el-icon></span>
            <div>
              <b>14 节点工单状态机</b>
              <span>受理、审核、派单、接单、签到、报价、复核、收款、完成闭环</span>
            </div>
          </div>
          <div class="feature-item">
            <span class="fi-icon"><el-icon><Guide /></el-icon></span>
            <div>
              <b>技能 + 区域 + 负载智能推荐</b>
              <span>综合评分辅助人工派单，移动端接单与签到</span>
            </div>
          </div>
          <div class="feature-item">
            <span class="fi-icon"><el-icon><Money /></el-icon></span>
            <div>
              <b>报价 · 收款 · 退款全链路</b>
              <span>版本化报价、部分收款、幂等防重与对账</span>
            </div>
          </div>
          <div class="feature-item">
            <span class="fi-icon"><el-icon><MagicStick /></el-icon></span>
            <div>
              <b>AI 维修助手与知识库</b>
              <span>未配置大模型时自动降级本地知识库检索，不伪造结果</span>
            </div>
          </div>
        </div>
      </div>
      <div class="hero-foot">企业级维修与售后服务 SaaS · 多租户隔离 · 细粒度权限</div>
    </div>

    <div class="login-right">
      <div class="login-box">
        <div class="mobile-brand">
          <div class="hero-logo">F</div>
          <span class="hero-brand">FixFlow</span>
        </div>
        <h2>登录工作台</h2>
        <p class="login-sub">使用企业编码与账号密码登录</p>

        <el-form ref="formRef" :model="form" :rules="rules" size="large" @keyup.enter="submit">
          <el-form-item prop="tenantCode">
            <el-input v-model="form.tenantCode" placeholder="企业编码（演示：demo / 平台：platform）" clearable>
              <template #prefix><el-icon><OfficeBuilding /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item prop="username">
            <el-input v-model="form.username" placeholder="用户名" clearable>
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item prop="password">
            <el-input v-model="form.password" type="password" show-password placeholder="密码" clearable>
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-button type="primary" class="login-btn" :loading="loading" @click="submit">登 录</el-button>
        </el-form>

        <div class="quick-accounts">
          <div class="quick-title">演示账号（点击快速填充，密码均为 123456）</div>
          <div class="quick-grid">
            <button v-for="acc in demoAccounts" :key="acc.label" class="quick-item" @click="fill(acc)">
              <span class="quick-name">{{ acc.label }}</span>
              <span class="quick-info">{{ acc.tenantCode }} / {{ acc.username }}</span>
            </button>
          </div>
        </div>

        <div class="login-links">
          <a href="/repair/demo" target="_blank" class="repair-link">
            <el-icon><Link /></el-icon> 客户在线报修入口
          </a>
          <span class="muted">无需登录即可提交报修并查询进度</span>
        </div>
      </div>
      <div class="copyright">© {{ year }} FixFlow · 维修服务管理平台</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()
const loading = ref(false)
const year = new Date().getFullYear()
const formRef = ref<FormInstance>()

const form = reactive({
  tenantCode: 'demo',
  username: 'admin',
  password: '123456'
})

const rules: FormRules = {
  tenantCode: [{ required: true, message: '请输入企业编码', trigger: 'blur' }],
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const demoAccounts = [
  { label: '企业管理员', tenantCode: 'demo', username: 'admin' },
  { label: '维修技师', tenantCode: 'demo', username: 'tech1' },
  { label: '调度员', tenantCode: 'demo', username: 'dispatcher' },
  { label: '财务人员', tenantCode: 'demo', username: 'finance' },
  { label: '仓库管理员', tenantCode: 'demo', username: 'warehouse' },
  { label: '普通客户', tenantCode: 'demo', username: 'customer1' },
  { label: '平台超级管理员', tenantCode: 'platform', username: 'superadmin' },
  { label: '平台运营', tenantCode: 'platform', username: 'operator' }
]

function fill(acc: { tenantCode: string; username: string }) {
  form.tenantCode = acc.tenantCode
  form.username = acc.username
  form.password = '123456'
}

async function submit() {
  await formRef.value?.validate()
  loading.value = true
  try {
    const result = await auth.login({ ...form })
    ElMessage.success(`欢迎回来，${result.user.nickname || result.user.username}`)
    const redirect = route.query.redirect as string
    if (redirect && redirect.startsWith('/')) {
      router.replace(redirect)
    } else if (auth.isTechnician) {
      router.replace('/mobile')
    } else if (auth.isCustomer) {
      router.replace('/work-order')
    } else {
      router.replace('/dashboard')
    }
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  background: #f8fafc;
}

.login-left {
  width: 46%;
  max-width: 620px;
  background: radial-gradient(circle at 15% 10%, #1e40af 0%, transparent 45%),
    radial-gradient(circle at 90% 85%, #0e7490 0%, transparent 50%),
    linear-gradient(150deg, #0b1428 0%, #101d3a 55%, #0d2a3f 100%);
  color: #e2e8f0;
  padding: 38px 48px;
  display: flex;
  flex-direction: column;
  position: relative;
  overflow: hidden;
}

.login-left::before {
  content: '';
  position: absolute;
  right: -120px;
  top: 80px;
  width: 360px;
  height: 360px;
  border-radius: 50%;
  border: 1px solid rgba(96, 165, 250, 0.18);
}

.login-left::after {
  content: '';
  position: absolute;
  right: -60px;
  top: 140px;
  width: 240px;
  height: 240px;
  border-radius: 50%;
  border: 1px solid rgba(96, 165, 250, 0.14);
}

.hero-top {
  display: flex;
  align-items: center;
  gap: 12px;
  position: relative;
  z-index: 1;
}

.hero-logo {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background: linear-gradient(135deg, #60a5fa, #2563eb);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
  font-size: 21px;
  color: #fff;
  box-shadow: 0 8px 20px rgba(37, 99, 235, 0.45);
}

.hero-brand {
  font-size: 22px;
  font-weight: 700;
  color: #fff;
  letter-spacing: 0.3px;
}

.hero-body {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  position: relative;
  z-index: 1;
  padding: 24px 0;
}

.hero-body h1 {
  font-size: 34px;
  line-height: 1.35;
  margin: 0 0 16px;
  letter-spacing: -0.02em;
  color: #fff;
}

.hero-body > p {
  color: #94a3b8;
  font-size: 14px;
  line-height: 1.8;
  margin: 0 0 30px;
  max-width: 460px;
}

.feature-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.feature-item {
  display: flex;
  gap: 13px;
  align-items: flex-start;
}

.fi-icon {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  background: rgba(96, 165, 250, 0.14);
  border: 1px solid rgba(96, 165, 250, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #93c5fd;
  font-size: 18px;
  flex-shrink: 0;
  margin-top: 2px;
}

.feature-item b {
  display: block;
  font-size: 14px;
  color: #f1f5f9;
  margin-bottom: 3px;
}

.feature-item span:not(.fi-icon) {
  font-size: 12.5px;
  color: #94a3b8;
  line-height: 1.6;
}

.hero-foot {
  font-size: 12px;
  color: #64748b;
  position: relative;
  z-index: 1;
}

.login-right {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 28px 22px;
}

.login-box {
  width: 100%;
  max-width: 410px;
}

.mobile-brand {
  display: none;
  align-items: center;
  gap: 10px;
  margin-bottom: 22px;
}

.mobile-brand .hero-brand {
  color: #0f172a;
}

.login-box h2 {
  font-size: 26px;
  margin: 0 0 6px;
  letter-spacing: -0.02em;
}

.login-sub {
  color: #64748b;
  font-size: 13.5px;
  margin: 0 0 24px;
}

.login-btn {
  width: 100%;
  height: 44px;
  font-weight: 600;
  border-radius: 10px;
  letter-spacing: 4px;
}

.quick-accounts {
  margin-top: 24px;
  padding: 14px;
  border-radius: 12px;
  background: #f1f5f9;
}

.quick-title {
  font-size: 12px;
  color: #64748b;
  margin-bottom: 10px;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}

.quick-item {
  border: 1px solid #e2e8f0;
  background: #fff;
  border-radius: 9px;
  padding: 8px 10px;
  text-align: left;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 3px;
  transition: all 0.15s;
}

.quick-item:hover {
  border-color: #93c5fd;
  background: #eff6ff;
}

.quick-name {
  font-size: 12.5px;
  font-weight: 600;
  color: #1e293b;
}

.quick-info {
  font-size: 11px;
  color: #64748b;
  font-family: Consolas, monospace;
}

.login-links {
  margin-top: 20px;
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.repair-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  font-weight: 500;
}

.copyright {
  margin-top: 28px;
  font-size: 12px;
  color: #94a3b8;
}

@media (max-width: 992px) {
  .login-left {
    display: none;
  }
  .mobile-brand {
    display: flex;
  }
  .login-right {
    background: radial-gradient(circle at 50% 0%, #dbeafe 0%, transparent 55%), #f8fafc;
    justify-content: flex-start;
    padding-top: 9vh;
  }
}
</style>
