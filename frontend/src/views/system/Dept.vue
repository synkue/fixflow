<template>
  <div class="page">
    <PageHeader title="部门管理" subtitle="企业组织架构与部门信息维护">
      <template #actions>
        <el-button v-if="auth.hasPerm('sys:dept:manage')" type="primary" @click="openEdit()">
          <el-icon><Plus /></el-icon><span>新增部门</span>
        </el-button>
        <el-button @click="load">刷新</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <el-table v-loading="loading" :data="tree" row-key="id" :tree-props="{ children: 'children' }" default-expand-all empty-text="暂无部门">
        <el-table-column prop="name" label="部门名称" min-width="200" />
        <el-table-column prop="leader" label="负责人" width="120">
          <template #default="{ row }">{{ row.leader || '-' }}</template>
        </el-table-column>
        <el-table-column prop="phone" label="联系电话" width="140">
          <template #default="{ row }">{{ row.phone || '-' }}</template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="70" />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <span class="pill" :class="row.status === 1 ? 'green' : 'gray'">{{ row.status === 1 ? '启用' : '停用' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="150">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button v-if="auth.hasPerm('sys:dept:manage')" link type="primary" @click="openEdit(undefined, row)">新增子部门</el-button>
            <el-button v-if="auth.hasPerm('sys:dept:manage')" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="auth.hasPerm('sys:dept:manage')" link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="editVisible" :title="form.id ? '编辑部门' : '新增部门'" width="520px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="上级部门">
          <el-tree-select
            v-model="form.parentId"
            :data="parentOptions"
            :props="{ label: 'name', children: 'children' }"
            node-key="id"
            check-strictly
            placeholder="顶级部门"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="部门名称" required>
          <el-input v-model="form.name" placeholder="部门名称" />
        </el-form-item>
        <el-form-item label="负责人">
          <el-input v-model="form.leader" placeholder="部门负责人" />
        </el-form-item>
        <el-form-item label="联系电话">
          <el-input v-model="form.phone" placeholder="联系电话" />
        </el-form-item>
        <div class="grid-2">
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
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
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
import { formatDateTime } from '@/utils/format'

const auth = useAuthStore()
const tree = ref<any[]>([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    tree.value = (await http.get('/api/system/depts')) || []
  } finally {
    loading.value = false
  }
}

const parentOptions = computed(() => [{ id: 0, name: '顶级部门', children: [] }, ...tree.value])

const editVisible = ref(false)
const saving = ref(false)
const form = reactive({
  id: null as number | null,
  parentId: 0,
  name: '',
  leader: '',
  phone: '',
  sort: 10,
  status: 1
})
function openEdit(row?: any, parent?: any) {
  Object.assign(form, { id: null, parentId: 0, name: '', leader: '', phone: '', sort: 10, status: 1 })
  if (row) {
    Object.assign(form, {
      id: row.id,
      parentId: row.parentId || 0,
      name: row.name,
      leader: row.leader || '',
      phone: row.phone || '',
      sort: row.sort ?? 10,
      status: row.status ?? 1
    })
  } else if (parent) {
    form.parentId = parent.id
    form.sort = (parent.children?.length || 0) + 1
  }
  editVisible.value = true
}
async function submit() {
  if (!form.name.trim()) {
    ElMessage.warning('请输入部门名称')
    return
  }
  saving.value = true
  try {
    const payload = {
      name: form.name.trim(),
      parentId: form.parentId || 0,
      leader: form.leader || null,
      phone: form.phone || null,
      sort: form.sort ?? 0,
      status: form.status
    }
    if (form.id) {
      await http.put(`/api/system/depts/${form.id}`, payload)
      ElMessage.success('部门已更新')
    } else {
      await http.post('/api/system/depts', payload)
      ElMessage.success('部门已新增')
    }
    editVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}
async function remove(row: any) {
  try {
    await ElMessageBox.confirm(`确定删除部门「${row.name}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  await http.delete(`/api/system/depts/${row.id}`)
  ElMessage.success('已删除')
  await load()
}

onMounted(load)
</script>
