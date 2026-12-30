<template>
  <div class="page">
    <PageHeader title="角色管理" subtitle="角色与菜单/按钮权限分配、数据范围控制">
      <template #actions>
        <el-button v-if="auth.hasPerm('sys:role:manage')" type="primary" @click="openEdit()">
          <el-icon><Plus /></el-icon><span>新增角色</span>
        </el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="filter-bar">
        <el-input v-model="keyword" placeholder="角色编码/名称" clearable @keyup.enter="load" />
        <el-button type="primary" @click="load">查询</el-button>
      </div>
      <el-table v-loading="loading" :data="rows" stripe empty-text="暂无角色">
        <el-table-column prop="roleKey" label="角色编码" width="160" />
        <el-table-column prop="roleName" label="角色名称" min-width="150" />
        <el-table-column label="数据范围" width="130">
          <template #default="{ row }">{{ scopeLabel(row.dataScope) }}</template>
        </el-table-column>
        <el-table-column label="内置" width="80">
          <template #default="{ row }">
            <span class="pill" :class="row.builtIn ? 'purple' : 'gray'">{{ row.builtIn ? '内置' : '自定义' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <span class="pill" :class="row.status === 1 ? 'green' : 'gray'">{{ row.status === 1 ? '启用' : '停用' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="180" show-overflow-tooltip />
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button v-if="auth.hasPerm('sys:role:manage')" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="auth.hasPerm('sys:role:manage')" link type="danger" :disabled="!!row.builtIn" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="editVisible" :title="form.id ? '编辑角色' : '新增角色'" width="620px" top="5vh" destroy-on-close>
      <el-form label-width="90px">
        <div class="grid-2">
          <el-form-item label="角色编码" required>
            <el-input v-model="form.roleKey" placeholder="如：DISPATCHER" :disabled="!!form.builtIn" />
          </el-form-item>
          <el-form-item label="角色名称" required>
            <el-input v-model="form.roleName" placeholder="如：调度员" />
          </el-form-item>
          <el-form-item label="数据范围">
            <el-select v-model="form.dataScope" style="width: 100%">
              <el-option v-for="s in scopeOptions" :key="s.value" :label="s.label" :value="s.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status" style="width: 100%">
              <el-option label="启用" :value="1" />
              <el-option label="停用" :value="0" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="备注">
          <el-input v-model="form.remark" placeholder="角色说明" />
        </el-form-item>
        <el-form-item label="菜单权限">
          <div class="tree-box">
            <div class="tree-tools">
              <el-button size="small" @click="checkAll(true)">全选</el-button>
              <el-button size="small" @click="checkAll(false)">清空</el-button>
              <span class="muted">共 {{ menuCount }} 项</span>
            </div>
            <el-tree
              ref="treeRef"
              :data="menuTree"
              :props="{ label: 'name', children: 'children' }"
              node-key="id"
              show-checkbox
              default-expand-all
              :default-checked-keys="checkedKeys"
              :key="treeKey"
            >
              <template #default="{ data }">
                <span>{{ data.name }}</span>
                <span v-if="data.type === 'BUTTON'" class="pill gray" style="margin-left: 6px; transform: scale(0.9)">按钮</span>
                <span v-if="data.perms" class="muted mono" style="margin-left: 6px">{{ data.perms }}</span>
              </template>
            </el-tree>
          </div>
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
import { nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import { http } from '@/api/request'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const rows = ref<any[]>([])
const loading = ref(false)
const keyword = ref('')
const menuTree = ref<any[]>([])

const scopeOptions = [
  { label: '全部数据', value: 'ALL' },
  { label: '本部门及下级', value: 'DEPT_AND_CHILD' },
  { label: '仅本部门', value: 'DEPT' },
  { label: '仅本人', value: 'SELF' },
  { label: '自定义', value: 'CUSTOM' }
]
function scopeLabel(v: string) {
  return scopeOptions.find((s) => s.value === v)?.label || v || '-'
}

function countMenus(nodes: any[]): number {
  let n = 0
  for (const node of nodes || []) {
    n += 1 + countMenus(node.children || [])
  }
  return n
}
const menuCount = ref(0)

async function load() {
  loading.value = true
  try {
    rows.value = (await http.get('/api/system/roles', { keyword: keyword.value || undefined })) || []
  } finally {
    loading.value = false
  }
}
async function loadMenuTree() {
  menuTree.value = (await http.get('/api/system/roles/menu-tree')) || []
  menuCount.value = countMenus(menuTree.value)
}

const editVisible = ref(false)
const saving = ref(false)
const treeRef = ref<any>()
const treeKey = ref(0)
const checkedKeys = ref<number[]>([])
const form = reactive({
  id: null as number | null,
  roleKey: '',
  roleName: '',
  dataScope: 'SELF',
  remark: '',
  status: 1,
  builtIn: 0
})

async function openEdit(row?: any) {
  if (!menuTree.value.length) await loadMenuTree()
  if (row) {
    Object.assign(form, {
      id: row.id,
      roleKey: row.roleKey,
      roleName: row.roleName,
      dataScope: row.dataScope || 'SELF',
      remark: row.remark || '',
      status: row.status ?? 1,
      builtIn: row.builtIn || 0
    })
    checkedKeys.value = row.menuIds || []
  } else {
    Object.assign(form, { id: null, roleKey: '', roleName: '', dataScope: 'SELF', remark: '', status: 1, builtIn: 0 })
    checkedKeys.value = []
  }
  treeKey.value++
  editVisible.value = true
  await nextTick()
  if (treeRef.value) {
    treeRef.value.setCheckedKeys(checkedKeys.value)
  }
}

function checkAll(checked: boolean) {
  if (!treeRef.value) return
  if (checked) {
    const all: number[] = []
    const flat = (nodes: any[]) => {
      for (const n of nodes || []) {
        all.push(n.id)
        flat(n.children || [])
      }
    }
    flat(menuTree.value)
    treeRef.value.setCheckedKeys(all)
  } else {
    treeRef.value.setCheckedKeys([])
  }
}

async function submit() {
  if (!form.roleKey.trim() || !form.roleName.trim()) {
    ElMessage.warning('请填写角色编码和名称')
    return
  }
  const checked: number[] = treeRef.value ? treeRef.value.getCheckedKeys() : []
  const half: number[] = treeRef.value ? treeRef.value.getHalfCheckedKeys() : []
  const menuIds = Array.from(new Set([...checked, ...half]))
  saving.value = true
  try {
    const payload = {
      roleKey: form.roleKey.trim(),
      roleName: form.roleName.trim(),
      dataScope: form.dataScope,
      remark: form.remark || null,
      status: form.status,
      menuIds
    }
    if (form.id) {
      await http.put(`/api/system/roles/${form.id}`, payload)
      ElMessage.success('角色已更新，相关用户重新登录后生效')
    } else {
      await http.post('/api/system/roles', payload)
      ElMessage.success('角色已创建')
    }
    editVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row: any) {
  try {
    await ElMessageBox.confirm(`确定删除角色「${row.roleName}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  await http.delete(`/api/system/roles/${row.id}`)
  ElMessage.success('已删除')
  load()
}

onMounted(() => {
  load()
  loadMenuTree()
})
</script>

<style scoped>
.tree-box {
  width: 100%;
  border: 1px solid #e7ecf5;
  border-radius: 10px;
  padding: 10px;
  max-height: 340px;
  overflow: auto;
}
.tree-tools {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}
</style>
