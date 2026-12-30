<template>
  <div class="page">
    <PageHeader title="字典管理" subtitle="系统字典类型与字典项维护" />

    <div class="dict-layout">
      <div class="card">
        <div class="section-title" style="margin-top: 0">
          字典类型
          <el-button v-if="auth.hasPerm('sys:dict:manage')" type="primary" size="small" link @click="openType()">+ 新增类型</el-button>
        </div>
        <el-table
          v-loading="typeLoading"
          :data="types"
          size="small"
          highlight-current-row
          empty-text="暂无字典类型"
          @current-change="onSelectType"
        >
          <el-table-column prop="dictName" label="名称" min-width="110" />
          <el-table-column prop="dictType" label="类型编码" min-width="120" show-overflow-tooltip />
          <el-table-column label="操作" width="110">
            <template #default="{ row }">
              <el-button v-if="auth.hasPerm('sys:dict:manage')" link type="primary" @click.stop="openType(row)">编辑</el-button>
              <el-button v-if="isSuper" link type="danger" @click.stop="removeType(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="card">
        <div class="section-title" style="margin-top: 0">
          <template v-if="currentType">
            字典项 · {{ currentType.dictName }}
            <span class="mono muted">{{ currentType.dictType }}</span>
            <el-button v-if="auth.hasPerm('sys:dict:manage')" type="primary" size="small" link @click="openData()">+ 新增字典项</el-button>
          </template>
          <template v-else>字典项</template>
        </div>
        <div v-if="!currentType" class="empty-box">请先在左侧选择字典类型</div>
        <el-table v-else v-loading="dataLoading" :data="dataList" size="small" empty-text="该类型下暂无字典项">
          <el-table-column prop="label" label="显示名称" min-width="130" />
          <el-table-column prop="value" label="字典值" min-width="130" />
          <el-table-column label="样式" width="110">
            <template #default="{ row }">
              <el-tag v-if="row.color" size="small" :type="(row.color as any)">{{ row.label }}</el-tag>
              <span v-else>{{ row.color || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="sort" label="排序" width="70" />
          <el-table-column label="状态" width="80">
            <template #default="{ row }">
              <span class="pill" :class="row.status === 1 ? 'green' : 'gray'">{{ row.status === 1 ? '启用' : '停用' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="130">
            <template #default="{ row }">
              <el-button v-if="auth.hasPerm('sys:dict:manage')" link type="primary" @click="openData(row)">编辑</el-button>
              <el-button v-if="auth.hasPerm('sys:dict:manage')" link type="danger" @click="removeData(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>

    <!-- 字典类型 -->
    <el-dialog v-model="typeVisible" :title="typeForm.id ? '编辑字典类型' : '新增字典类型'" width="480px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="类型编码" required>
          <el-input v-model="typeForm.dictType" placeholder="如：order_status" :disabled="!!typeForm.id" />
        </el-form-item>
        <el-form-item label="类型名称" required>
          <el-input v-model="typeForm.dictName" placeholder="如：工单状态" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="typeForm.remark" type="textarea" :rows="2" placeholder="备注" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="typeForm.status" style="width: 100%">
            <el-option label="启用" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="typeVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveType">保存</el-button>
      </template>
    </el-dialog>

    <!-- 字典项 -->
    <el-dialog v-model="dataVisible" :title="dataForm.id ? '编辑字典项' : '新增字典项'" width="480px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="字典类型">
          <span class="mono">{{ currentType?.dictType }}</span>
        </el-form-item>
        <el-form-item label="显示名称" required>
          <el-input v-model="dataForm.label" placeholder="显示名称" />
        </el-form-item>
        <el-form-item label="字典值" required>
          <el-input v-model="dataForm.value" placeholder="字典值" />
        </el-form-item>
        <el-form-item label="标签样式">
          <el-select v-model="dataForm.color" clearable placeholder="无" style="width: 100%">
            <el-option label="primary" value="primary" />
            <el-option label="success" value="success" />
            <el-option label="warning" value="warning" />
            <el-option label="danger" value="danger" />
            <el-option label="info" value="info" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="dataForm.sort" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="dataForm.status" style="width: 100%">
            <el-option label="启用" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dataVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveData">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import { http } from '@/api/request'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const isSuper = computed(() => auth.roles.includes('SUPER_ADMIN'))

const types = ref<any[]>([])
const typeLoading = ref(false)
const currentType = ref<any>(null)
const dataList = ref<any[]>([])
const dataLoading = ref(false)
const saving = ref(false)

async function loadTypes() {
  typeLoading.value = true
  try {
    types.value = (await http.get('/api/system/dicts/types')) || []
    if (currentType.value) {
      const found = types.value.find((t) => t.id === currentType.value.id)
      if (found) currentType.value = found
    }
  } finally {
    typeLoading.value = false
  }
}
async function loadData() {
  if (!currentType.value) return
  dataLoading.value = true
  try {
    dataList.value = (await http.get(`/api/system/dicts/data/${currentType.value.dictType}`)) || []
  } finally {
    dataLoading.value = false
  }
}
function onSelectType(row: any) {
  currentType.value = row
  loadData()
}

// 类型
const typeVisible = ref(false)
const typeForm = reactive({ id: null as number | null, dictType: '', dictName: '', remark: '', status: 1 })
function openType(row?: any) {
  Object.assign(typeForm, { id: null, dictType: '', dictName: '', remark: '', status: 1 })
  if (row) Object.assign(typeForm, { id: row.id, dictType: row.dictType, dictName: row.dictName, remark: row.remark || '', status: row.status ?? 1 })
  typeVisible.value = true
}
async function saveType() {
  if (!typeForm.dictType.trim() || !typeForm.dictName.trim()) {
    ElMessage.warning('请填写类型编码和名称')
    return
  }
  saving.value = true
  try {
    const payload: any = { dictType: typeForm.dictType.trim(), dictName: typeForm.dictName.trim(), remark: typeForm.remark || null, status: typeForm.status }
    if (typeForm.id) {
      await http.put(`/api/system/dicts/types/${typeForm.id}`, payload)
      ElMessage.success('字典类型已更新')
    } else {
      await http.post('/api/system/dicts/types', payload)
      ElMessage.success('字典类型已新增')
    }
    typeVisible.value = false
    await loadTypes()
  } finally {
    saving.value = false
  }
}
async function removeType(row: any) {
  try {
    await ElMessageBox.confirm(`确定删除字典类型「${row.dictName}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  await http.delete(`/api/system/dicts/types/${row.id}`)
  ElMessage.success('已删除')
  if (currentType.value?.id === row.id) {
    currentType.value = null
    dataList.value = []
  }
  await loadTypes()
}

// 字典项
const dataVisible = ref(false)
const dataForm = reactive({ id: null as number | null, label: '', value: '', color: '', sort: 0, status: 1 })
function openData(row?: any) {
  Object.assign(dataForm, { id: null, label: '', value: '', color: '', sort: 0, status: 1 })
  if (row) Object.assign(dataForm, { id: row.id, label: row.label, value: row.value, color: row.color || '', sort: row.sort ?? 0, status: row.status ?? 1 })
  dataVisible.value = true
}
async function saveData() {
  if (!currentType.value) return
  if (!dataForm.label.trim() || !dataForm.value.trim()) {
    ElMessage.warning('请填写显示名称和字典值')
    return
  }
  saving.value = true
  try {
    const payload: any = {
      dictType: currentType.value.dictType,
      label: dataForm.label.trim(),
      value: dataForm.value.trim(),
      color: dataForm.color || null,
      sort: dataForm.sort ?? 0,
      status: dataForm.status
    }
    if (dataForm.id) {
      await http.put(`/api/system/dicts/data/${dataForm.id}`, payload)
      ElMessage.success('字典项已更新')
    } else {
      await http.post('/api/system/dicts/data', payload)
      ElMessage.success('字典项已新增')
    }
    dataVisible.value = false
    await loadData()
  } finally {
    saving.value = false
  }
}
async function removeData(row: any) {
  try {
    await ElMessageBox.confirm(`确定删除字典项「${row.label}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  await http.delete(`/api/system/dicts/data/${row.id}`)
  ElMessage.success('已删除')
  await loadData()
}

onMounted(async () => {
  await loadTypes()
  if (types.value.length) {
    currentType.value = types.value[0]
    await loadData()
  }
})
</script>

<style scoped>
.dict-layout {
  display: grid;
  grid-template-columns: 420px minmax(0, 1fr);
  gap: 16px;
  align-items: start;
}
@media (max-width: 992px) {
  .dict-layout {
    grid-template-columns: 1fr;
  }
}
</style>
