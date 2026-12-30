<template>
  <div class="page">
    <PageHeader title="客户管理" subtitle="客户档案、联系方式、历史工单与跟进记录">
      <template #actions>
        <el-button v-if="auth.hasPerm('cus:customer:create')" type="primary" @click="openCreate">
          <el-icon><Plus /></el-icon><span>新增客户</span>
        </el-button>
        <el-upload v-if="auth.hasPerm('cus:customer:import')" :show-file-list="false" accept=".csv" :http-request="doImport">
          <el-button><el-icon><Upload /></el-icon><span>导入 CSV</span></el-button>
        </el-upload>
        <el-button v-if="auth.hasPerm('cus:customer:export')" :loading="exporting" @click="doExport">
          <el-icon><Download /></el-icon><span>导出</span>
        </el-button>
        <el-button v-if="auth.hasPerm('cus:customer:merge')" @click="openMerge">合并客户</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="filter-bar">
        <el-input v-model="query.keyword" placeholder="客户名称/电话/编号/联系人" clearable @keyup.enter="search" />
        <el-select v-model="query.type" placeholder="客户类型" clearable>
          <el-option label="个人客户" value="PERSONAL" />
          <el-option label="企业客户" value="ENTERPRISE" />
        </el-select>
        <el-select v-model="query.level" placeholder="客户等级" clearable>
          <el-option v-for="l in levels" :key="l.value" :label="l.label" :value="l.value" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="rows" stripe empty-text="暂无客户数据">
        <el-table-column prop="customerNo" label="客户编号" width="120" />
        <el-table-column prop="name" label="客户名称" min-width="150" show-overflow-tooltip />
        <el-table-column label="类型" width="90">
          <template #default="{ row }">
            <span class="pill" :class="row.type === 'ENTERPRISE' ? 'purple' : 'gray'">{{ row.type === 'ENTERPRISE' ? '企业' : '个人' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="contactName" label="联系人" width="100" />
        <el-table-column prop="phone" label="联系电话" width="130" />
        <el-table-column label="等级" width="90">
          <template #default="{ row }">
            <span class="pill" :class="row.level === 'VIP' ? 'orange' : 'gray'">{{ levelLabel(row.level) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="source" label="来源" width="90" />
        <el-table-column prop="address" label="地址" min-width="180" show-overflow-tooltip />
        <el-table-column label="创建时间" width="150">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button v-if="auth.hasPerm('cus:customer:edit')" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="auth.hasPerm('cus:customer:delete')" link type="danger" @click="remove(row)">删除</el-button>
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

    <!-- 新增/编辑 -->
    <el-dialog v-model="editVisible" :title="form.id ? '编辑客户' : '新增客户'" width="640px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <div class="grid-2">
          <el-form-item label="客户名称" prop="name">
            <el-input v-model="form.name" placeholder="请输入客户名称" />
          </el-form-item>
          <el-form-item label="客户类型">
            <el-select v-model="form.type" style="width: 100%">
              <el-option label="个人客户" value="PERSONAL" />
              <el-option label="企业客户" value="ENTERPRISE" />
            </el-select>
          </el-form-item>
          <el-form-item label="联系人">
            <el-input v-model="form.contactName" placeholder="联系人姓名" />
          </el-form-item>
          <el-form-item label="联系电话">
            <el-input v-model="form.phone" placeholder="手机号或座机" />
          </el-form-item>
          <el-form-item label="备用电话">
            <el-input v-model="form.phoneAlt" placeholder="备用联系方式" />
          </el-form-item>
          <el-form-item label="客户等级">
            <el-select v-model="form.level" style="width: 100%">
              <el-option v-for="l in levels" :key="l.value" :label="l.label" :value="l.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="来源">
            <el-input v-model="form.source" placeholder="如：门店、转介绍、线上" />
          </el-form-item>
          <el-form-item label="标签">
            <el-input v-model="form.tags" placeholder="多个标签用逗号分隔" />
          </el-form-item>
        </div>
        <el-form-item label="地址">
          <el-input v-model="form.address" placeholder="客户地址" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="备注信息" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <!-- 客户详情 -->
    <el-drawer v-model="detailVisible" :title="`客户详情 - ${detail.customer?.name || ''}`" size="760px" destroy-on-close>
      <div v-loading="detailLoading">
        <template v-if="detail.customer">
          <el-tabs v-model="detailTab">
            <el-tab-pane label="基本信息" name="info">
              <div class="info-grid">
                <div class="info-item"><span class="info-label">客户编号</span><span class="mono">{{ detail.customer.customerNo }}</span></div>
                <div class="info-item"><span class="info-label">客户名称</span><span>{{ detail.customer.name }}</span></div>
                <div class="info-item"><span class="info-label">类型</span><span>{{ detail.customer.type === 'ENTERPRISE' ? '企业' : '个人' }}</span></div>
                <div class="info-item"><span class="info-label">等级</span><span>{{ levelLabel(detail.customer.level) }}</span></div>
                <div class="info-item"><span class="info-label">联系人</span><span>{{ detail.customer.contactName || '-' }}</span></div>
                <div class="info-item"><span class="info-label">电话</span><span>{{ detail.customer.phone || '-' }}</span></div>
                <div class="info-item"><span class="info-label">备用电话</span><span>{{ detail.customer.phoneAlt || '-' }}</span></div>
                <div class="info-item"><span class="info-label">来源</span><span>{{ detail.customer.source || '-' }}</span></div>
                <div class="info-item" style="grid-column: 1 / -1"><span class="info-label">地址</span><span>{{ detail.customer.address || '-' }}</span></div>
                <div class="info-item" style="grid-column: 1 / -1"><span class="info-label">标签</span><span>{{ detail.customer.tags || '-' }}</span></div>
                <div class="info-item" style="grid-column: 1 / -1"><span class="info-label">备注</span><span>{{ detail.customer.remark || '-' }}</span></div>
                <div class="info-item"><span class="info-label">创建时间</span><span>{{ formatDateTime(detail.customer.createdAt) }}</span></div>
              </div>
            </el-tab-pane>
            <el-tab-pane :label="`设备（${detail.devices?.length || 0}）`" name="devices">
              <el-table :data="detail.devices || []" size="small" empty-text="暂无设备">
                <el-table-column prop="deviceNo" label="设备编号" width="110" />
                <el-table-column prop="name" label="设备名称" min-width="150" />
                <el-table-column prop="brand" label="品牌" width="80" />
                <el-table-column prop="model" label="型号" width="120" show-overflow-tooltip />
                <el-table-column label="保修期" width="170">
                  <template #default="{ row }">{{ formatDate(row.warrantyStart) }} ~ {{ formatDate(row.warrantyEnd) }}</template>
                </el-table-column>
              </el-table>
            </el-tab-pane>
            <el-tab-pane :label="`工单（${detail.orders?.length || 0}）`" name="orders">
              <el-table :data="detail.orders || []" size="small" empty-text="暂无工单">
                <el-table-column prop="orderNo" label="工单号" width="150" />
                <el-table-column prop="faultDesc" label="故障描述" min-width="160" show-overflow-tooltip />
                <el-table-column label="状态" width="100">
                  <template #default="{ row }">
                    <el-tag size="small" :type="ORDER_STATUS_MAP[row.status]?.type as any || 'info'">{{ row.statusLabel || ORDER_STATUS_MAP[row.status]?.label || row.status }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="创建时间" width="140">
                  <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
                </el-table-column>
              </el-table>
            </el-tab-pane>
            <el-tab-pane :label="`合同（${detail.contracts?.length || 0}）`" name="contracts">
              <el-table :data="detail.contracts || []" size="small" empty-text="暂无合同">
                <el-table-column prop="contractNo" label="合同编号" width="140" />
                <el-table-column prop="name" label="合同名称" min-width="150" />
                <el-table-column label="金额" width="110">
                  <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
                </el-table-column>
                <el-table-column label="有效期" width="180">
                  <template #default="{ row }">{{ formatDate(row.startDate) }} ~ {{ formatDate(row.endDate) }}</template>
                </el-table-column>
                <el-table-column label="状态" width="90">
                  <template #default="{ row }">{{ CONTRACT_STATUS_MAP[row.status]?.label || row.status }}</template>
                </el-table-column>
              </el-table>
            </el-tab-pane>
            <el-tab-pane label="跟进记录" name="follows">
              <div class="follow-box">
                <el-input v-model="followForm.content" type="textarea" :rows="2" placeholder="记录本次沟通内容..." />
                <div class="follow-actions">
                  <el-date-picker v-model="followForm.nextFollowAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss+08:00" placeholder="下次跟进时间（可选）" style="width: 220px" />
                  <el-button type="primary" :loading="followSaving" @click="addFollow">添加跟进</el-button>
                </div>
              </div>
              <div v-if="(detail.follows || []).length === 0" class="empty-box">暂无跟进记录</div>
              <div v-for="f in detail.follows || []" :key="f.id" class="follow-item">
                <div class="follow-content">{{ f.content }}</div>
                <div class="muted">
                  {{ formatDateTime(f.createdAt) }}
                  <span v-if="f.nextFollowAt"> · 下次跟进：{{ formatDateTime(f.nextFollowAt) }}</span>
                </div>
              </div>
            </el-tab-pane>
          </el-tabs>
        </template>
      </div>
    </el-drawer>

    <!-- 合并客户 -->
    <el-dialog v-model="mergeVisible" title="合并客户" width="520px" destroy-on-close>
      <el-alert type="warning" :closable="false" show-icon title="合并后源客户的设备、工单、合同、跟进记录将迁移到目标客户，源客户被删除，操作不可撤销。" style="margin-bottom: 14px" />
      <el-form label-width="90px">
        <el-form-item label="源客户">
          <el-select v-model="mergeForm.sourceId" filterable placeholder="选择被合并的客户" style="width: 100%">
            <el-option v-for="c in customerOptions" :key="c.id" :label="`${c.name} ${c.phone || ''}`" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="目标客户">
          <el-select v-model="mergeForm.targetId" filterable placeholder="选择保留的客户" style="width: 100%">
            <el-option v-for="c in customerOptions" :key="c.id" :label="`${c.name} ${c.phone || ''}`" :value="c.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="mergeVisible = false">取消</el-button>
        <el-button type="danger" :loading="merging" @click="doMerge">确认合并</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import { http, saveBlob } from '@/api/request'
import { usePaged } from '@/composables/usePaged'
import { useAuthStore } from '@/stores/auth'
import { loadCustomerOptions } from '@/api/common'
import { formatDate, formatDateTime, formatMoney, genKey } from '@/utils/format'
import { CONTRACT_STATUS_MAP, ORDER_STATUS_MAP } from '@/utils/constants'

const auth = useAuthStore()
const levels = [
  { label: '普通客户', value: 'NORMAL' },
  { label: '重点客户', value: 'VIP' },
  { label: '潜在客户', value: 'POTENTIAL' }
]
function levelLabel(v: string) {
  return levels.find((l) => l.value === v)?.label || v || '-'
}

const { query, rows, total, loading, load, search, reset, onSizeChange } = usePaged<any>((params) => http.get('/api/customers', params))

const editVisible = ref(false)
const saving = ref(false)
const formRef = ref<FormInstance>()
const emptyForm = () => ({
  id: null as number | null,
  name: '',
  type: 'PERSONAL',
  contactName: '',
  phone: '',
  phoneAlt: '',
  address: '',
  tags: '',
  level: 'NORMAL',
  source: '',
  remark: ''
})
const form = reactive(emptyForm())
const rules: FormRules = {
  name: [{ required: true, message: '请输入客户名称', trigger: 'blur' }]
}

function openCreate() {
  Object.assign(form, emptyForm())
  editVisible.value = true
}
function openEdit(row: any) {
  Object.assign(form, emptyForm(), row)
  form.id = row.id
  editVisible.value = true
}
async function submit() {
  await formRef.value?.validate()
  saving.value = true
  try {
    const payload = { ...form }
    delete (payload as any).id
    if (form.id) {
      await http.put(`/api/customers/${form.id}`, payload)
      ElMessage.success('客户已更新')
    } else {
      await http.post('/api/customers', payload)
      ElMessage.success('客户已创建')
    }
    editVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}
async function remove(row: any) {
  try {
    await ElMessageBox.confirm(`确定删除客户「${row.name}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  await http.delete(`/api/customers/${row.id}`)
  ElMessage.success('已删除')
  load()
}

const detailVisible = ref(false)
const detailLoading = ref(false)
const detailTab = ref('info')
const detail = reactive<Record<string, any>>({})
const followForm = reactive<{ content: string; nextFollowAt: string | null }>({ content: '', nextFollowAt: null })
const followSaving = ref(false)

async function loadDetail(id: number) {
  detailLoading.value = true
  try {
    const data = await http.get(`/api/customers/${id}`)
    Object.keys(detail).forEach((k) => delete detail[k])
    Object.assign(detail, data || {})
  } finally {
    detailLoading.value = false
  }
}
async function openDetail(row: any) {
  detailTab.value = 'info'
  detailVisible.value = true
  followForm.content = ''
  followForm.nextFollowAt = null
  await loadDetail(row.id)
}
async function addFollow() {
  if (!followForm.content.trim()) {
    ElMessage.warning('请填写跟进内容')
    return
  }
  followSaving.value = true
  try {
    await http.post(`/api/customers/${detail.customer.id}/follows`, {
      customerId: detail.customer.id,
      content: followForm.content.trim(),
      nextFollowAt: followForm.nextFollowAt || null
    })
    followForm.content = ''
    followForm.nextFollowAt = null
    ElMessage.success('跟进记录已添加')
    await loadDetail(detail.customer.id)
  } finally {
    followSaving.value = false
  }
}

const exporting = ref(false)
async function doExport() {
  exporting.value = true
  try {
    const blob = await http.download('/api/customers/export', { keyword: query.keyword || undefined })
    saveBlob(blob, `customers_${genKey('').slice(1)}.csv`)
    ElMessage.success('导出成功')
  } finally {
    exporting.value = false
  }
}
async function doImport(opt: any) {
  try {
    const res = await http.upload('/api/customers/import', opt.file)
    ElMessage.success(`导入完成：成功 ${res.success ?? 0} 条，失败 ${res.failed ?? 0} 条`)
    load()
  } catch {
    // 拦截器已提示
  }
}

const mergeVisible = ref(false)
const merging = ref(false)
const customerOptions = ref<any[]>([])
const mergeForm = reactive<{ sourceId: number | null; targetId: number | null }>({ sourceId: null, targetId: null })
async function openMerge() {
  customerOptions.value = await loadCustomerOptions()
  mergeForm.sourceId = null
  mergeForm.targetId = null
  mergeVisible.value = true
}
async function doMerge() {
  if (!mergeForm.sourceId || !mergeForm.targetId) {
    ElMessage.warning('请选择源客户和目标客户')
    return
  }
  if (mergeForm.sourceId === mergeForm.targetId) {
    ElMessage.warning('源客户和目标客户不能相同')
    return
  }
  try {
    await ElMessageBox.confirm('确认合并所选客户？此操作不可撤销。', '合并确认', { type: 'warning' })
  } catch {
    return
  }
  merging.value = true
  try {
    await http.post('/api/customers/merge', mergeForm)
    ElMessage.success('客户已合并')
    mergeVisible.value = false
    load()
  } finally {
    merging.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.follow-box {
  background: #f8fafc;
  border-radius: 10px;
  padding: 12px;
  margin-bottom: 12px;
}
.follow-actions {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  margin-top: 10px;
  flex-wrap: wrap;
}
.follow-item {
  padding: 10px 4px;
  border-bottom: 1px solid #f1f5f9;
}
.follow-content {
  font-size: 13.5px;
  line-height: 1.6;
  margin-bottom: 4px;
  white-space: pre-wrap;
  word-break: break-word;
}
</style>
