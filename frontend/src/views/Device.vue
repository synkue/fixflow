<template>
  <div class="page">
    <PageHeader title="设备资产" subtitle="客户设备档案、保修期限与维修历史">
      <template #actions>
        <el-button @click="catVisible = true">设备分类</el-button>
        <el-button v-if="auth.hasPerm('ast:device:create')" type="primary" @click="openCreate">
          <el-icon><Plus /></el-icon><span>新增设备</span>
        </el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="filter-bar">
        <el-input v-model="query.keyword" placeholder="设备编号/名称/品牌/型号/SN" clearable @keyup.enter="search" />
        <el-select v-model="query.customerId" placeholder="所属客户" clearable filterable>
          <el-option v-for="c in customers" :key="c.id" :label="`${c.name} ${c.phone || ''}`" :value="c.id" />
        </el-select>
        <el-select v-model="query.categoryId" placeholder="设备分类" clearable>
          <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
        <el-select v-model="query.status" placeholder="设备状态" clearable>
          <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="rows" stripe empty-text="暂无设备数据">
        <el-table-column prop="deviceNo" label="设备编号" width="110" />
        <el-table-column prop="name" label="设备名称" min-width="160" show-overflow-tooltip />
        <el-table-column prop="customerName" label="所属客户" min-width="130" show-overflow-tooltip />
        <el-table-column prop="categoryName" label="分类" width="100" />
        <el-table-column prop="brand" label="品牌" width="80" />
        <el-table-column prop="model" label="型号" width="130" show-overflow-tooltip />
        <el-table-column prop="sn" label="序列号" width="140" show-overflow-tooltip />
        <el-table-column label="保修期" width="180">
          <template #default="{ row }">{{ formatDate(row.warrantyStart) }} ~ {{ formatDate(row.warrantyEnd) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <span class="pill" :class="statusClass(row.status)">{{ statusLabel(row.status) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button v-if="auth.hasPerm('ast:device:edit')" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="auth.hasPerm('ast:device:delete')" link type="danger" @click="remove(row)">删除</el-button>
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
    <el-dialog v-model="editVisible" :title="form.id ? '编辑设备' : '新增设备'" width="680px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <div class="grid-2">
          <el-form-item label="所属客户" prop="customerId">
            <el-select v-model="form.customerId" filterable placeholder="选择客户" style="width: 100%">
              <el-option v-for="c in customers" :key="c.id" :label="`${c.name} ${c.phone || ''}`" :value="c.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="设备名称" prop="name">
            <el-input v-model="form.name" placeholder="如：格力 1.5 匹空调" />
          </el-form-item>
          <el-form-item label="设备分类">
            <el-select v-model="form.categoryId" clearable placeholder="选择分类" style="width: 100%">
              <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="品牌">
            <el-input v-model="form.brand" placeholder="品牌" />
          </el-form-item>
          <el-form-item label="型号">
            <el-input v-model="form.model" placeholder="型号" />
          </el-form-item>
          <el-form-item label="序列号">
            <el-input v-model="form.sn" placeholder="SN 序列号" />
          </el-form-item>
          <el-form-item label="安装位置">
            <el-input v-model="form.location" placeholder="安装/存放位置" />
          </el-form-item>
          <el-form-item label="设备状态">
            <el-select v-model="form.status" style="width: 100%">
              <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="购买日期">
            <el-date-picker v-model="form.purchaseDate" type="date" value-format="YYYY-MM-DD" placeholder="购买日期" style="width: 100%" />
          </el-form-item>
          <el-form-item label="安装日期">
            <el-date-picker v-model="form.installDate" type="date" value-format="YYYY-MM-DD" placeholder="安装日期" style="width: 100%" />
          </el-form-item>
          <el-form-item label="保修开始">
            <el-date-picker v-model="form.warrantyStart" type="date" value-format="YYYY-MM-DD" placeholder="保修开始日期" style="width: 100%" />
          </el-form-item>
          <el-form-item label="保修结束">
            <el-date-picker v-model="form.warrantyEnd" type="date" value-format="YYYY-MM-DD" placeholder="保修结束日期" style="width: 100%" />
          </el-form-item>
        </div>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <!-- 设备分类 -->
    <el-dialog v-model="catVisible" title="设备分类管理" width="620px" destroy-on-close>
      <div class="filter-bar">
        <el-input v-model="catForm.name" placeholder="分类名称" style="width: 160px" />
        <el-input v-model="catForm.code" placeholder="分类编码（可选）" style="width: 160px" />
        <el-button type="primary" @click="saveCategory">{{ catForm.id ? '保存修改' : '新增分类' }}</el-button>
        <el-button v-if="catForm.id" @click="resetCatForm">取消编辑</el-button>
      </div>
      <el-table :data="categories" size="small" empty-text="暂无分类">
        <el-table-column prop="name" label="分类名称" min-width="140" />
        <el-table-column prop="code" label="编码" width="120" />
        <el-table-column prop="sort" label="排序" width="70" />
        <el-table-column label="操作" width="150">
          <template #default="{ row }">
            <el-button link type="primary" @click="editCategory(row)">编辑</el-button>
            <el-button v-if="auth.hasPerm('ast:device:delete')" link type="danger" @click="removeCategory(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <!-- 详情 -->
    <el-drawer v-model="detailVisible" :title="`设备详情 - ${detail.device?.name || ''}`" size="720px" destroy-on-close>
      <div v-loading="detailLoading">
        <template v-if="detail.device">
          <div class="info-grid">
            <div class="info-item"><span class="info-label">设备编号</span><span class="mono">{{ detail.device.deviceNo }}</span></div>
            <div class="info-item"><span class="info-label">设备名称</span><span>{{ detail.device.name }}</span></div>
            <div class="info-item"><span class="info-label">所属客户</span><span>{{ detail.customer?.name || '-' }}</span></div>
            <div class="info-item"><span class="info-label">客户电话</span><span>{{ detail.customer?.phone || '-' }}</span></div>
            <div class="info-item"><span class="info-label">设备分类</span><span>{{ detail.category?.name || '-' }}</span></div>
            <div class="info-item"><span class="info-label">品牌型号</span><span>{{ detail.device.brand || '-' }} {{ detail.device.model || '' }}</span></div>
            <div class="info-item"><span class="info-label">序列号</span><span>{{ detail.device.sn || '-' }}</span></div>
            <div class="info-item"><span class="info-label">状态</span><span>{{ statusLabel(detail.device.status) }}</span></div>
            <div class="info-item"><span class="info-label">购买日期</span><span>{{ formatDate(detail.device.purchaseDate) }}</span></div>
            <div class="info-item"><span class="info-label">安装日期</span><span>{{ formatDate(detail.device.installDate) }}</span></div>
            <div class="info-item"><span class="info-label">保修期</span><span>{{ formatDate(detail.device.warrantyStart) }} ~ {{ formatDate(detail.device.warrantyEnd) }}</span></div>
            <div class="info-item"><span class="info-label">安装位置</span><span>{{ detail.device.location || '-' }}</span></div>
            <div class="info-item" style="grid-column: 1 / -1"><span class="info-label">备注</span><span>{{ detail.device.remark || '-' }}</span></div>
          </div>

          <div class="section-title">维修历史（{{ detail.histories?.length || 0 }}）</div>
          <el-table :data="detail.histories || []" size="small" empty-text="暂无维修记录">
            <el-table-column prop="orderNo" label="工单号" width="140" />
            <el-table-column prop="faultDesc" label="故障描述" min-width="160" show-overflow-tooltip />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">{{ ORDER_STATUS_MAP[row.status]?.label || row.status }}</template>
            </el-table-column>
            <el-table-column label="完成时间" width="140">
              <template #default="{ row }">{{ formatDateTime(row.completedAt) }}</template>
            </el-table-column>
          </el-table>

          <div class="section-title">关联工单（{{ detail.orders?.length || 0 }}）</div>
          <el-table :data="detail.orders || []" size="small" empty-text="暂无工单">
            <el-table-column prop="orderNo" label="工单号" width="140" />
            <el-table-column prop="faultDesc" label="故障描述" min-width="160" show-overflow-tooltip />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">{{ ORDER_STATUS_MAP[row.status]?.label || row.status }}</template>
            </el-table-column>
            <el-table-column label="创建时间" width="140">
              <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
            </el-table-column>
          </el-table>
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import { http } from '@/api/request'
import { usePaged } from '@/composables/usePaged'
import { useAuthStore } from '@/stores/auth'
import { loadCustomerOptions } from '@/api/common'
import { formatDate, formatDateTime } from '@/utils/format'
import { ORDER_STATUS_MAP } from '@/utils/constants'

