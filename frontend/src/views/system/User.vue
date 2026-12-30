<template>
  <div class="page">
    <PageHeader title="用户管理" subtitle="企业员工账号、部门归属与角色授权">
      <template #actions>
        <el-button v-if="auth.hasPerm('sys:user:manage')" type="primary" @click="openEdit()">
          <el-icon><Plus /></el-icon><span>新增用户</span>
        </el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="filter-bar">
        <el-input v-model="query.keyword" placeholder="用户名/姓名/手机号" clearable @keyup.enter="search" />
        <el-tree-select
          v-model="query.deptId"
          :data="deptTree"
          :props="{ label: 'name', children: 'children' }"
          node-key="id"
          check-strictly
          clearable
          placeholder="所属部门"
          style="width: 190px"
          @change="search"
        />
        <el-select v-model="query.status" placeholder="状态" clearable @change="search" style="width: 120px">
          <el-option label="启用" :value="1" />
          <el-option label="停用" :value="0" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="rows" stripe empty-text="暂无用户">
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="nickname" label="姓名" width="110" />
        <el-table-column prop="deptName" label="部门" width="120">
          <template #default="{ row }">{{ row.deptName || '-' }}</template>
        </el-table-column>
        <el-table-column label="角色" min-width="180">
          <template #default="{ row }">
            <span v-for="r in row.roleNames || []" :key="r" class="pill" style="margin: 2px 4px 2px 0">{{ r }}</span>
            <span v-if="!(row.roleNames || []).length" class="muted">未分配</span>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column prop="email" label="邮箱" min-width="150" show-overflow-tooltip />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <span class="pill" :class="row.status === 1 ? 'green' : 'gray'">{{ row.status === 1 ? '启用' : '停用' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="最后登录" width="145">
          <template #default="{ row }">{{ formatDateTime(row.lastLoginAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button v-if="auth.hasPerm('sys:user:manage')" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="auth.hasPerm('sys:user:manage')" link type="warning" @click="resetPwd(row)">重置密码</el-button>
            <el-button v-if="auth.hasPerm('sys:user:manage')" link type="danger" @click="remove(row)">删除</el-button>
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

    <el-dialog v-model="editVisible" :title="form.id ? '编辑用户' : '新增用户'" width="600px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <div class="grid-2">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" placeholder="登录用户名" :disabled="!!form.id" />
          </el-form-item>
          <el-form-item label="姓名" prop="nickname">
            <el-input v-model="form.nickname" placeholder="真实姓名" />
          </el-form-item>
          <el-form-item v-if="!form.id" label="初始密码">
            <el-input v-model="form.password" type="password" show-password placeholder="默认 123456" />
          </el-form-item>
          <el-form-item label="手机号">
            <el-input v-model="form.phone" placeholder="手机号" />
          </el-form-item>
          <el-form-item label="邮箱">
            <el-input v-model="form.email" placeholder="邮箱" />
          </el-form-item>
          <el-form-item label="所属部门">
            <el-tree-select
              v-model="form.deptId"
              :data="deptTree"
              :props="{ label: 'name', children: 'children' }"
              node-key="id"
              check-strictly
              clearable
              placeholder="选择部门"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status" style="width: 100%">
              <el-option label="启用" :value="1" />
              <el-option label="停用" :value="0" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="角色">
          <el-select v-model="form.roleIds" multiple placeholder="选择角色" style="width: 100%">
            <el-option v-for="r in roles" :key="r.id" :label="r.roleName" :value="r.id" />
          </el-select>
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
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import { http } from '@/api/request'
import { usePaged } from '@/composables/usePaged'
import { useAuthStore } from '@/stores/auth'
import { loadDeptOptions, loadRoleOptions } from '@/api/common'
import { formatDateTime } from '@/utils/format'

const auth = useAuthStore()
const deptTree = ref<any[]>([])
const roles = ref<any[]>([])

const { query, rows, total, loading, load, search, reset, onSizeChange } = usePaged<any>((params) => http.get('/api/system/users', params))

const editVisible = ref(false)
const saving = ref(false)
const formRef = ref<FormInstance>()
const emptyForm = () => ({
  id: null as number | null,
  username: '',
  password: '',
  nickname: '',
  phone: '',
  email: '',
  deptId: null as number | null,
  roleIds: [] as number[],
  status: 1
})
const form = reactive(emptyForm())
const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  nickname: [{ required: true, message: '请输入姓名', trigger: 'blur' }]
}

function openEdit(row?: any) {
  Object.assign(form, emptyForm())
  if (row) {
    Object.assign(form, emptyForm(), {
      id: row.id,
      username: row.username,
      nickname: row.nickname,
      phone: row.phone || '',
      email: row.email || '',
      deptId: row.deptId ?? null,
      roleIds: row.roleIds || [],
      status: row.status ?? 1
    })
  }
  editVisible.value = true
}
async function submit() {
  await formRef.value?.validate()
  saving.value = true
  try {
    const payload: any = {
      username: form.username.trim(),
      password: form.password ? form.password : undefined,
      nickname: form.nickname.trim(),
      phone: form.phone || null,
      email: form.email || null,
      deptId: form.deptId || null,
      roleIds: form.roleIds,
      status: form.status
    }
    if (form.id) {
      await http.put(`/api/system/users/${form.id}`, payload)
      ElMessage.success('用户已更新')
    } else {
      await http.post('/api/system/users', payload)
      ElMessage.success('用户已创建')
    }
    editVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}
async function resetPwd(row: any) {
  let pwd = '123456'
  try {
    const res = await ElMessageBox.prompt(`为用户「${row.nickname}」设置新密码`, '重置密码', {
      inputValue: '123456',
      inputType: 'password',
      inputValidator: (v: string) => !!(v && v.length >= 6) || '密码至少 6 位'
    })
    pwd = res.value || '123456'
  } catch {
    return
  }
  await http.post(`/api/system/users/${row.id}/reset-password`, { password: pwd })
  ElMessage.success('密码已重置')
}
async function remove(row: any) {
  try {
    await ElMessageBox.confirm(`确定删除用户「${row.nickname}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  await http.delete(`/api/system/users/${row.id}`)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  load()
  deptTree.value = await loadDeptOptions()
  roles.value = await loadRoleOptions()
})
</script>
