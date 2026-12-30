<template>
  <div class="page">
    <PageHeader title="配件库存" subtitle="多仓库库存台账、配件档案、出入库/退料/报损/调拨/盘点与库存流水">
      <template #actions>
        <el-button v-if="auth.hasPerm('inv:stock:in')" @click="openOp('IN')">入库</el-button>
        <el-button v-if="auth.hasPerm('inv:stock:out')" type="primary" @click="openOp('OUT')">出库/领料</el-button>
        <el-button v-if="auth.hasPerm('inv:stock:transfer')" @click="openOp('TRANSFER')">调拨</el-button>
        <el-button v-if="auth.hasPerm('inv:stock:check')" @click="openOp('CHECK')">盘点</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <el-tabs v-model="tab" @tab-change="onTabChange">
        <!-- 库存总览 -->
        <el-tab-pane label="库存总览" name="stocks">
          <div class="filter-bar">
            <el-input v-model="stockQuery.keyword" placeholder="配件编号/名称/规格" clearable @keyup.enter="loadStocks" style="width: 220px" />
            <el-select v-model="stockQuery.warehouseId" placeholder="仓库" clearable style="width: 160px" @change="loadStocks">
              <el-option v-for="w in warehouses" :key="w.id" :label="w.name" :value="w.id" />
            </el-select>
            <el-switch v-model="stockQuery.onlyWarning" active-text="只看预警" @change="loadStocks" />
            <el-button type="primary" @click="loadStocks">查询</el-button>
          </div>
          <el-table v-loading="stockLoading" :data="stocks" stripe empty-text="暂无库存数据">
            <el-table-column prop="materialNo" label="配件编号" width="120" />
            <el-table-column prop="materialName" label="配件名称" min-width="150" show-overflow-tooltip />
            <el-table-column prop="spec" label="规格" width="130" show-overflow-tooltip />
            <el-table-column prop="warehouseName" label="仓库" width="120" />
            <el-table-column label="库存" width="90">
              <template #default="{ row }">
                <b :class="{ 'text-danger': row.warning }">{{ row.quantity }}</b> <span class="muted">{{ row.unit || '' }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="safetyStock" label="安全库存" width="90" />
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <span class="pill" :class="row.warning ? 'red' : 'green'">{{ row.warning ? '偏低' : '正常' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="参考进价" width="100">
              <template #default="{ row }">{{ formatMoney(row.purchasePrice) }}</template>
            </el-table-column>
            <el-table-column label="参考售价" width="100">
              <template #default="{ row }">{{ formatMoney(row.salePrice) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="200" fixed="right">
              <template #default="{ row }">
                <el-button v-if="auth.hasPerm('inv:stock:in')" link type="primary" @click="openOp('IN', row)">入库</el-button>
                <el-button v-if="auth.hasPerm('inv:stock:out')" link type="primary" @click="openOp('OUT', row)">出库</el-button>
                <el-button v-if="auth.hasPerm('inv:stock:return')" link type="primary" @click="openOp('RETURN', row)">退料</el-button>
                <el-button v-if="auth.hasPerm('inv:stock:damage')" link type="danger" @click="openOp('DAMAGE', row)">报损</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- 配件档案 -->
        <el-tab-pane label="配件档案" name="materials">
          <div class="filter-bar">
            <el-input v-model="matQuery.keyword" placeholder="配件编号/名称" clearable @keyup.enter="matSearch" />
            <el-select v-model="matQuery.categoryId" placeholder="配件分类" clearable @change="matSearch">
              <el-option v-for="c in materialCategories" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
            <el-button type="primary" @click="matSearch">查询</el-button>
            <el-button @click="matReset">重置</el-button>
            <el-button v-if="auth.hasPerm('inv:material:manage')" type="primary" plain @click="openMaterial()">新增配件</el-button>
          </div>
          <el-table v-loading="matLoading" :data="matRows" stripe empty-text="暂无配件">
            <el-table-column prop="materialNo" label="配件编号" width="120" />
            <el-table-column prop="name" label="配件名称" min-width="150" show-overflow-tooltip />
            <el-table-column label="分类" width="110">
              <template #default="{ row }">{{ categoryName(row.categoryId) }}</template>
            </el-table-column>
            <el-table-column prop="brand" label="品牌" width="90" />
            <el-table-column prop="spec" label="规格" width="120" show-overflow-tooltip />
            <el-table-column prop="unit" label="单位" width="60" />
            <el-table-column label="安全库存" width="90">
              <template #default="{ row }">{{ row.safetyStock }}</template>
            </el-table-column>
            <el-table-column label="进价/售价" width="150">
              <template #default="{ row }">{{ formatMoney(row.purchasePrice) }} / {{ formatMoney(row.salePrice) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="140" fixed="right">
              <template #default="{ row }">
                <el-button v-if="auth.hasPerm('inv:material:manage')" link type="primary" @click="openMaterial(row)">编辑</el-button>
                <el-button v-if="auth.hasPerm('inv:material:manage')" link type="danger" @click="removeMaterial(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pagination-bar">
            <el-pagination
              v-model:current-page="matQuery.current"
              v-model:page-size="matQuery.size"
              :total="matTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              @current-change="matLoad"
              @size-change="matOnSizeChange"
            />
          </div>
        </el-tab-pane>

        <!-- 库存流水 -->
        <el-tab-pane label="库存流水" name="logs">
          <div class="filter-bar">
            <el-select v-model="logQuery.type" placeholder="业务类型" clearable style="width: 140px" @change="logSearch">
              <el-option v-for="t in STOCK_LOG_TYPES" :key="t.value" :label="t.label" :value="t.value" />
            </el-select>
            <el-select v-model="logQuery.warehouseId" placeholder="仓库" clearable style="width: 150px" @change="logSearch">
              <el-option v-for="w in warehouses" :key="w.id" :label="w.name" :value="w.id" />
            </el-select>
            <el-select v-model="logQuery.materialId" placeholder="配件" clearable filterable style="width: 200px" @change="logSearch">
              <el-option v-for="m in materials" :key="m.id" :label="`${m.name} ${m.spec || ''}`" :value="m.id" />
            </el-select>
            <el-button type="primary" @click="logSearch">查询</el-button>
            <el-button @click="logReset">重置</el-button>
          </div>
          <el-table v-loading="logLoading" :data="logRows" stripe empty-text="暂无流水记录">
            <el-table-column label="时间" width="145">
              <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
            </el-table-column>
            <el-table-column label="类型" width="95">
              <template #default="{ row }">
                <span class="pill" :class="logTypeClass(row.type)">{{ logTypeLabel(row.type) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="配件" min-width="140" show-overflow-tooltip>
              <template #default="{ row }">{{ matName(row.materialId) }}</template>
            </el-table-column>
            <el-table-column label="仓库" width="110">
              <template #default="{ row }">{{ whName(row.warehouseId) }}</template>
            </el-table-column>
            <el-table-column prop="quantity" label="数量" width="75" />
            <el-table-column label="变动前→后" width="110">
              <template #default="{ row }">{{ row.beforeQty }} → {{ row.afterQty }}</template>
            </el-table-column>
            <el-table-column label="关联工单" width="100">
              <template #default="{ row }">{{ row.orderId ? `#${row.orderId}` : '-' }}</template>
            </el-table-column>
            <el-table-column prop="refNo" label="单据号" width="120" show-overflow-tooltip />
            <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
          </el-table>
          <div class="pagination-bar">
            <el-pagination
              v-model:current-page="logQuery.current"
              v-model:page-size="logQuery.size"
              :total="logTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              @current-change="logLoad"
              @size-change="logOnSizeChange"
            />
          </div>
        </el-tab-pane>

        <!-- 基础数据 -->
        <el-tab-pane label="基础数据" name="base">
          <el-tabs v-model="baseTab">
            <el-tab-pane label="仓库" name="warehouses">
              <div class="filter-bar">
                <el-button v-if="auth.hasPerm('inv:stock:in') || auth.hasPerm('inv:material:manage')" type="primary" @click="openWarehouse()">新增仓库</el-button>
              </div>
              <el-table :data="warehouses" size="small" empty-text="暂无仓库">
                <el-table-column prop="name" label="仓库名称" min-width="140" />
                <el-table-column prop="code" label="编码" width="110" />
                <el-table-column prop="address" label="地址" min-width="180" show-overflow-tooltip />
                <el-table-column prop="contact" label="联系人" width="110" />
                <el-table-column label="操作" width="100">
                  <template #default="{ row }">
                    <el-button link type="primary" @click="openWarehouse(row)">编辑</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </el-tab-pane>
            <el-tab-pane label="供应商" name="suppliers">
              <div class="filter-bar">
                <el-button v-if="auth.hasPerm('inv:stock:in') || auth.hasPerm('inv:material:manage')" type="primary" @click="openSupplier()">新增供应商</el-button>
              </div>
              <el-table :data="suppliers" size="small" empty-text="暂无供应商">
                <el-table-column prop="name" label="供应商名称" min-width="160" />
                <el-table-column prop="contact" label="联系人" width="100" />
                <el-table-column prop="phone" label="电话" width="130" />
                <el-table-column prop="address" label="地址" min-width="180" show-overflow-tooltip />
                <el-table-column label="操作" width="90">
                  <template #default="{ row }">
                    <el-button link type="primary" @click="openSupplier(row)">编辑</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </el-tab-pane>
            <el-tab-pane label="配件分类" name="categories">
              <div class="filter-bar">
                <el-input v-model="catForm.name" placeholder="分类名称" style="width: 180px" />
                <el-button v-if="auth.hasPerm('inv:material:manage')" type="primary" @click="addCategory">新增分类</el-button>
              </div>
              <el-table :data="materialCategories" size="small" empty-text="暂无分类">
                <el-table-column prop="name" label="分类名称" min-width="160" />
                <el-table-column prop="sort" label="排序" width="90" />
              </el-table>
            </el-tab-pane>
          </el-tabs>
        </el-tab-pane>
      </el-tabs>
    </div>

    <!-- 库存操作 -->
    <el-dialog v-model="opVisible" :title="opTitle" width="560px" destroy-on-close>
      <el-form label-width="96px">
        <el-form-item label="配件" required>
          <el-select v-model="opForm.materialId" filterable placeholder="选择配件" style="width: 100%" @change="onOpMaterial">
            <el-option v-for="m in materials" :key="m.id" :label="`${m.materialNo} ${m.name} ${m.spec || ''}`" :value="m.id" />
          </el-select>
        </el-form-item>
        <template v-if="opMode === 'TRANSFER'">
          <el-form-item label="调出仓库" required>
            <el-select v-model="opForm.fromWarehouseId" placeholder="选择调出仓库" style="width: 100%">
              <el-option v-for="w in warehouses" :key="w.id" :label="w.name" :value="w.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="调入仓库" required>
            <el-select v-model="opForm.toWarehouseId" placeholder="选择调入仓库" style="width: 100%">
              <el-option v-for="w in warehouses" :key="w.id" :label="w.name" :value="w.id" />
            </el-select>
          </el-form-item>
        </template>
        <el-form-item v-else label="仓库" required>
          <el-select v-model="opForm.warehouseId" placeholder="选择仓库" style="width: 100%">
            <el-option v-for="w in warehouses" :key="w.id" :label="w.name" :value="w.id" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="opMode === 'CHECK'" label="实盘数量" required>
          <el-input-number v-model="opForm.actualQuantity" :min="0" :precision="0" style="width: 100%" />
        </el-form-item>
        <el-form-item v-else label="数量" required>
          <el-input-number v-model="opForm.quantity" :min="1" :precision="0" style="width: 100%" />
        </el-form-item>
        <el-form-item v-if="opMode === 'IN'" label="入库单价">
          <el-input-number v-model="opForm.unitCost" :min="0" :precision="2" :controls="false" style="width: 100%" />
        </el-form-item>
        <el-form-item v-if="['OUT', 'RETURN', 'DAMAGE'].includes(opMode)" label="关联工单">
          <el-select v-model="opForm.orderId" filterable clearable placeholder="选择工单（可选）" style="width: 100%">
            <el-option v-for="o in activeOrders" :key="o.id" :label="`${o.orderNo} ${o.customerName || ''}`" :value="o.id" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="opMode !== 'CHECK' && opMode !== 'TRANSFER'" label="单据号">
          <el-input v-model="opForm.refNo" placeholder="采购单号 / 领料单号等" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="opForm.remark" type="textarea" :rows="2" placeholder="备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="opVisible = false">取消</el-button>
        <el-button type="primary" :loading="opSaving" @click="submitOp">确认{{ opTitle }}</el-button>
      </template>
    </el-dialog>

    <!-- 配件档案 -->
    <el-dialog v-model="matVisible" :title="materialForm.id ? '编辑配件' : '新增配件'" width="680px" destroy-on-close>
      <el-form label-width="90px">
        <div class="grid-2">
          <el-form-item label="配件编号" required>
            <el-input v-model="materialForm.materialNo" placeholder="如：MAT-0001" />
          </el-form-item>
          <el-form-item label="配件名称" required>
            <el-input v-model="materialForm.name" placeholder="配件名称" />
          </el-form-item>
          <el-form-item label="配件分类">
            <el-select v-model="materialForm.categoryId" clearable placeholder="选择分类" style="width: 100%">
              <el-option v-for="c in materialCategories" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="供应商">
            <el-select v-model="materialForm.supplierId" clearable placeholder="选择供应商" style="width: 100%">
              <el-option v-for="s in suppliers" :key="s.id" :label="s.name" :value="s.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="品牌">
            <el-input v-model="materialForm.brand" placeholder="品牌" />
          </el-form-item>
          <el-form-item label="型号">
            <el-input v-model="materialForm.model" placeholder="型号" />
          </el-form-item>
          <el-form-item label="规格">
            <el-input v-model="materialForm.spec" placeholder="规格描述" />
          </el-form-item>
          <el-form-item label="单位">
            <el-input v-model="materialForm.unit" placeholder="如：个 / 米 / 套" />
          </el-form-item>
          <el-form-item label="参考进价">
            <el-input-number v-model="materialForm.purchasePrice" :min="0" :precision="2" :controls="false" style="width: 100%" />
          </el-form-item>
          <el-form-item label="参考售价">
            <el-input-number v-model="materialForm.salePrice" :min="0" :precision="2" :controls="false" style="width: 100%" />
          </el-form-item>
          <el-form-item label="安全库存" required>
            <el-input-number v-model="materialForm.safetyStock" :min="0" :precision="0" style="width: 100%" />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="materialForm.status" style="width: 100%">
              <el-option label="启用" :value="1" />
              <el-option label="停用" :value="0" />
            </el-select>
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="matVisible = false">取消</el-button>
        <el-button type="primary" :loading="matSaving" @click="saveMaterial">保存</el-button>
      </template>
    </el-dialog>

    <!-- 仓库/供应商 -->
    <el-dialog v-model="baseVisible" :title="baseType === 'warehouse' ? '仓库' : '供应商'" width="480px" destroy-on-close>
      <el-form label-width="80px">
        <template v-if="baseType === 'warehouse'">
          <el-form-item label="名称" required><el-input v-model="warehouseForm.name" /></el-form-item>
          <el-form-item label="编码" required><el-input v-model="warehouseForm.code" /></el-form-item>
          <el-form-item label="地址"><el-input v-model="warehouseForm.address" /></el-form-item>
          <el-form-item label="联系人"><el-input v-model="warehouseForm.contact" /></el-form-item>
        </template>
        <template v-else>
          <el-form-item label="名称" required><el-input v-model="supplierForm.name" /></el-form-item>
          <el-form-item label="联系人"><el-input v-model="supplierForm.contact" /></el-form-item>
          <el-form-item label="电话"><el-input v-model="supplierForm.phone" /></el-form-item>
          <el-form-item label="地址"><el-input v-model="supplierForm.address" /></el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="baseVisible = false">取消</el-button>
        <el-button type="primary" :loading="baseSaving" @click="saveBase">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import { http } from '@/api/request'
import { usePaged } from '@/composables/usePaged'
import { useAuthStore } from '@/stores/auth'
import { loadActiveOrders } from '@/api/common'
import { formatDateTime, formatMoney } from '@/utils/format'
import { STOCK_LOG_TYPES } from '@/utils/constants'

const auth = useAuthStore()
const tab = ref('stocks')
const baseTab = ref('warehouses')

// ---------- 基础数据 ----------
const warehouses = ref<any[]>([])
const suppliers = ref<any[]>([])
const materialCategories = ref<any[]>([])
const materials = ref<any[]>([])

async function loadBase() {
  const [w, s, c] = await Promise.all([
    http.get('/api/inventory/warehouses').catch(() => []),
    http.get('/api/inventory/suppliers').catch(() => []),
    http.get('/api/inventory/material-categories').catch(() => [])
  ])
  warehouses.value = w || []
  suppliers.value = s || []
  materialCategories.value = c || []
}
async function loadMaterials() {
  try {
    const res = await http.get('/api/inventory/materials', { current: 1, size: 500 })
    materials.value = res.records || []
  } catch {
    materials.value = []
  }
}
function matName(id: any) {
  const m = materials.value.find((x) => x.id === id)
  return m ? `${m.name}${m.spec ? ' ' + m.spec : ''}` : `配件#${id}`
}
function whName(id: any) {
  return warehouses.value.find((x) => x.id === id)?.name || `仓库#${id}`
}
function categoryName(id: any) {
  return materialCategories.value.find((x) => x.id === id)?.name || '-'
}

// ---------- 库存总览 ----------
const stockLoading = ref(false)
const stocks = ref<any[]>([])
const stockQuery = reactive<{ keyword: string; warehouseId: number | null; onlyWarning: boolean }>({ keyword: '', warehouseId: null, onlyWarning: false })
async function loadStocks() {
  stockLoading.value = true
  try {
    const params: any = {}
    if (stockQuery.keyword) params.keyword = stockQuery.keyword
    if (stockQuery.warehouseId) params.warehouseId = stockQuery.warehouseId
    if (stockQuery.onlyWarning) params.onlyWarning = true
    stocks.value = (await http.get('/api/inventory/stocks', params)) || []
  } finally {
    stockLoading.value = false
  }
}

// ---------- 配件档案 ----------
const {
  query: matQuery,
  rows: matRows,
  total: matTotal,
  loading: matLoading,
  load: matLoad,
  search: matSearch,
  reset: matReset,
  onSizeChange: matOnSizeChange
} = usePaged<any>((params) => http.get('/api/inventory/materials', params))

const matVisible = ref(false)
const matSaving = ref(false)
const emptyMaterial = () => ({
  id: null as number | null,
  materialNo: '',
  name: '',
  categoryId: null as number | null,
  brand: '',
  model: '',
  spec: '',
  unit: '个',
  purchasePrice: 0,
  salePrice: 0,
  safetyStock: 5,
  supplierId: null as number | null,
  status: 1
})
const materialForm = reactive(emptyMaterial())
function openMaterial(row?: any) {
  Object.assign(materialForm, emptyMaterial())
  if (row) Object.assign(materialForm, row)
  matVisible.value = true
}
async function saveMaterial() {
  if (!materialForm.materialNo.trim() || !materialForm.name.trim()) {
    ElMessage.warning('请填写配件编号和名称')
    return
  }
  matSaving.value = true
  try {
    const payload: any = { ...materialForm }
    delete payload.id
    if (materialForm.id) {
      await http.put(`/api/inventory/materials/${materialForm.id}`, payload)
      ElMessage.success('配件已更新')
    } else {
      await http.post('/api/inventory/materials', payload)
      ElMessage.success('配件已新增')
    }
    matVisible.value = false
    await Promise.all([matLoad(), loadMaterials(), loadStocks()])
  } finally {
    matSaving.value = false
  }
}
async function removeMaterial(row: any) {
  try {
    await ElMessageBox.confirm(`确定删除配件「${row.name}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  await http.delete(`/api/inventory/materials/${row.id}`)
  ElMessage.success('已删除')
  await Promise.all([matLoad(), loadMaterials(), loadStocks()])
}

// ---------- 流水 ----------
const {
  query: logQuery,
  rows: logRows,
  total: logTotal,
  loading: logLoading,
  load: logLoad,
  search: logSearch,
  reset: logReset,
  onSizeChange: logOnSizeChange
} = usePaged<any>((params) => http.get('/api/inventory/logs', params))
function logTypeLabel(v: string) {
  return STOCK_LOG_TYPES.find((t) => t.value === v)?.label || v
}
function logTypeClass(v: string) {
  if (v === 'IN' || v === 'RETURN' || v === 'TRANSFER_IN') return 'green'
  if (v === 'OUT' || v === 'DAMAGE' || v === 'TRANSFER_OUT') return 'red'
  return 'orange'
}

// ---------- 库存操作 ----------
type OpMode = 'IN' | 'OUT' | 'RETURN' | 'DAMAGE' | 'TRANSFER' | 'CHECK'
const opTitles: Record<OpMode, string> = {
  IN: '入库',
  OUT: '出库/领料',
  RETURN: '退料',
  DAMAGE: '报损',
  TRANSFER: '调拨',
  CHECK: '盘点'
}
const opMode = ref<OpMode>('IN')
const opVisible = ref(false)
const opSaving = ref(false)
const activeOrders = ref<any[]>([])
const opForm = reactive({
  materialId: null as number | null,
  warehouseId: null as number | null,
  fromWarehouseId: null as number | null,
  toWarehouseId: null as number | null,
  quantity: 1,
  actualQuantity: 0,
  unitCost: undefined as number | undefined,
  orderId: null as number | null,
  refNo: '',
  remark: ''
})
const opTitle = computed(() => opTitles[opMode.value])
function onOpMaterial() {
  const m = materials.value.find((x) => x.id === opForm.materialId)
  if (m && opMode.value === 'IN') opForm.unitCost = Number(m.purchasePrice || 0)
}
async function openOp(mode: OpMode, row?: any) {
  opMode.value = mode
  Object.assign(opForm, {
    materialId: row?.materialId ?? null,
    warehouseId: row?.warehouseId ?? warehouses.value[0]?.id ?? null,
    fromWarehouseId: warehouses.value[0]?.id ?? null,
    toWarehouseId: warehouses.value[1]?.id ?? null,
    quantity: 1,
    actualQuantity: row?.quantity ?? 0,
    unitCost: undefined,
    orderId: null,
    refNo: '',
    remark: ''
  })
  if (mode === 'CHECK' && row) opForm.actualQuantity = Number(row.quantity || 0)
  if (['OUT', 'RETURN', 'DAMAGE'].includes(mode)) {
    if (!activeOrders.value.length) activeOrders.value = await loadActiveOrders()
  }
  if (mode === 'IN') onOpMaterial()
  opVisible.value = true
}
async function submitOp() {
  if (!opForm.materialId) {
    ElMessage.warning('请选择配件')
    return
  }
  if (opMode.value === 'TRANSFER') {
    if (!opForm.fromWarehouseId || !opForm.toWarehouseId) {
      ElMessage.warning('请选择调出和调入仓库')
      return
    }
    if (opForm.fromWarehouseId === opForm.toWarehouseId) {
      ElMessage.warning('调出仓库与调入仓库不能相同')
      return
    }
  } else if (opForm.warehouseId === null || opForm.warehouseId === undefined) {
    ElMessage.warning('请选择仓库')
    return
  }
  opSaving.value = true
  try {
    let url = ''
    let body: any = { materialId: opForm.materialId, remark: opForm.remark || null }
    if (opMode.value === 'IN') {
      url = '/api/inventory/stock/in'
      body = { ...body, warehouseId: opForm.warehouseId, quantity: opForm.quantity, unitCost: opForm.unitCost ?? null, refNo: opForm.refNo || null }
    } else if (opMode.value === 'TRANSFER') {
      url = '/api/inventory/stock/transfer'
      body = { ...body, fromWarehouseId: opForm.fromWarehouseId, toWarehouseId: opForm.toWarehouseId, quantity: opForm.quantity }
    } else if (opMode.value === 'CHECK') {
      url = '/api/inventory/stock/check'
      body = { ...body, warehouseId: opForm.warehouseId, actualQuantity: opForm.actualQuantity }
    } else {
      url = `/api/inventory/stock/${opMode.value.toLowerCase()}`
      body = { ...body, warehouseId: opForm.warehouseId, quantity: opForm.quantity, orderId: opForm.orderId || null, refNo: opForm.refNo || null }
    }
    await http.post(url, body)
    ElMessage.success(`${opTitle.value}成功`)
    opVisible.value = false
    await Promise.all([loadStocks(), logLoad()])
  } finally {
    opSaving.value = false
  }
}

// ---------- 仓库 / 供应商 / 分类 ----------
const baseVisible = ref(false)
const baseSaving = ref(false)
const baseType = ref<'warehouse' | 'supplier'>('warehouse')
const warehouseForm = reactive({ id: null as number | null, name: '', code: '', address: '', contact: '' })
const supplierForm = reactive({ id: null as number | null, name: '', contact: '', phone: '', address: '' })
const catForm = reactive({ name: '' })
function openWarehouse(row?: any) {
  baseType.value = 'warehouse'
  Object.assign(warehouseForm, { id: null, name: '', code: '', address: '', contact: '' }, row || {})
  baseVisible.value = true
}
function openSupplier(row?: any) {
  baseType.value = 'supplier'
  Object.assign(supplierForm, { id: null, name: '', contact: '', phone: '', address: '' }, row || {})
  baseVisible.value = true
}
async function saveBase() {
  baseSaving.value = true
  try {
    if (baseType.value === 'warehouse') {
      if (!warehouseForm.name.trim() || !warehouseForm.code.trim()) {
        ElMessage.warning('请填写仓库名称和编码')
        return
      }
      const query = warehouseForm.id ? `?id=${warehouseForm.id}` : ''
      await http.post(`/api/inventory/warehouses${query}`, {
        name: warehouseForm.name,
        code: warehouseForm.code,
        address: warehouseForm.address || null,
        contact: warehouseForm.contact || null
      })
      ElMessage.success('仓库已保存')
    } else {
      if (!supplierForm.name.trim()) {
        ElMessage.warning('请填写供应商名称')
        return
      }
      const query = supplierForm.id ? `?id=${supplierForm.id}` : ''
      await http.post(`/api/inventory/suppliers${query}`, {
        name: supplierForm.name,
        contact: supplierForm.contact || null,
        phone: supplierForm.phone || null,
        address: supplierForm.address || null
      })
      ElMessage.success('供应商已保存')
    }
    baseVisible.value = false
    await loadBase()
  } finally {
    baseSaving.value = false
  }
}
async function addCategory() {
  if (!catForm.name.trim()) {
    ElMessage.warning('请输入分类名称')
    return
  }
  await http.post('/api/inventory/material-categories', { name: catForm.name.trim(), sort: materialCategories.value.length + 1 })
  catForm.name = ''
  ElMessage.success('分类已新增')
  await loadBase()
}

function onTabChange(name: string | number) {
  if (name === 'stocks') loadStocks()
  else if (name === 'materials') matLoad()
  else if (name === 'logs') {
    loadMaterials()
    logLoad()
  } else if (name === 'base') loadBase()
}

onMounted(async () => {
  await loadBase()
  await Promise.all([loadStocks(), matLoad(), logLoad(), loadMaterials()])
})
</script>