const auth = useAuthStore()
const statusOptions = [
  { label: '正常', value: 'NORMAL' },
  { label: '维修中', value: 'REPAIRING' },
  { label: '停用', value: 'IDLE' },
  { label: '已报废', value: 'SCRAPPED' }
]
function statusLabel(v: string) {
  return statusOptions.find((s) => s.value === v)?.label || v || '-'
}
function statusClass(v: string) {
  if (v === 'NORMAL') return 'green'
  if (v === 'REPAIRING') return 'orange'
  if (v === 'SCRAPPED') return 'red'
  return 'gray'
}

const customers = ref<any[]>([])
const categories = ref<any[]>([])

const { query, rows, total, loading, load, search, reset, onSizeChange } = usePaged<any>((params) => http.get('/api/devices', params))

async function loadCategories() {
  try {
    categories.value = (await http.get('/api/devices/categories')) || []
  } catch {
    categories.value = []
  }
}

const editVisible = ref(false)
const saving = ref(false)
const formRef = ref<FormInstance>()
const emptyForm = () => ({
  id: null as number | null,
  customerId: null as number | null,
  name: '',
  categoryId: null as number | null,
  brand: '',
  model: '',
  sn: '',
  location: '',
  purchaseDate: '',
  installDate: '',
  warrantyStart: '',
  warrantyEnd: '',
  status: 'NORMAL',
  remark: ''
})
const form = reactive(emptyForm())
const rules: FormRules = {
  customerId: [{ required: true, message: '请选择所属客户', trigger: 'change' }],
  name: [{ required: true, message: '请输入设备名称', trigger: 'blur' }]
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
    const payload: any = { ...form }
    delete payload.id
    delete payload.customerName
    delete payload.categoryName
    delete payload.deviceNo
    delete payload.createdAt
    if (form.id) {
      await http.put(`/api/devices/${form.id}`, payload)
      ElMessage.success('设备已更新')
    } else {
      await http.post('/api/devices', payload)
      ElMessage.success('设备已创建')
    }
    editVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}
