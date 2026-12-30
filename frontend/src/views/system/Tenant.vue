<template>
  <div class="page" v-loading="loading">
    <PageHeader title="企业设置" subtitle="企业基本信息、套餐额度与数据导出">
      <template #actions>
        <el-button :loading="exporting" @click="doExport">
          <el-icon><Download /></el-icon><span>导出企业数据（ZIP）</span>
        </el-button>
      </template>
    </PageHeader>

    <div class="stat-grid">
      <div class="stat-card">
        <div class="stat-icon"><el-icon><OfficeBuilding /></el-icon></div>
        <div>
          <div class="stat-value">{{ info.tenant?.name || '-' }}</div>
          <div class="stat-label">企业编码：{{ info.tenant?.code || '-' }}</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon purple"><el-icon><PriceTag /></el-icon></div>
        <div>
          <div class="stat-value">{{ info.plan?.name || '未订阅' }}</div>
          <div class="stat-label">当前套餐</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon orange"><el-icon><Calendar /></el-icon></div>
        <div>
          <div class="stat-value">{{ info.daysLeft !== undefined && info.daysLeft !== null ? info.daysLeft + ' 天' : '-' }}</div>
          <div class="stat-label">套餐剩余天数</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon green"><el-icon><User /></el-icon></div>
        <div>
          <div class="stat-value">{{ info.userCount ?? 0 }} / {{ info.userLimit ?? '-' }}</div>
          <div class="stat-label">用户数 / 上限</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon cyan"><el-icon><Tickets /></el-icon></div>
        <div>
          <div class="stat-value">{{ info.orderCount ?? 0 }}</div>
          <div class="stat-label">工单总数</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon"><el-icon><UserFilled /></el-icon></div>
        <div>
          <div class="stat-value">{{ info.customerCount ?? 0 }}</div>
          <div class="stat-label">客户总数</div>
        </div>
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <div class="section-title" style="margin-top: 0">套餐功能</div>
        <div v-if="(info.features || []).length" class="feature-list">
          <span v-for="f in info.features" :key="f" class="pill" :class="f === 'all' ? 'purple' : 'green'">{{ featureLabel(f) }}</span>
        </div>
        <div v-else class="muted">当前套餐暂无功能配置</div>
        <div v-if="info.plan" class="info-grid" style="margin-top: 14px">
          <div class="info-item"><span class="info-label">套餐编码</span><span>{{ info.plan.code }}</span></div>
          <div class="info-item"><span class="info-label">套餐价格</span><span>{{ formatMoney(info.plan.price) }} / {{ info.plan.periodUnit === 'YEAR' ? '年' : '月' }}</span></div>
          <div class="info-item"><span class="info-label">存储上限</span><span>{{ info.plan.storageLimitMb ? info.plan.storageLimitMb + ' MB' : (info.tenant?.storageLimitMb || '-') + ' MB' }}</span></div>
          <div class="info-item"><span class="info-label">到期时间</span><span>{{ formatDate(info.tenant?.planExpiresAt) }}</span></div>
          <div class="info-item" style="grid-column: 1 / -1"><span class="info-label">套餐说明</span><span>{{ info.plan.description || '-' }}</span></div>
        </div>
      </div>

      <div class="card">
        <div class="section-title" style="margin-top: 0">企业信息</div>
        <el-form v-if="auth.hasPerm('sys:tenant:manage')" label-width="90px">
          <el-form-item label="企业名称" required>
            <el-input v-model="form.name" placeholder="企业名称" />
          </el-form-item>
          <div class="grid-2">
            <el-form-item label="联系人">
              <el-input v-model="form.contactName" placeholder="联系人" />
            </el-form-item>
            <el-form-item label="联系电话">
              <el-input v-model="form.contactPhone" placeholder="联系电话" />
            </el-form-item>
          </div>
          <el-form-item label="Logo 地址">
            <el-input v-model="form.logo" placeholder="图片 URL（可选）" />
          </el-form-item>
          <el-form-item label="企业地址">
            <el-input v-model="form.address" placeholder="企业地址" />
          </el-form-item>
          <el-form-item label="备注">
            <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="备注" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="saving" @click="save">保存企业信息</el-button>
          </el-form-item>
        </el-form>
        <div v-else class="info-grid">
          <div class="info-item"><span class="info-label">联系人</span><span>{{ info.tenant?.contactName || '-' }}</span></div>
          <div class="info-item"><span class="info-label">联系电话</span><span>{{ info.tenant?.contactPhone || '-' }}</span></div>
          <div class="info-item" style="grid-column: 1 / -1"><span class="info-label">地址</span><span>{{ info.tenant?.address || '-' }}</span></div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import { http, saveBlob } from '@/api/request'
import { useAuthStore } from '@/stores/auth'
import { formatDate, formatMoney } from '@/utils/format'

const auth = useAuthStore()
const loading = ref(false)
const saving = ref(false)
const exporting = ref(false)
const info = reactive<Record<string, any>>({})
const form = reactive({ name: '', logo: '', contactName: '', contactPhone: '', address: '', remark: '' })

const featureMap: Record<string, string> = {
  all: '全部功能',
  dashboard: '经营看板',
  customer: '客户管理',
  device: '设备资产',
  work_order: '工单管理',
  dispatch: '派单调度',
  schedule: '排班管理',
  service: '上门服务',
  inventory: '配件库存',
  finance: '财务结算',
  contract: '合同保修',
  aftersale: '售后评价',
  analysis: '经营分析',
  notification: '通知消息',
  ai: 'AI 维修中心',
  multi_dept: '多部门数据权限',
  custom_flow: '自定义流程',
  multi_warehouse: '多仓库',
  export: '数据导出',
  report: '经营分析',
  online_pay: '在线支付'
}
function featureLabel(f: string) {
  return featureMap[f] || f
}

async function load() {
  loading.value = true
  try {
    const data = await http.get('/api/tenant')
    Object.keys(info).forEach((k) => delete info[k])
    Object.assign(info, data || {})
    const t = data?.tenant || {}
    Object.assign(form, {
      name: t.name || '',
      logo: t.logo || '',
      contactName: t.contactName || '',
      contactPhone: t.contactPhone || '',
      address: t.address || '',
      remark: t.remark || ''
    })
  } finally {
    loading.value = false
  }
}
async function save() {
  if (!form.name.trim()) {
    ElMessage.warning('请填写企业名称')
    return
  }
  saving.value = true
  try {
    await http.put('/api/tenant', {
      name: form.name.trim(),
      logo: form.logo || null,
      contactName: form.contactName || null,
      contactPhone: form.contactPhone || null,
      address: form.address || null,
      remark: form.remark || null
    })
    ElMessage.success('企业信息已保存')
    await load()
    auth.fetchMe().catch(() => undefined)
  } finally {
    saving.value = false
  }
}
async function doExport() {
  exporting.value = true
  try {
    const blob = await http.download('/api/tenant/export')
    const name = `fixflow-tenant-data-${new Date().toISOString().slice(0, 10)}.zip`
    saveBlob(blob, name)
    ElMessage.success('企业数据已导出')
  } finally {
    exporting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.feature-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
</style>
