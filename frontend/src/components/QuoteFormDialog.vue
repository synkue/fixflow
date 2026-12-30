<template>
  <el-dialog
    :model-value="modelValue"
    title="创建报价单"
    width="820px"
    top="6vh"
    destroy-on-close
    @update:model-value="(v: boolean) => emit('update:modelValue', v)"
    @open="init"
  >
    <div v-if="orderNo" class="order-tip">
      <span>关联工单</span>
      <b class="mono">{{ orderNo }}</b>
    </div>
    <el-form label-width="86px">
      <div class="items-head">
        <span>费用项目</span>
        <el-button type="primary" link @click="addItem">+ 添加项目</el-button>
      </div>
      <div v-for="(it, idx) in form.items" :key="idx" class="quote-item">
        <el-select v-model="it.feeType" style="width: 110px">
          <el-option label="人工费" value="LABOR" />
          <el-option label="材料费" value="MATERIAL" />
          <el-option label="上门费" value="TRAVEL" />
          <el-option label="其他" value="OTHER" />
        </el-select>
        <el-input v-model="it.name" placeholder="费用名称" style="flex: 1; min-width: 120px" />
        <el-select
          v-model="it.materialId"
          placeholder="关联配件（选填）"
          clearable
          filterable
          style="width: 170px"
        >
          <el-option v-for="m in materials" :key="m.id" :label="`${m.name} ${m.spec || ''}`" :value="m.id" />
        </el-select>
        <el-input-number v-model="it.quantity" :min="0.01" :precision="2" :controls="false" placeholder="数量" style="width: 82px" />
        <el-input-number v-model="it.unitPrice" :min="0" :precision="2" :controls="false" placeholder="单价" style="width: 96px" />
        <span class="line-amount">{{ formatMoney(lineAmount(it)) }}</span>
        <el-button v-if="form.items.length > 1" link type="danger" @click="form.items.splice(idx, 1)">删除</el-button>
      </div>
      <div class="quote-extra">
        <div><span class="lbl">优惠金额</span><el-input-number v-model="form.discountAmount" :min="0" :precision="2" :controls="false" style="width: 120px" /></div>
        <div><span class="lbl">税率（%）</span><el-input-number v-model="form.taxRatePercent" :min="0" :max="100" :precision="2" :controls="false" style="width: 100px" /></div>
        <div class="sum-line">小计 <b>{{ formatMoney(subtotal) }}</b></div>
        <div class="sum-line">税额 <b>{{ formatMoney(taxAmount) }}</b></div>
        <div class="sum-line total">应收总计 <b>{{ formatMoney(totalAmount) }}</b></div>
      </div>
      <el-form-item label="备注" style="margin-top: 12px">
        <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="报价说明、保修承诺等" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="emit('update:modelValue', false)">取消</el-button>
      <el-button type="primary" :loading="saving" @click="submit">保存报价单</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { http } from '@/api/request'
import { loadMaterialOptions } from '@/api/common'
import { formatMoney } from '@/utils/format'

const props = defineProps<{ modelValue: boolean; orderId?: number | null; orderNo?: string }>()
const emit = defineEmits<{
  (e: 'update:modelValue', v: boolean): void
  (e: 'saved', quote: any): void
}>()

const materials = ref<any[]>([])
const saving = ref(false)
const form = reactive({
  items: [] as any[],
  discountAmount: 0,
  taxRatePercent: 0,
  remark: ''
})

function newItem(feeType = 'LABOR', name = '') {
  return { feeType, name, materialId: undefined as number | undefined, quantity: 1, unitPrice: 0, remark: '' }
}

async function init() {
  form.items = [newItem('LABOR', '上门维修费'), newItem('MATERIAL', '维修配件')]
  form.discountAmount = 0
  form.taxRatePercent = 0
  form.remark = ''
  materials.value = await loadMaterialOptions()
}

function addItem() {
  form.items.push(newItem('OTHER', ''))
}

function lineAmount(it: any) {
  return Number(it.quantity || 0) * Number(it.unitPrice || 0)
}

const subtotal = computed(() => form.items.reduce((s, it) => s + lineAmount(it), 0))
const taxAmount = computed(() => Math.max(0, subtotal.value - Number(form.discountAmount || 0)) * Number(form.taxRatePercent || 0) / 100)
const totalAmount = computed(() => Math.max(0, subtotal.value - Number(form.discountAmount || 0)) + taxAmount.value)

async function submit() {
  if (!props.orderId) {
    ElMessage.warning('缺少工单信息')
    return
  }
  if (!form.items.length) {
    ElMessage.warning('请至少添加一个报价项目')
    return
  }
  for (const it of form.items) {
    if (!it.feeType || !it.name) {
      ElMessage.warning('请填写完整的费用类型与名称')
      return
    }
    if (!it.quantity || it.quantity <= 0) {
      ElMessage.warning('数量必须大于 0')
      return
    }
  }
  if (Number(form.discountAmount) > subtotal.value) {
    ElMessage.warning('优惠金额不能超过小计')
    return
  }
  saving.value = true
  try {
    const quote = await http.post('/api/finance/quotes', {
      orderId: props.orderId,
      items: form.items.map((it) => ({
        feeType: it.feeType,
        name: it.name,
        materialId: it.materialId || undefined,
        quantity: it.quantity,
        unitPrice: it.unitPrice,
        remark: it.remark || undefined
      })),
      discountAmount: form.discountAmount || 0,
      taxRate: Number(form.taxRatePercent || 0) / 100,
      remark: form.remark || undefined
    })
    ElMessage.success('报价单已创建')
    emit('saved', quote)
    emit('update:modelValue', false)
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.order-tip {
  display: flex;
  gap: 8px;
  align-items: center;
  background: #f8fafc;
  border-radius: 9px;
  padding: 8px 12px;
  margin-bottom: 14px;
  font-size: 13px;
  color: #64748b;
}
.order-tip b {
  color: #0f172a;
}
.items-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13px;
  font-weight: 600;
  margin-bottom: 8px;
}
.quote-item {
  display: flex;
  gap: 8px;
  align-items: center;
  flex-wrap: wrap;
  margin-bottom: 9px;
}
.line-amount {
  width: 82px;
  text-align: right;
  font-size: 13px;
  font-weight: 600;
  color: #b45309;
}
.quote-extra {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px 18px;
  margin-top: 14px;
  padding: 12px 14px;
  background: #f8fafc;
  border-radius: 10px;
}
.quote-extra .lbl {
  font-size: 12.5px;
  color: #64748b;
  margin-right: 6px;
}
.sum-line {
  font-size: 13px;
  color: #475569;
}
.sum-line b {
  color: #0f172a;
}
.sum-line.total b {
  color: #dc2626;
  font-size: 16px;
}
</style>