async function remove(row: any) {
  try {
    await ElMessageBox.confirm(`确定删除设备「${row.name}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  await http.delete(`/api/devices/${row.id}`)
  ElMessage.success('已删除')
  load()
}

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = reactive<Record<string, any>>({})
async function openDetail(row: any) {
  detailVisible.value = true
  detailLoading.value = true
  try {
    const data = await http.get(`/api/devices/${row.id}`)
    Object.keys(detail).forEach((k) => delete detail[k])
    Object.assign(detail, data || {})
  } finally {
    detailLoading.value = false
  }
}

const catVisible = ref(false)
const catForm = reactive<{ id: number | null; name: string; code: string }>({ id: null, name: '', code: '' })
function resetCatForm() {
  catForm.id = null
  catForm.name = ''
  catForm.code = ''
}
function editCategory(row: any) {
  catForm.id = row.id
  catForm.name = row.name
  catForm.code = row.code || ''
}
async function saveCategory() {
  if (!catForm.name.trim()) {
    ElMessage.warning('请输入分类名称')
    return
  }
  if (catForm.id) {
    await http.put(`/api/devices/categories/${catForm.id}`, { name: catForm.name, code: catForm.code, parentId: 0, sort: 0 })
    ElMessage.success('分类已更新')
  } else {
    await http.post('/api/devices/categories', { name: catForm.name, code: catForm.code, parentId: 0, sort: 0 })
    ElMessage.success('分类已新增')
  }
  resetCatForm()
  await loadCategories()
  load()
}
async function removeCategory(row: any) {
  try {
    await ElMessageBox.confirm(`确定删除分类「${row.name}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  await http.delete(`/api/devices/categories/${row.id}`)
  ElMessage.success('分类已删除')
  await loadCategories()
  load()
}

onMounted(async () => {
  customers.value = await loadCustomerOptions()
  await loadCategories()
  load()
})
</script>
