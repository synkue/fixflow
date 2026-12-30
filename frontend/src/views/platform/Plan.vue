<template>
  <div class="page">
    <PageHeader title="套餐管理" subtitle="平台订阅套餐价格、额度与功能配置">
      <template #actions>
        <el-button @click="load">刷新</el-button>
        <el-button type="primary" @click="openEdit()">
          <el-icon><Plus /></el-icon><span>新增套餐</span>
        </el-button>
      </template>
    </PageHeader>

    <div class="card">
      <el-table v-loading="loading" :data="rows" stripe empty-text="暂无套餐">
        <el-table-column prop="code" label="套餐编码" width="110" />
        <el-table-column prop="name" label="套餐名称" width="140" />
        <el-table-column label="价格" width="130">
          <template #default="{ row }">{{ formatMoney(row.price) }} / {{ row.periodUnit === 'YEAR' ? '年' : '月' }}</template>
        </el-table-column>
        <el-table-column prop="userLimit" label="用户上限" width="90" />
        <el-table-column label="存储上限" width="100">
          <template #default="{ row }">{{ row.storageLimitMb }} MB</template>
        </el-table-column>
        <el-table-column label="包含功能" min-width="220">
          <template #default="{ row }">
            <span v-for="f in splitFeatures(row.features)" :key="f" class="pill" style="margin: 2px 4px 2px 0">{{ featureLabel(f) }}</span>
            <span v-if="!splitFeatures(row.features).length" class="muted">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="说明" min-width="180" show-overflow-tooltip />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <span class="pill" :class="row.status === 1 ? 'green' : 'gray'">{{ row.status === 1 ? '启用' : '停用' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="70" />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="editVisible" :title="form.id ? '编辑套餐' : '新增套餐'" width="640px" top="5vh" destroy-on-close>
      <el-form label-width="96px">
        <div class="grid-2">
          <el-form-item label="套餐编码" required>
            <el-input v-model="form.code" placeholder="如：BASIC / PRO / ENTERPRISE" />
          </el-form-item>
          <el-form-item label="套餐名称" required>
            <el-input v-model="form.name" placeholder="套餐名称" />
          </el-form-item>
          <el-form-item label="价格" required>
            <el-input-number v-model="form.price" :min="0" :precision="2" :controls="false" style="width: 100%" />
          </el-form-item>
          <el-form-item label="计费周期">
            <el-select v-model="form.periodUnit" style="width: 100%">
              <el-option label="按月" value="MONTH" />
              <el-option label="按年" value="YEAR" />
            </el-select>
          </el-form-item>
          <el-form-item label="用户上限">
            <el-input-number v-model="form.userLimit" :min="1" style="width: 100%" />
          </el-form-item>
          <el-form-item label="存储上限 MB">
            <el-input-number v-model="form.storageLimitMb" :min="0" style="width: 100%" />
          </el-form-item>
          <el-form-item label="排序">
            <el-input-number v-model="form.sort" :min="0" style="width: 100%" />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status" style="width: 100%">
              <el-option label="启用" :value="1" />
              <el-option label="停用" :value="0" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="包含功能">
          <el-checkbox-group v-model="form.featureList">
            <el-checkbox v-for="(label, key) in featureOptions" :key="key" :value="key">{{ label }}</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="套餐说明">
          <el-input v-model="form.description" type="textarea" :rows="2" placeholder="套餐适用场景与说明" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import { http } from '@/api/request'
import { formatMoney } from '@/utils/format'

const featureOptions: Record<string, string> = {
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
  if (f === 'all') return '全部功能'
  return featureOptions[f] || f
}
function splitFeatures(v: string) {
  return (v || '')
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean)
}

const rows = ref<any[]>([])
const loading = ref(false)
async function load() {
  loading.value = true
  try {
    rows.value = (await http.get('/api/platform/plans')) || []
  } finally {
    loading.value = false
  }
}

const editVisible = ref(false)
const saving = ref(false)
const form = reactive({
  id: null as number | null,
  code: '',
  name: '',
  price: 0,
  periodUnit: 'MONTH',
  userLimit: 10,
  storageLimitMb: 1024,
  featureList: [] as string[],
  description: '',
  status: 1,
  sort: 10
})
function openEdit(row?: any) {
  Object.assign(form, {
    id: null,
    code: '',
    name: '',
    price: 0,
    periodUnit: 'MONTH',
    userLimit: 10,
    storageLimitMb: 1024,
    featureList: [],
    description: '',
    status: 1,
    sort: 10
  })
  if (row) {
    Object.assign(form, {
      id: row.id,
      code: row.code,
      name: row.name,
      price: Number(row.price || 0),
      periodUnit: row.periodUnit || 'MONTH',
      userLimit: row.userLimit || 10,
      storageLimitMb: row.storageLimitMb || 0,
      featureList: splitFeatures(row.features),
      description: row.description || '',
      status: row.status ?? 1,
      sort: row.sort ?? 10
    })
  }
  editVisible.value = true
}
async function submit() {
  if (!form.code.trim() || !form.name.trim()) {
    ElMessage.warning('请填写套餐编码和名称')
    return
  }
  saving.value = true
  try {
    const payload = {
      code: form.code.trim(),
      name: form.name.trim(),
      price: form.price || 0,
      periodUnit: form.periodUnit,
      userLimit: form.userLimit || 1,
      storageLimitMb: form.storageLimitMb || 0,
      features: form.featureList.join(','),
      description: form.description || null,
      status: form.status,
      sort: form.sort ?? 0
    }
    if (form.id) {
      await http.put(`/api/platform/plans/${form.id}`, payload)
      ElMessage.success('套餐已更新')
    } else {
      await http.post('/api/platform/plans', payload)
      ElMessage.success('套餐已新增')
    }
    editVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>
