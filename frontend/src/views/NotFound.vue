<template>
  <div class="nf-wrap">
    <div class="nf-card">
      <div class="nf-code">{{ code }}</div>
      <h2>{{ title }}</h2>
      <p>{{ desc }}</p>
      <div class="nf-actions">
        <el-button type="primary" @click="goHome">返回首页</el-button>
        <el-button v-if="isForbidden" @click="goBack">返回上一页</el-button>
        <el-button v-if="isForbidden" @click="relogin">切换账号</el-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const isForbidden = computed(() => route.name === 'Forbidden')
const code = computed(() => (isForbidden.value ? '403' : '404'))
const title = computed(() => (isForbidden.value ? '无权访问该页面' : '页面不存在'))
const desc = computed(() =>
  isForbidden.value
    ? `当前账号（${auth.user?.nickname || auth.user?.username || '-'}）没有访问该功能的权限，请联系管理员分配角色权限。`
    : '您访问的地址不存在或已被移除，请检查链接是否正确。'
)

function goHome() {
  router.replace('/')
}
function goBack() {
  router.back()
}
async function relogin() {
  await auth.logout()
  router.replace('/login')
}
</script>

<style scoped>
.nf-wrap {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(160deg, #eef4ff 0%, #f8fafc 60%);
  padding: 20px;
}
.nf-card {
  background: #fff;
  border-radius: 20px;
  box-shadow: var(--ff-shadow);
  padding: 44px 40px;
  text-align: center;
  max-width: 460px;
  width: 100%;
}
.nf-code {
  font-size: 76px;
  font-weight: 800;
  letter-spacing: -0.04em;
  line-height: 1;
  background: linear-gradient(135deg, #60a5fa, #2563eb);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}
.nf-card h2 {
  margin: 14px 0 8px;
  font-size: 20px;
}
.nf-card p {
  color: var(--ff-muted);
  font-size: 13.5px;
  line-height: 1.7;
  margin: 0 0 22px;
}
.nf-actions {
  display: flex;
  gap: 10px;
  justify-content: center;
  flex-wrap: wrap;
}
</style>
