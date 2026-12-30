<template>
  <div class="page">
    <PageHeader title="合同保修" subtitle="客户维保合同、保养计划与设备保修判定">
      <template #actions>
        <el-button v-if="auth.hasPerm('ctr:contract:manage')" type="primary" @click="openContract()">
          <el-icon><Plus /></el-icon><span>新增合同</span>
        </el-button>
      </template>
    </PageHeader>

    <div class="card">
      <el-tabs v-model="tab" @tab-change="onTabChange">
        <!-- 合同列表 -->
        <el-tab-pane label="合同管理" name="contracts">
          <div class="filter-bar">
            <el-input v-model="query.keyword" placeholder="合同编号/名称/客户" clearable @keyup.enter="search" />
            <el-select v-model="query.status" placeholder="合同状态" clearable @change="search">
              <el-option v-for="s in CONTRACT_STATUS_OPTIONS" :key="s.value" :label="s.label" :value="s.value" />
            </el-select>
            <el-button type="primary" @click="search">查询</el-button>
            <el-button @click="reset">重置</el-button>
          </div>
          <el-table v-loading="loading" :data="rows" stripe empty-text="暂无合同">
            <el-table-column prop="contractNo" label="合同编号" width="140">
              <template #default="{ row }">
                <button class="link-btn mono" @click="openDetail(row)">{{ row.contractNo }}</button>
              </template>
            </el-table-column>
            <el-table-column prop="name" label="合同名称" min-width="160" show-overflow-tooltip />
            <el-table-column prop="customerName" label="客户" min-width="120" show-overflow-tooltip />
            <el-table-column label="类型" width="90">
              <template #default="{ row }">{{ contractTypeLabel(row.type) }}</template>
            </el-table-column>
            <el-table-column label="金额" width="110">
              <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
            </el-table-column>
            <el-table-column label="有效期" width="190">
              <template #default="{ row }">{{ formatDate(row.startDate) }} ~ {{ formatDate(row.endDate) }}</template>
            </el-table-column>
            <el-table-column label="保养" width="110">
              <template #default="{ row }">{{ cycleLabel(row.serviceCycle) }} / {{ row.serviceTimes ?? 0 }} 次</template>
            </el-table-column>
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag size="small" :type="(CONTRACT_STATUS_MAP[row.status]?.type as any) || 'info'">{{ CONTRACT_STATUS_MAP[row.status]?.label || row.status }}</el-tag>
                <span v-if="row.expiringSoon" class="pill orange" style="margin-left: 4px">即将到期</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="230" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openDetail(row)">详情</el-button>
                <el-button v-if="auth.hasPerm('ctr:contract:manage') && row.status === 'DRAFT'" link type="success" @click="activate(row)">生效</el-button>
                <el-button v-if="auth.hasPerm('ctr:contract:manage') && row.status === 'ACTIVE'" link type="warning" @click="terminate(row)">终止</el-button>
                <el-button v-if="auth.hasPerm('ctr:contract:manage')" link type="primary" @click="openContract(row)">编辑</el-button>
                <el-button v-if="auth.hasPerm('ctr:contract:manage') && row.status === 'DRAFT'" link type="danger" @click="removeContract(row)">删除</el-button>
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
        </el-tab-pane>

        <!-- 保养计划 -->
        <el-tab-pane label="保养计划" name="plans">
          <div class="filter-bar">
            <el-select v-model="planStatus" placeholder="计划状态" clearable style="width: 140px" @change="loadPlans">
              <el-option v-for="s in PLAN_STATUS_OPTIONS" :key="s.value" :label="s.label" :value="s.value" />
            </el-select>
            <el-button type="primary" @click="loadPlans">查询</el-button>
            <el-button v-if="auth.hasPerm('ctr:plan:manage')" type="primary" plain @click="openPlan()">新增保养计划</el-button>
          </div>
          <el-table v-loading="planLoading" :data="plans" stripe empty-text="暂无保养计划">
            <el-table-column prop="title" label="保养任务" min-width="170" show-overflow-tooltip />
            <el-table-column label="合同" width="140">
              <template #default="{ row }">{{ contractNoName(row.contractId) }}</template>
            </el-table-column>
            <el-table-column label="设备" min-width="140" show-overflow-tooltip>
              <template #default="{ row }">{{ row.deviceId ? deviceName(row.deviceId) : '（合同全部设备）' }}</template>
            </el-table-column>
            <el-table-column label="计划日期" width="115">
              <template #default="{ row }">{{ formatDate(row.planDate) }}</template>
            </el-table-column>
            <el-table-column label="周期" width="80">
              <template #default="{ row }">{{ cycleLabel(row.cycle) }}</template>
            </el-table-column>
            <el-table-column label="状态" width="95">
              <template #default="{ row }">
                <el-tag size="small" :type="(PLAN_STATUS_MAP[row.status]?.type as any) || 'info'">{{ PLAN_STATUS_MAP[row.status]?.label || row.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="关联工单" width="130">
              <template #default="{ row }">
                <span v-if="row.orderId" class="mono">#{{ row.orderId }}</span>
                <span v-else class="muted">-</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="260" fixed="right">
              <template #default="{ row }">
                <template v-if="row.status === 'PENDING'">
                  <el-button v-if="auth.hasPerm('ctr:plan:manage')" link type="primary" @click="generateOrder(row)">生成工单</el-button>
                  <el-button v-if="auth.hasPerm('ctr:plan:manage')" link type="success" @click="planAction(row, 'complete')">完成</el-button>
                  <el-button v-if="auth.hasPerm('ctr:plan:manage')" link type="danger" @click="planAction(row, 'cancel')">取消</el-button>
                </template>
                <span v-else class="muted">已结束</span>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- 保修判定 -->
        <el-tab-pane label="保修查询" name="warranty">
          <div class="filter-bar">
            <el-select v-model="warrantyForm.deviceId" filterable placeholder="选择设备" style="width: 320px">
              <el-option v-for="d in devices" :key="d.id" :label="`${d.deviceNo || ''} ${d.name} ${d.brand || ''} ${d.model || ''}`" :value="d.id" />
            </el-select>
            <el-date-picker v-model="warrantyForm.date" type="date" value-format="YYYY-MM-DD" placeholder="判定日期（默认今天）" style="width: 190px" />
            <el-button type="primary" :loading="warrantyLoading" @click="checkWarranty">查询保修状态</el-button>
          </div>
          <template v-if="warrantyResult">
            <div class="warranty-card" :class="warrantyResult.covered ? 'covered' : 'uncovered'">
              <div class="wc-icon">
                <el-icon :size="30"><CircleCheckFilled v-if="warrantyResult.covered" /><CircleCloseFilled v-else /></el-icon>
              </div>
              <div>
                <div class="wc-title">
                  {{ warrantyResult.covered ? '在保修范围内' : '不在保修范围内' }}
                  <span class="pill" :class="warrantyResult.covered ? 'green' : 'red'">来源：{{ sourceLabel(warrantyResult.source) }}</span>
                </div>
                <div class="wc-reason">{{ warrantyResult.reason }}</div>
                <div class="wc-detail">
                  <span v-if="warrantyResult.contractNo">关联合同：<b class="mono">{{ warrantyResult.contractNo }}</b>，合同到期：{{ formatDate(warrantyResult.contractEndDate) }}</span>
                  <span v-if="warrantyResult.deviceWarrantyEndDate">设备保修截止：{{ formatDate(warrantyResult.deviceWarrantyEndDate) }}</span>
                </div>
              </div>
            </div>
          </template>
          <div v-else class="empty-box" style="padding: 50px 0">选择设备并点击“查询保修状态”，系统将按“有效合同 → 设备自带保修 → 无保修”的优先级判定。</div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <!-- 合同编辑 -->
    <el-dialog v-model="editVisible" :title="form.id ? '编辑合同' : '新增合同'" width="720px" top="5vh" destroy-on-close>
      <el-form label-width="90px">
        <div class="grid-2">
          <el-form-item label="客户" required>
            <el-select v-model="form.customerId" filterable placeholder="选择客户" style="width: 100%" @change="onContractCustomerChange">
              <el-option v-for="c in customers" :key="c.id" :label="`${c.name} ${c.phone || ''}`" :value="c.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="合同名称" required>
            <el-input v-model="form.name" placeholder="如：2026 年度空调维保合同" />
          </el-form-item>
          <el-form-item label="合同类型">
            <el-select v-model="form.type" style="width: 100%">
              <el-option v-for="t in contractTypes" :key="t.value" :label="t.label" :value="t.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="合同金额">
            <el-input-number v-model="form.amount" :min="0" :precision="2" :controls="false" style="width: 100%" />
          </el-form-item>
          <el-form-item label="生效日期" required>
            <el-date-picker v-model="form.startDate" type="date" value-format="YYYY-MM-DD" placeholder="生效日期" style="width: 100%" />
          </el-form-item>
          <el-form-item label="到期日期" required>
            <el-date-picker v-model="form.endDate" type="date" value-format="YYYY-MM-DD" placeholder="到期日期" style="width: 100%" />
          </el-form-item>
          <el-form-item label="保养周期">
            <el-select v-model="form.serviceCycle" style="width: 100%">
              <el-option v-for="c in cycleOptions" :key="c.value" :label="c.label" :value="c.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="保养次数">
            <el-input-number v-model="form.serviceTimes" :min="0" :max="60" style="width: 100%" />
          </el-form-item>
        </div>
        <el-form-item label="服务范围">
          <el-input v-model="form.serviceScope" placeholder="如：空调清洗保养、故障维修免上门费" />
        </el-form-item>
        <el-form-item label="保修条款">
          <el-input v-model="form.warrantyPolicy" type="textarea" :rows="2" placeholder="保修责任说明" />
        </el-form-item>
        <el-form-item label="关联设备">
          <el-select v-model="form.deviceIds" multiple filterable placeholder="选择纳入合同的设备" style="width: 100%">
            <el-option v-for="d in contractDevices" :key="d.id" :label="`${d.name} ${d.deviceNo || ''}`" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <!-- 合同详情 -->
    <el-drawer v-model="detailVisible" :title="`合同详情 - ${detail.contract?.name || ''}`" size="720px" destroy-on-close>
      <div v-loading="detailLoading">
        <template v-if="detail.contract">
          <div class="info-grid">
            <div class="info-item"><span class="info-label">合同编号</span><span class="mono">{{ detail.contract.contractNo }}</span></div>
            <div class="info-item"><span class="info-label">状态</span><span>{{ CONTRACT_STATUS_MAP[detail.contract.status]?.label || detail.contract.status }}</span></div>
            <div class="info-item"><span class="info-label">合同名称</span><span>{{ detail.contract.name }}</span></div>
            <div class="info-item"><span class="info-label">客户</span><span>{{ detail.customer?.name || '-' }}</span></div>
            <div class="info-item"><span class="info-label">类型</span><span>{{ contractTypeLabel(detail.contract.type) }}</span></div>
            <div class="info-item"><span class="info-label">金额</span><span class="money">{{ formatMoney(detail.contract.amount) }}</span></div>
            <div class="info-item"><span class="info-label">有效期</span><span>{{ formatDate(detail.contract.startDate) }} ~ {{ formatDate(detail.contract.endDate) }}</span></div>
            <div class="info-item"><span class="info-label">保养安排</span><span>{{ cycleLabel(detail.contract.serviceCycle) }} / {{ detail.contract.serviceTimes ?? 0 }} 次</span></div>
            <div class="info-item" style="grid-column: 1 / -1"><span class="info-label">服务范围</span><span>{{ detail.contract.serviceScope || '-' }}</span></div>
            <div class="info-item" style="grid-column: 1 / -1"><span class="info-label">保修条款</span><span>{{ detail.contract.warrantyPolicy || '-' }}</span></div>
            <div class="info-item"><span class="info-label">签署时间</span><span>{{ formatDateTime(detail.contract.signedAt) }}</span></div>
            <div class="info-item"><span class="info-label">备注</span><span>{{ detail.contract.remark || '-' }}</span></div>
          </div>
          <div class="section-title">合同设备（{{ detail.devices?.length || 0 }}）</div>
          <el-table :data="detail.devices || []" size="small" empty-text="暂无关联设备">
            <el-table-column prop="deviceNo" label="设备编号" width="110" />
            <el-table-column prop="name" label="设备名称" min-width="150" />
            <el-table-column prop="brand" label="品牌" width="90" />
            <el-table-column prop="model" label="型号" width="120" show-overflow-tooltip />
            <el-table-column prop="sn" label="序列号" width="140" show-overflow-tooltip />
          </el-table>
          <div class="section-title">保养计划（{{ detail.plans?.length || 0 }}）</div>
          <el-table :data="detail.plans || []" size="small" empty-text="暂无保养计划">
            <el-table-column prop="title" label="任务" min-width="160" />
            <el-table-column label="计划日期" width="110">
              <template #default="{ row }">{{ formatDate(row.planDate) }}</template>
            </el-table-column>
            <el-table-column label="状态" width="90">
              <template #default="{ row }">{{ PLAN_STATUS_MAP[row.status]?.label || row.status }}</template>
            </el-table-column>
            <el-table-column label="工单" width="110">
              <template #default="{ row }">{{ row.orderId ? '#' + row.orderId : '-' }}</template>
            </el-table-column>
          </el-table>
          <div style="margin-top: 16px; display: flex; gap: 8px; flex-wrap: wrap">
            <el-button v-if="auth.hasPerm('ctr:plan:manage') && detail.contract.status === 'ACTIVE'" type="primary" @click="openPlan(detail.contract.id, detail.contract.customerId)">为该合同新增保养计划</el-button>
            <el-button v-if="auth.hasPerm('ctr:contract:manage') && detail.contract.status === 'ACTIVE'" type="warning" @click="terminate(detail.contract)">终止合同</el-button>
          </div>
        </template>
      </div>
    </el-drawer>

    <!-- 保养计划编辑 -->
    <el-dialog v-model="planVisible" title="新增保养计划" width="540px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="所属合同" required>
          <el-select v-model="planForm.contractId" filterable placeholder="选择合同" style="width: 100%" @change="onPlanContractChange">
            <el-option v-for="c in contractOptions" :key="c.id" :label="`${c.contractNo} ${c.name}`" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="保养设备">
          <el-select v-model="planForm.deviceId" clearable filterable placeholder="不选则针对合同全部设备" style="width: 100%">
            <el-option v-for="d in planDevices" :key="d.id" :label="`${d.name} ${d.deviceNo || ''}`" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="任务名称" required>
          <el-input v-model="planForm.title" placeholder="如：季度空调清洗保养" />
        </el-form-item>
        <el-form-item label="计划日期" required>
          <el-date-picker v-model="planForm.planDate" type="date" value-format="YYYY-MM-DD" placeholder="计划执行日期" style="width: 100%" />
        </el-form-item>
        <el-form-item label="周期">
          <el-select v-model="planForm.cycle" style="width: 100%">
            <el-option v-for="c in cycleOptions" :key="c.value" :label="c.label" :value="c.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="planForm.remark" type="textarea" :rows="2" placeholder="备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="planVisible = false">取消</el-button>
        <el-button type="primary" :loading="planSaving" @click="savePlan">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import { http } from '@/api/request'
import { usePaged } from '@/composables/usePaged'
import { useAuthStore } from '@/stores/auth'
import { loadCustomerOptions } from '@/api/common'
import { formatDate, formatDateTime, formatMoney, todayStr } from '@/utils/format'
import { CONTRACT_STATUS_MAP, CONTRACT_STATUS_OPTIONS, PLAN_STATUS_MAP, PLAN_STATUS_OPTIONS } from '@/utils/constants'

const auth = useAuthStore()
const router = useRouter()
const tab = ref('contracts')

const contractTypes = [
  { label: '年度维保', value: 'ANNUAL' },
  { label: '单次维保', value: 'SINGLE' },
  { label: '维保套餐', value: 'PACKAGE' },
  { label: '其他', value: 'OTHER' }
]
function contractTypeLabel(v: string) {
  return contractTypes.find((t) => t.value === v)?.label || v || '-'
}
const cycleOptions = [
  { label: '无固定周期', value: 'NONE' },
  { label: '每月', value: 'MONTH' },
  { label: '每季度', value: 'QUARTER' },
  { label: '每年', value: 'YEAR' }
]
function cycleLabel(v: string) {
  return cycleOptions.find((c) => c.value === v)?.label || v || '-'
}

const { query, rows, total, loading, load, search, reset, onSizeChange } = usePaged<any>((params) => http.get('/api/contracts', params))

// ---------- 合同编辑 ----------
const customers = ref<any[]>([])
const contractDevices = ref<any[]>([])
const editVisible = ref(false)
const saving = ref(false)
const emptyForm = () => ({
  id: null as number | null,
  customerId: null as number | null,
  name: '',
  type: 'ANNUAL',
  amount: 0,
  startDate: todayStr(),
  endDate: todayStr(365),
  serviceScope: '',
  serviceTimes: 0,
  serviceCycle: 'NONE',
  warrantyPolicy: '',
  deviceIds: [] as number[],
  remark: ''
})
const form = reactive(emptyForm())

async function loadCustomerDevices(customerId: number | null) {
  if (!customerId) {
    contractDevices.value = []
    return
  }
  try {
    const res = await http.get('/api/devices', { current: 1, size: 200, customerId })
    contractDevices.value = res.records || []
  } catch {
    contractDevices.value = []
  }
}
function onContractCustomerChange(id: any) {
  form.deviceIds = []
  loadCustomerDevices(id || null)
}
async function openContract(row?: any) {
  Object.assign(form, emptyForm())
  if (!customers.value.length) customers.value = await loadCustomerOptions()
  if (row) {
    try {
      const data = await http.get(`/api/contracts/${row.id}`)
      const c = data.contract || {}
      Object.assign(form, emptyForm(), {
        id: c.id,
        customerId: c.customerId,
        name: c.name,
        type: c.type || 'ANNUAL',
        amount: Number(c.amount || 0),
        startDate: c.startDate ? String(c.startDate).slice(0, 10) : todayStr(),
        endDate: c.endDate ? String(c.endDate).slice(0, 10) : todayStr(365),
        serviceScope: c.serviceScope || '',
        serviceTimes: c.serviceTimes ?? 0,
        serviceCycle: c.serviceCycle || 'NONE',
        warrantyPolicy: c.warrantyPolicy || '',
        deviceIds: (data.devices || []).map((d: any) => d.id),
        remark: c.remark || ''
      })
      await loadCustomerDevices(form.customerId)
    } catch {
      return
    }
  }
  editVisible.value = true
}
async function submit() {
  if (!form.customerId) {
    ElMessage.warning('请选择客户')
    return
  }
  if (!form.name.trim()) {
    ElMessage.warning('请填写合同名称')
    return
  }
  if (!form.startDate || !form.endDate) {
    ElMessage.warning('请选择合同有效期')
    return
  }
  saving.value = true
  try {
    const payload: any = {
      customerId: form.customerId,
      name: form.name.trim(),
      type: form.type,
      amount: form.amount || 0,
      startDate: form.startDate,
      endDate: form.endDate,
      serviceScope: form.serviceScope || null,
      serviceTimes: form.serviceTimes || 0,
      serviceCycle: form.serviceCycle,
      warrantyPolicy: form.warrantyPolicy || null,
      deviceIds: form.deviceIds,
      remark: form.remark || null
    }
    if (form.id) {
      await http.put(`/api/contracts/${form.id}`, payload)
      ElMessage.success('合同已更新')
    } else {
      await http.post('/api/contracts', payload)
      ElMessage.success('合同已创建（草稿），请点击“生效”激活')
    }
    editVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}
async function activate(row: any) {
  try {
    await ElMessageBox.confirm(`确认将合同「${row.name}」激活生效？生效后可按保养周期生成保养计划。`, '合同生效', { type: 'info' })
  } catch {
    return
  }
  await http.post(`/api/contracts/${row.id}/activate`)
  ElMessage.success('合同已生效')
  load()
  if (detail.contract?.id === row.id) loadDetail(row.id)
}
async function terminate(row: any) {
  let reason = ''
  try {
    const res = await ElMessageBox.prompt('请填写终止原因', '终止合同', { inputType: 'textarea' })
    reason = (res.value || '').trim()
  } catch {
    return
  }
  await http.post(`/api/contracts/${row.id}/terminate`, { reason: reason || '合同终止' })
  ElMessage.success('合同已终止')
  load()
  if (detail.contract?.id === row.id) loadDetail(row.id)
}
async function removeContract(row: any) {
  try {
    await ElMessageBox.confirm(`确定删除合同「${row.name}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  await http.delete(`/api/contracts/${row.id}`)
  ElMessage.success('已删除')
  load()
}

// ---------- 详情 ----------
const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = reactive<Record<string, any>>({})
async function loadDetail(id: number) {
  detailLoading.value = true
  try {
    const data = await http.get(`/api/contracts/${id}`)
    Object.keys(detail).forEach((k) => delete detail[k])
    Object.assign(detail, data || {})
  } finally {
    detailLoading.value = false
  }
}
async function openDetail(row: any) {
  detailVisible.value = true
  await loadDetail(row.id)
}

// ---------- 保养计划 ----------
const planStatus = ref('')
const plans = ref<any[]>([])
const planLoading = ref(false)
const contractOptions = ref<any[]>([])
const allDevices = ref<any[]>([])
async function loadPlans() {
  planLoading.value = true
  try {
    const params: any = {}
    if (planStatus.value) params.status = planStatus.value
    plans.value = (await http.get('/api/contracts/plans', params)) || []
  } finally {
    planLoading.value = false
  }
}
async function loadRefData() {
  try {
    const res = await http.get('/api/contracts', { current: 1, size: 100 })
    contractOptions.value = res.records || []
  } catch {
    contractOptions.value = []
  }
  try {
    const res = await http.get('/api/devices', { current: 1, size: 300 })
    allDevices.value = res.records || []
  } catch {
    allDevices.value = []
  }
}
function contractNoName(id: any) {
  const c = contractOptions.value.find((x) => x.id === id)
  return c ? c.contractNo : `合同#${id}`
}
function deviceName(id: any) {
  return allDevices.value.find((d) => d.id === id)?.name || `设备#${id}`
}

const planVisible = ref(false)
const planSaving = ref(false)
const planForm = reactive({
  contractId: null as number | null,
  deviceId: null as number | null,
  title: '',
  planDate: todayStr(7),
  cycle: 'NONE',
  remark: ''
})
const planDevices = ref<any[]>([])
async function onPlanContractChange(id: any) {
  planForm.deviceId = null
  const c = contractOptions.value.find((x) => x.id === id)
  if (c) {
    try {
      const data = await http.get(`/api/contracts/${id}`)
      planDevices.value = data.devices || []
    } catch {
      planDevices.value = []
    }
  } else {
    planDevices.value = []
  }
}
async function openPlan(contractId?: number, _customerId?: number) {
  if (!contractOptions.value.length) await loadRefData()
  Object.assign(planForm, { contractId: contractId ?? null, deviceId: null, title: '', planDate: todayStr(7), cycle: 'NONE', remark: '' })
  planDevices.value = []
  if (contractId) await onPlanContractChange(contractId)
  planVisible.value = true
}
async function savePlan() {
  if (!planForm.contractId || !planForm.title.trim() || !planForm.planDate) {
    ElMessage.warning('请填写合同、任务名称和计划日期')
    return
  }
  planSaving.value = true
  try {
    await http.post('/api/contracts/plans', {
      contractId: planForm.contractId,
      deviceId: planForm.deviceId || null,
      title: planForm.title.trim(),
      planDate: planForm.planDate,
      cycle: planForm.cycle,
      remark: planForm.remark || null
    })
    ElMessage.success('保养计划已创建')
    planVisible.value = false
    await loadPlans()
    if (detail.contract?.id) loadDetail(detail.contract.id)
  } finally {
    planSaving.value = false
  }
}
async function generateOrder(row: any) {
  try {
    await ElMessageBox.confirm(`确认为保养计划「${row.title}」生成维修工单？`, '生成工单', { type: 'info' })
  } catch {
    return
  }
  const res: any = await http.post(`/api/contracts/plans/${row.id}/generate-order`)
  ElMessage.success(`已生成工单 #${res.orderId}，请到“工单管理”中派单处理`)
  await loadPlans()
}
async function planAction(row: any, action: string) {
  try {
    await ElMessageBox.confirm(action === 'complete' ? `确认完成保养计划「${row.title}」？` : `确认取消保养计划「${row.title}」？`, '计划操作', { type: 'info' })
  } catch {
    return
  }
  await http.post(`/api/contracts/plans/${row.id}/${action}`)
  ElMessage.success('操作成功')
  await loadPlans()
}

// ---------- 保修查询 ----------
const devices = ref<any[]>([])
const warrantyForm = reactive<{ deviceId: number | null; date: string }>({ deviceId: null, date: todayStr() })
const warrantyLoading = ref(false)
const warrantyResult = ref<any>(null)
async function loadDevices() {
  try {
    const res = await http.get('/api/devices', { current: 1, size: 300 })
    devices.value = res.records || []
  } catch {
    devices.value = []
  }
}
async function checkWarranty() {
  if (!warrantyForm.deviceId) {
    ElMessage.warning('请选择设备')
    return
  }
  warrantyLoading.value = true
  try {
    const params: any = { deviceId: warrantyForm.deviceId }
    if (warrantyForm.date) params.date = warrantyForm.date
    warrantyResult.value = await http.get('/api/contracts/warranty-check', params)
  } finally {
    warrantyLoading.value = false
  }
}
function sourceLabel(s: string) {
  if (s === 'CONTRACT') return '维保合同'
  if (s === 'DEVICE_WARRANTY') return '设备自带保修'
  return '无保修'
}

function onTabChange(name: string | number) {
  if (name === 'contracts') load()
  else if (name === 'plans') {
    loadRefData()
    loadPlans()
  } else if (name === 'warranty') loadDevices()
}

onMounted(async () => {
  customers.value = await loadCustomerOptions()
  await Promise.all([load(), loadRefData(), loadDevices()])
})
</script>

<style scoped>
.warranty-card {
  display: flex;
  gap: 16px;
  align-items: flex-start;
  border-radius: 14px;
  padding: 20px;
  border: 1px solid #e2e8f0;
}
.warranty-card.covered {
  background: #ecfdf5;
  border-color: #a7f3d0;
  color: #065f46;
}
.warranty-card.uncovered {
  background: #fef2f2;
  border-color: #fecaca;
  color: #991b1b;
}
.wc-title {
  font-size: 17px;
  font-weight: 700;
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.wc-reason {
  margin-top: 6px;
  font-size: 13.5px;
  line-height: 1.7;
}
.wc-detail {
  margin-top: 8px;
  font-size: 12.5px;
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
  color: #475569;
}
</style>
