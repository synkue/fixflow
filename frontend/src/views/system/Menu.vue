<template>
  <div class="page">
    <PageHeader title="菜单管理" subtitle="系统菜单、目录与按钮权限配置">
      <template #actions>
        <el-button v-if="auth.hasPerm('sys:menu:manage')" type="primary" @click="openEdit()">
          <el-icon><Plus /></el-icon><span>新增菜单</span>
        </el-button>
        <el-button @click="toggleExpand">{{ expanded ? '收起全部' : '展开全部' }}</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <el-table
        v-if="showTable"
        v-loading="loading"
        :data="tree"
        row-key="id"
        :tree-props="{ children: 'children' }"
        :default-expand-all="expanded"
        empty-text="暂无菜单"
      >
        <el-table-column prop="name" label="菜单名称" min-width="180" />
        <el-table-column label="图标" width="70" align="center">
          <template #default="{ row }">
            <el-icon v-if="row.icon" :size="16"><component :is="row.icon" /></el-icon>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="80">
          <template #default="{ row }">
            <span class="pill" :class="typeClass(row.type)">{{ typeLabel(row.type) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="path" label="路由路径" width="170" show-overflow-tooltip />
        <el-table-column prop="component" label="组件路径" width="170" show-overflow-tooltip />
        <el-table-column prop="perms" label="权限标识" width="180" show-overflow-tooltip />
        <el-table-column prop="sort" label="排序" width="65" />
        <el-table-column label="显示" width="70">
          <template #default="{ row }">
            <span v-if="row.type !== 'BUTTON'">{{ row.visible === 0 ? '隐藏' : '显示' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="70">
          <template #default="{ row }">
            <span class="pill" :class="row.status === 1 ? 'green' : 'gray'">{{ row.status === 1 ? '启用' : '停用' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button v-if="auth.hasPerm('sys:menu:manage') && row.type !== 'BUTTON'" link type="primary" @click="openEdit(undefined, row)">新增子项</el-button>
            <el-button v-if="auth.hasPerm('sys:menu:manage')" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="auth.hasPerm('sys:menu:manage')" link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="editVisible" :title="form.id ? '编辑菜单' : '新增菜单'" width="620px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="上级菜单">
          <el-tree-select
            v-model="form.parentId"
            :data="parentOptions"
            :props="{ label: 'name', children: 'children' }"
            node-key="id"
            check-strictly
            placeholder="顶级菜单"
            style="width: 100%"
          />
        </el-form-item>
        <div class="grid-2">
          <el-form-item label="菜单名称" required>
            <el-input v-model="form.name" placeholder="菜单名称" />
          </el-form-item>
          <el-form-item label="菜单类型" required>
            <el-select v-model="form.type" style="width: 100%">
              <el-option label="目录" value="DIR" />
              <el-option label="菜单" value="MENU" />
              <el-option label="按钮" value="BUTTON" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="form.type !== 'BUTTON'" label="路由路径">
            <el-input v-model="form.path" placeholder="如：/work-order" />
          </el-form-item>
          <el-form-item v-if="form.type === 'MENU'" label="组件路径">
            <el-input v-model="form.component" placeholder="如：workorder/index" />
          </el-form-item>
          <el-form-item v-if="form.type !== 'DIR'" label="权限标识">
            <el-input v-model="form.perms" placeholder="如：wko:order:list" />
          </el-form-item>
          <el-form-item v-if="form.type !== 'BUTTON'" label="图标">
            <el-input v-model="form.icon" placeholder="Element Plus 图标名，如 Tickets" />
          </el-form-item>
          <el-form-item label="排序">
            <el-input-number v-model="form.sort" :min="0" style="width: 100%" />
          </el-form-item>
          <el-form-item v-if="form.type !== 'BUTTON'" label="是否显示">
            <el-select v-model="form.visible" style="width: 100%">
              <el-option label="显示" :value="1" />
              <el-option label="隐藏" :value="0" />
            </el-select>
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
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import { http } from '@/api/request'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const tree = ref<any[]>([])
const loading = ref(false)
const expanded = ref(false)
const showTable = ref(true)

function typeLabel(t: string) {
  return t === 'DIR' ? '目录' : t === 'MENU' ? '菜单' : '按钮'
}
function typeClass(t: string) {
  return t === 'DIR' ? 'purple' : t === 'MENU' ? '' : 'gray'
}

async function load() {
  loading.value = true
  try {
    tree.value = (await http.get('/api/system/menus')) || []
  } finally {
    loading.value = false
  }
}
async function toggleExpand() {
  expanded.value = !expanded.value
  showTable.value = false
  await nextTick()
  showTable.value = true
}

const parentOptions = computed(() => [{ id: 0, name: '顶级菜单', children: [] }, ...tree.value])

const editVisible = ref(false)
const saving = ref(false)
const emptyForm = () => ({
  id: null as number | null,
  parentId: 0,
  name: '',
  type: 'MENU',
  path: '',
  component: '',
  perms: '',
  icon: '',
  sort: 10,
  visible: 1,
  status: 1
})
const form = reactive(emptyForm())

function openEdit(row?: any, parent?: any) {
  Object.assign(form, emptyForm())
  if (row) {
    Object.assign(form, emptyForm(), {
      id: row.id,
      parentId: row.parentId || 0,
      name: row.name,
      type: row.type,
      path: row.path || '',
      component: row.component || '',
      perms: row.perms || '',
      icon: row.icon || '',
      sort: row.sort ?? 10,
      visible: row.visible ?? 1,
      status: row.status ?? 1
    })
  } else if (parent) {
    form.parentId = parent.id
    form.type = 'MENU'
    form.sort = (parent.children?.length || 0) + 1
  }
  editVisible.value = true
}
async function submit() {
  if (!form.name.trim()) {
    ElMessage.warning('请输入菜单名称')
    return
  }
  saving.value = true
  try {
    const payload = {
      name: form.name.trim(),
      parentId: form.parentId || 0,
      path: form.path || null,
      component: form.component || null,
      perms: form.perms || null,
      type: form.type,
      icon: form.icon || null,
      sort: form.sort ?? 0,
      visible: form.visible,
      status: form.status
    }
    if (form.id) {
      await http.put(`/api/system/menus/${form.id}`, payload)
      ElMessage.success('菜单已更新，重新登录后菜单生效')
    } else {
      await http.post('/api/system/menus', payload)
      ElMessage.success('菜单已新增')
    }
    editVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}
async function remove(row: any) {
  try {
    await ElMessageBox.confirm(`确定删除「${row.name}」吗？存在子菜单时无法删除。`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  await http.delete(`/api/system/menus/${row.id}`)
  ElMessage.success('已删除')
  await load()
}

onMounted(load)
</script>
