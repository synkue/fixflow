<template>
  <div class="page">
    <PageHeader title="租户管理" subtitle="平台租户审核、状态管理、套餐续费与详情">
      <template #actions>
        <el-button @click="loadAll">刷新</el-button>
        <el-button type="primary" @click="openCreate">
          <el-icon><Plus /></el-icon><span>新增租户</span>
        </el-button>
      </template>
    </PageHeader>

    <div class="stat-grid">
      <div class="stat-card">
        <div class="stat-icon"><el-icon><OfficeBuilding /></el-icon></div>
        <div>
          <div class="stat-value">{{ stats.tenantTotal ?? 0 }}</div>
          <div class="stat-label">租户总数</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon green"><el-icon><CircleCheck /></el-icon></div>
        <div>
          <div class="stat-value">{{ stats.activeTenants ?? 0 }}</div>
          <div class="stat-label">正常运营</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon orange"><el-icon><Clock /></el-icon></div>
        <div>
          <div class="stat-value">{{ stats.pendingTenants ?? 0 }}</div>
          <div class="stat-label">待审核</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon red"><el-icon><CircleClose /></el-icon></div>
        <div>
          <div class="stat-value">{{ stats.disabledTenants ?? 0 }}</div>
          <div class="stat-label">已禁用</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon purple"><el-icon><Money /></el-icon></div>
        <div>
          <div class="stat-value">{{ formatMoney(stats.paidAmount) }}</div>
          <div class="stat-label">平台已收款（{{ stats.paidOrderCount ?? 0 }} 笔）</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon cyan"><el-icon><TrendCharts /></el-icon></div>
        <div>
          <div class="stat-value">{{ stats.newTenantsThisMonth ?? 0 }}</div>
          <div class="stat-label">本月新增租户</div>
        </div>
      </div>
    </div>

    <div class="card">
      <div class="filter-bar">
        <el-input v-model="query.keyword" placeholder="企业名称/编码/联系人" clearable @keyup.enter="search" />
        <el-select v-model="query.status" placeholder="租户状态" clearable @change="search" style="width: 140px">
          <el-option v-for="(s, key) in TENANT_STATUS_MAP" :key="key" :label="s.label" :value="key" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="rows" stripe empty-text="暂无租户">
        <el-table-column prop="name" label="企业名称" min-width="150" show-overflow-tooltip />
        <el-table-column prop="code" label="企业编码" width="110">
          <template #default="{ row }"><span class="mono">{{ row.code }}</span></template>
        </el-table-column>
        <el-table-column label="联系人" width="130">
          <template #default="{ row }">
            <div>{{ row.contactName || '-' }}</div>
            <div class="muted">{{ row.contactPhone || '' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="(TENANT_STATUS_MAP[row.status]?.type as any) || 'info'">{{ TENANT_STATUS_MAP[row.status]?.label || row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="套餐" width="110">
          <template #default="{ row }">{{ row.planName || '-' }}</template>
        </el-table-column>
        <el-table-column label="到期时间" width="130">
          <template #default="{ row }">{{ formatDateTime(row.planExpiresAt || row.trialEndsAt) }}</template>
        </el-table-column>
        <el-table-column label="用户 / 上限" width="100">
          <template #default="{ row }">{{ row.userCount ?? 0 }} / {{ row.userLimit ?? '-' }}</template>
        </el-table-column>
        <el-table-column label="创建时间" width="140">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="290" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'PENDING'" link type="success" @click="approve(row)">通过</el-button>
            <el-button v-if="row.status === 'PENDING'" link type="danger" @click="reject(row)">驳回</el-button>
            <el-button v-if="row.status === 'ACTIVE'" link type="warning" @click="toggleStatus(row, 'DISABLED')">禁用</el-button>
            <el-button v-if="row.status === 'DISABLED'" link type="success" @click="toggleStatus(row, 'ACTIVE')">启用</el-button>
            <el-button v-if="['ACTIVE', 'DISABLED'].includes(row.status)" link type="primary" @click="openRenew(row)">续费</el-button>
            <el-button v-if="['ACTIVE', 'DISABLED'].includes(row.status)" link type="danger" @click="cancelTenant(row)">注销</el-button>
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-bar">
        <el-pagination
          v-model:current-page="query.current"
          v-model:page-size="query.size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @current-change="load"
          @size-change="onSizeChange"
        />
      </div>
    </div>

    <!-- 新增租户 -->
    <el-dialog v-model="createVisible" title="新增租户" width="640px" top="5vh" destroy-on-close>
      <el-form label-width="96px">
        <div class="grid-2">
          <el-form-item label="企业名称" required>
            <el-input v-model="createForm.name" placeholder="企业名称" />
          </el-form-item>
          <el-form-item label="企业编码" required>
            <el-input v-model="createForm.code" placeholder="3-32 位小写字母/数字/短横线" />
          </el-form-item>
          <el-form-item label="联系人">
            <el-input v-model="createForm.contactName" placeholder="联系人" />
          </el-form-item>
          <el-form-item label="联系电话">
            <el-input v-model="createForm.contactPhone" placeholder="联系电话" />
          </el-form-item>
          <el-form-item label="套餐">
            <el-select v-model="createForm.planId" clearable placeholder="选择套餐" style="width: 100%">
              <el-option v-for="p in plans" :key="p.id" :label="`${p.name}（${formatMoney(p.price)}）`" :value="p.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="试用天数">
            <el-input-number v-model="createForm.trialDays" :min="0" :max="365" style="width: 100%" />
          </el-form-item>
          <el-form-item label="管理员账号" required>
            <el-input v-model="createForm.adminUsername" placeholder="租户管理员用户名" />
          </el-form-item>
          <el-form-item label="管理员密码">
            <el-input v-model="createForm.adminPassword" type="password" show-password placeholder="默认 123456" />
          </el-form-item>
        </div>
        <el-form-item label="企业地址">
          <el-input v-model="createForm.address" placeholder="企业地址" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="createForm.remark" type="textarea" :rows="2" placeholder="备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitCreate">创建租户</el-button>
      </template>
    </el-dialog>

    <!-- 续费 -->
    <el-dialog v-model="renewVisible" :title="`租户续费 - ${renewTenantName}`" width="520px" destroy-on-close>
      <el-form label-width="96px">
        <el-form-item label="续费套餐" required>
          <el-select v-model="renewForm.planId" placeholder="选择套餐" style="width: 100%">
            <el-option v-for="p in plans" :key="p.id" :label="`${p.name}（${formatMoney(p.price)} / ${p.periodUnit === 'YEAR' ? '年' : '月'}）`" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="订阅月数" required>
          <el-input-number v-model="renewForm.periodMonths" :min="1" :max="60" style="width: 100%" />
        </el-form-item>
        <el-form-item label="预计金额">
          <span class="money">{{ formatMoney(renewAmount) }}</span>
          <span class="muted" style="margin-left: 8px">（按所选套餐价格 × 月数估算，以生成订单为准）</span>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="renewForm.remark" placeholder="备注" />
        </el-form-item>
        <el-form-item label="幂等键">
          <el-input v-model="renewForm.idempotencyKey" readonly>
            <template #append><el-button @click="renewForm.idempotencyKey = genKey('renew')">重新生成</el-button></template>
          </el-input>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="renewVisible = false">取消</el-button>
        <el-button type="primary" :loading="renewSaving" @click="submitRenew">生成续费订单</el-button>
      </template>
    </el-dialog>

    <!-- 租户详情 -->
    <el-drawer v-model="detailVisible" :title="`租户详情 - ${detail.tenant?.name || ''}`" size="760px" destroy-on-close>
      <div v-loading="detailLoading">
        <template v-if="detail.tenant">
          <el-tabs v-model="detailTab">
            <el-tab-pane label="企业信息" name="info">
              <div class="info-grid">
                <div class="info-item"><span class="info-label">企业名称</span><span>{{ detail.tenant.name }}</span></div>
                <div class="info-item"><span class="info-label">企业编码</span><span class="mono">{{ detail.tenant.code }}</span></div>
                <div class="info-item"><span class="info-label">状态</span><span>{{ TENANT_STATUS_MAP[detail.tenant.status]?.label || detail.tenant.status }}</span></div>
                <div class="info-item"><span class="info-label">联系人</span><span>{{ detail.tenant.contactName || '-' }}</span></div>
                <div class="info-item"><span class="info-label">联系电话</span><span>{{ detail.tenant.contactPhone || '-' }}</span></div>
                <div class="info-item"><span class="info-label">用户数</span><span>{{ detail.userCount ?? 0 }} / {{ detail.tenant.userLimit ?? '-' }}</span></div>
                <div class="info-item"><span class="info-label">套餐</span><span>{{ detail.plan?.name || '-' }}</span></div>
                <div class="info-item"><span class="info-label">到期时间</span><span>{{ formatDateTime(detail.tenant.planExpiresAt) }}</span></div>
                <div class="info-item"><span class="info-label">试用截止</span><span>{{ formatDateTime(detail.tenant.trialEndsAt) }}</span></div>
                <div class="info-item"><span class="info-label">存储上限</span><span>{{ detail.tenant.storageLimitMb || '-' }} MB</span></div>
                <div class="info-item" style="grid-column: 1 / -1"><span class="info-label">地址</span><span>{{ detail.tenant.address || '-' }}</span></div>
                <div class="info-item" style="grid-column: 1 / -1"><span class="info-label">备注</span><span>{{ detail.tenant.remark || '-' }}</span></div>
              </div>
              <div class="section-title" v-if="detail.plan">当前套餐</div>
              <div v-if="detail.plan" class="info-grid">
                <div class="info-item"><span class="info-label">套餐名称</span><span>{{ detail.plan.name }}（{{ detail.plan.code }}）</span></div>
                <div class="info-item"><span class="info-label">价格</span><span>{{ formatMoney(detail.plan.price) }} / {{ detail.plan.periodUnit === 'YEAR' ? '年' : '月' }}</span></div>
                <div class="info-item"><span class="info-label">用户上限</span><span>{{ detail.plan.userLimit }}</span></div>
                <div class="info-item"><span class="info-label">存储上限</span><span>{{ detail.plan.storageLimitMb }} MB</span></div>
                <div class="info-item" style="grid-column: 1 / -1"><span class="info-label">包含功能</span><span>{{ detail.plan.features || '-' }}</span></div>
              </div>
            </el-tab-pane>
            <el-tab-pane :label="`订阅记录（${detail.subscriptions?.length || 0}）`" name="subs">
              <el-table :data="detail.subscriptions || []" size="small" empty-text="暂无订阅记录">
                <el-table-column prop="orderNo" label="订单号" width="160" />
                <el-table-column prop="periodMonths" label="月数" width="70" />
                <el-table-column label="金额" width="100">
                  <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
                </el-table-column>
                <el-table-column label="订阅区间" width="190">
                  <template #default="{ row }">{{ formatDate(row.startAt) }} ~ {{ formatDate(row.endAt) }}</template>
                </el-table-column>
                <el-table-column prop="status" label="状态" width="90" />
                <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
              </el-table>
            </el-tab-pane>
            <el-tab-pane :label="`订单记录（${detail.orders?.length || 0}）`" name="orders">
              <el-table :data="detail.orders || []" size="small" empty-text="暂无订单">
                <el-table-column prop="orderNo" label="订单号" width="160" />
                <el-table-column prop="periodMonths" label="月数" width="70" />
                <el-table-column label="金额" width="100">
                  <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
                </el-table-column>
                <el-table-column label="状态" width="90">
                  <template #default="{ row }">
                    <span class="pill" :class="row.status === 'PAID' ? 'green' : 'orange'">{{ row.status === 'PAID' ? '已收款' : '待收款' }}</span>
                  </template>
                </el-table-column>
                <el-table-column prop="paymentChannel" label="渠道" width="90" />
                <el-table-column label="支付时间" width="145">
                  <template #default="{ row }">{{ formatDateTime(row.paidAt) }}</template>
                </el-table-column>
                <el-table-column label="创建时间" width="145">
                  <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
                </el-table-column>
              </el-table>
            </el-tab-pane>
          </el-tabs>
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import { http } from '@/api/request'
import { usePaged } from '@/composables/usePaged'
import { formatDate, formatDateTime, formatMoney, genKey } from '@/utils/format'
import { TENANT_STATUS_MAP } from '@/utils/constants'

const router = useRouter()
const stats = reactive<Record<string, any>>({})
const plans = ref<any[]>([])

const { query, rows, total, loading, load, search, reset, onSizeChange } = usePaged<any>((params) => http.get('/api/platform/tenants', params))

async function loadStats() {
  try {
    const s = await http.get('/api/platform/stats')
    Object.keys(stats).forEach((k) => delete stats[k])
    Object.assign(stats, s || {})
  } catch {
    // ignore
  }
}
async function loadPlans() {
  try {
    plans.value = (await http.get('/api/platform/plans')) || []
  } catch {
    plans.value = []
  }
}
async function loadAll() {
  await Promise.all([load(), loadStats(), loadPlans()])
}

// ---------- 新增 ----------
const createVisible = ref(false)
const saving = ref(false)
const createForm = reactive({
  name: '',
  code: '',
  contactName: '',
  contactPhone: '',
  address: '',
  planId: null as number | null,
  trialDays: 30,
  adminUsername: 'admin',
  adminPassword: '',
  remark: ''
})
function openCreate() {
  Object.assign(createForm, {
    name: '',
    code: '',
    contactName: '',
    contactPhone: '',
    address: '',
    planId: plans.value[0]?.id ?? null,
    trialDays: 30,
    adminUsername: 'admin',
    adminPassword: '',
    remark: ''
  })
  createVisible.value = true
}
async function submitCreate() {
  if (!createForm.name.trim() || !createForm.code.trim() || !createForm.adminUsername.trim()) {
    ElMessage.warning('请填写企业名称、企业编码和管理员账号')
    return
  }
  saving.value = true
  try {
    await http.post('/api/platform/tenants', {
      name: createForm.name.trim(),
      code: createForm.code.trim(),
      contactName: createForm.contactName || null,
      contactPhone: createForm.contactPhone || null,
      address: createForm.address || null,
      planId: createForm.planId || null,
      trialDays: createForm.trialDays ?? 0,
      adminUsername: createForm.adminUsername.trim(),
      adminPassword: createForm.adminPassword || null,
      remark: createForm.remark || null
    })
    ElMessage.success('租户已创建，状态为待审核')
    createVisible.value = false
    await loadAll()
  } finally {
    saving.value = false
  }
}

// ---------- 状态操作 ----------
async function approve(row: any) {
  try {
    await ElMessageBox.confirm(`确认审核通过租户「${row.name}」？通过后租户可正常登录使用。`, '审核通过', { type: 'info' })
  } catch {
    return
  }
  await http.post(`/api/platform/tenants/${row.id}/approve`)
  ElMessage.success('审核通过')
  await loadAll()
}
async function reject(row: any) {
  try {
    await ElMessageBox.confirm(`确认驳回租户「${row.name}」的入驻申请？`, '驳回申请', { type: 'warning' })
  } catch {
    return
  }
  await http.post(`/api/platform/tenants/${row.id}/reject`)
  ElMessage.success('已驳回')
  await loadAll()
}
async function toggleStatus(row: any, status: 'ACTIVE' | 'DISABLED') {
  try {
    await ElMessageBox.confirm(status === 'DISABLED' ? `确认禁用租户「${row.name}」？禁用后该企业用户将无法登录。` : `确认启用租户「${row.name}」？`, '状态变更', { type: 'warning' })
  } catch {
    return
  }
  await http.post(`/api/platform/tenants/${row.id}/status`, { status })
  ElMessage.success(status === 'DISABLED' ? '已禁用' : '已启用')
  await loadAll()
}
async function cancelTenant(row: any) {
  let reason = ''
  try {
    const res = await ElMessageBox.prompt(`注销租户「${row.name}」后不可恢复，请填写注销原因`, '注销租户', {
      inputType: 'textarea',
      inputValidator: (v: string) => !!(v && v.trim()) || '请填写注销原因'
    })
    reason = (res.value || '').trim()
  } catch {
    return
  }
  await http.post(`/api/platform/tenants/${row.id}/cancel`, { reason })
  ElMessage.success('租户已注销')
  await loadAll()
}

// ---------- 续费 ----------
const renewVisible = ref(false)
const renewSaving = ref(false)
const renewTenantName = ref('')
const renewForm = reactive({ tenantId: null as number | null, planId: null as number | null, periodMonths: 12, idempotencyKey: '', remark: '' })
const renewAmount = computed(() => {
  const p = plans.value.find((x) => x.id === renewForm.planId)
  if (!p) return 0
  return Number(p.price || 0) * Number(renewForm.periodMonths || 0)
})
function openRenew(row: any) {
  renewTenantName.value = row.name
  Object.assign(renewForm, {
    tenantId: row.id,
    planId: row.planId || plans.value[0]?.id || null,
    periodMonths: 12,
    idempotencyKey: genKey('renew'),
    remark: ''
  })
  renewVisible.value = true
}
async function submitRenew() {
  if (!renewForm.planId) {
    ElMessage.warning('请选择续费套餐')
    return
  }
  renewSaving.value = true
  try {
    const res: any = await http.post(`/api/platform/tenants/${renewForm.tenantId}/renew`, {
      planId: renewForm.planId,
      periodMonths: renewForm.periodMonths,
      idempotencyKey: renewForm.idempotencyKey,
      remark: renewForm.remark || null
    })
    renewVisible.value = false
    try {
      await ElMessageBox.confirm(`续费订单已生成（订单 ID #${res.orderId}），是否需要前往“平台订单”确认线下收款？`, '续费订单已创建', {
        type: 'success',
        confirmButtonText: '去确认收款',
        cancelButtonText: '稍后处理'
      })
      router.push('/platform/order')
    } catch {
      // stay
    }
    await loadAll()
  } finally {
    renewSaving.value = false
  }
}

// ---------- 详情 ----------
const detailVisible = ref(false)
const detailLoading = ref(false)
const detailTab = ref('info')
const detail = reactive<Record<string, any>>({})
async function openDetail(row: any) {
  detailVisible.value = true
  detailTab.value = 'info'
  detailLoading.value = true
  try {
    const data = await http.get(`/api/platform/tenants/${row.id}`)
    Object.keys(detail).forEach((k) => delete detail[k])
    Object.assign(detail, data || {})
  } finally {
    detailLoading.value = false
  }
}

onMounted(loadAll)
</script>
