<template>
  <div class="page">
    <PageHeader title="财务结算" subtitle="报价审批、收款登记、退款、对账与支付渠道">
      <template #actions>
        <el-button v-if="auth.hasPerm('fin:payment:create')" type="primary" @click="openPay">
          <el-icon><Plus /></el-icon><span>登记收款</span>
        </el-button>
      </template>
    </PageHeader>

    <div class="card">
      <el-tabs v-model="tab" @tab-change="onTabChange">
        <!-- 报价单 -->
        <el-tab-pane label="报价单" name="quotes">
          <div class="filter-bar">
            <el-input v-model="quoteQuery.keyword" placeholder="报价单号" clearable @keyup.enter="quoteSearch" />
            <el-select v-model="quoteQuery.status" placeholder="报价状态" clearable @change="quoteSearch">
              <el-option v-for="s in QUOTE_STATUS_OPTIONS" :key="s.value" :label="s.label" :value="s.value" />
            </el-select>
            <el-button type="primary" @click="quoteSearch">查询</el-button>
            <el-button @click="quoteReset">重置</el-button>
          </div>
          <el-table v-loading="quoteLoading" :data="quoteRows" stripe empty-text="暂无报价单">
            <el-table-column prop="quoteNo" label="报价单号" width="145">
              <template #default="{ row }">
                <button class="link-btn mono" @click="showQuote(row)">{{ row.quoteNo }}</button>
              </template>
            </el-table-column>
            <el-table-column label="工单" width="145">
              <template #default="{ row }"><span class="mono">{{ row.orderNo || '-' }}</span></template>
            </el-table-column>
            <el-table-column label="版本" width="65">
              <template #default="{ row }">V{{ row.version }}</template>
            </el-table-column>
            <el-table-column label="小计" width="105">
              <template #default="{ row }">{{ formatMoney(row.subtotal) }}</template>
            </el-table-column>
            <el-table-column label="优惠" width="95">
              <template #default="{ row }">{{ formatMoney(row.discountAmount) }}</template>
            </el-table-column>
            <el-table-column label="税额" width="95">
              <template #default="{ row }">{{ formatMoney(row.taxAmount) }}</template>
            </el-table-column>
            <el-table-column label="合计" width="110">
              <template #default="{ row }"><span class="money">{{ formatMoney(row.totalAmount) }}</span></template>
            </el-table-column>
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag size="small" :type="(QUOTE_STATUS_MAP[row.status]?.type as any) || 'info'">{{ QUOTE_STATUS_MAP[row.status]?.label || row.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="创建时间" width="140">
              <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="210" fixed="right">
              <template #default="{ row }">
                <el-button v-if="row.status === 'DRAFT' && auth.hasPerm('fin:quote:manage')" link type="primary" @click="quoteAction(row, 'submit', '提交审批')">提交审批</el-button>
                <el-button v-if="row.status === 'PENDING_APPROVAL' && auth.hasPerm('fin:quote:approve')" link type="success" @click="quoteAction(row, 'approve', '审批通过')">审批通过</el-button>
                <el-button v-if="row.status === 'APPROVED' && auth.hasPerm('fin:quote:manage')" link type="primary" @click="quoteAction(row, 'send', '发送客户确认')">发送</el-button>
                <el-button v-if="row.status === 'SENT' && auth.hasPerm('fin:quote:confirm')" link type="success" @click="quoteAction(row, 'confirm', '确认客户已同意该报价？')">确认</el-button>
                <el-button v-if="row.status === 'SENT' && auth.hasPerm('fin:quote:confirm')" link type="danger" @click="rejectQuote(row)">拒绝</el-button>
                <el-button link type="primary" @click="showQuote(row)">明细</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pagination-bar">
            <el-pagination
              v-model:current-page="quoteQuery.current"
              v-model:page-size="quoteQuery.size"
              :total="quoteTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              @current-change="quoteLoad"
              @size-change="quoteOnSizeChange"
            />
          </div>
        </el-tab-pane>

        <!-- 收款记录 -->
        <el-tab-pane label="收款记录" name="payments">
          <div class="filter-bar">
            <el-select v-model="payQuery.method" placeholder="收款方式" clearable @change="paySearch" style="width: 160px">
              <el-option v-for="m in PAYMENT_METHOD_OPTIONS" :key="m.value" :label="m.label" :value="m.value" />
            </el-select>
            <el-button type="primary" @click="paySearch">查询</el-button>
            <el-button @click="payReset">重置</el-button>
          </div>
          <el-table v-loading="payLoading" :data="payRows" stripe empty-text="暂无收款记录">
            <el-table-column prop="paymentNo" label="收款单号" width="165" />
            <el-table-column label="工单ID" width="90">
              <template #default="{ row }">#{{ row.orderId }}</template>
            </el-table-column>
            <el-table-column label="金额" width="120">
              <template #default="{ row }"><span class="money">{{ formatMoney(row.amount) }}</span></template>
            </el-table-column>
            <el-table-column label="方式" width="130">
              <template #default="{ row }">{{ methodLabel(row.method) }}</template>
            </el-table-column>
            <el-table-column prop="channelTradeNo" label="渠道流水号" min-width="130" show-overflow-tooltip />
            <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
            <el-table-column label="收款时间" width="150">
              <template #default="{ row }">{{ formatDateTime(row.paidAt) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="{ row }">
                <el-button v-if="auth.hasPerm('fin:refund:create')" link type="danger" @click="openRefund(row)">退款</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pagination-bar">
            <el-pagination
              v-model:current-page="payQuery.current"
              v-model:page-size="payQuery.size"
              :total="payTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              @current-change="payLoad"
              @size-change="payOnSizeChange"
            />
          </div>
        </el-tab-pane>

        <!-- 退款记录 -->
        <el-tab-pane label="退款记录" name="refunds">
          <div class="filter-bar">
            <el-button @click="refundLoad">刷新</el-button>
          </div>
          <el-table v-loading="refundLoading" :data="refundRows" stripe empty-text="暂无退款记录">
            <el-table-column prop="refundNo" label="退款单号" width="165" />
            <el-table-column label="收款单ID" width="100">
              <template #default="{ row }">#{{ row.paymentId }}</template>
            </el-table-column>
            <el-table-column label="工单ID" width="90">
              <template #default="{ row }">#{{ row.orderId }}</template>
            </el-table-column>
            <el-table-column label="退款金额" width="120">
              <template #default="{ row }"><span class="text-danger">{{ formatMoney(row.amount) }}</span></template>
            </el-table-column>
            <el-table-column prop="reason" label="退款原因" min-width="180" show-overflow-tooltip />
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <span class="pill gray">{{ row.status === 'SUCCESS' ? '已退款' : row.status }}</span>
              </template>
            </el-table-column>
            <el-table-column label="退款时间" width="150">
              <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
            </el-table-column>
          </el-table>
          <div class="pagination-bar">
            <el-pagination
              v-model:current-page="refundQuery.current"
              v-model:page-size="refundQuery.size"
              :total="refundTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              @current-change="refundLoad"
              @size-change="refundOnSizeChange"
            />
          </div>
        </el-tab-pane>

        <!-- 对账 -->
        <el-tab-pane label="财务对账" name="recon">
          <div class="filter-bar">
            <el-date-picker v-model="reconRange" type="daterange" value-format="YYYY-MM-DD" start-placeholder="开始日期" end-placeholder="结束日期" style="width: 260px" @change="loadRecon" />
            <el-button type="primary" @click="loadRecon">查询</el-button>
          </div>
          <div class="stat-grid" style="margin-bottom: 14px">
            <div class="stat-card">
              <div class="stat-icon green"><el-icon><Money /></el-icon></div>
              <div>
                <div class="stat-value">{{ formatMoney(reconSummary.paymentAmount) }}</div>
                <div class="stat-label">收款合计（{{ reconSummary.paymentCount }} 笔）</div>
              </div>
            </div>
            <div class="stat-card">
              <div class="stat-icon red"><el-icon><RefreshLeft /></el-icon></div>
              <div>
                <div class="stat-value">{{ formatMoney(reconSummary.refundAmount) }}</div>
                <div class="stat-label">退款合计（{{ reconSummary.refundCount }} 笔）</div>
              </div>
            </div>
            <div class="stat-card">
              <div class="stat-icon"><el-icon><Wallet /></el-icon></div>
              <div>
                <div class="stat-value">{{ formatMoney(reconSummary.netAmount) }}</div>
                <div class="stat-label">净收入</div>
              </div>
            </div>
          </div>
          <el-table v-loading="reconLoading" :data="reconRows" stripe empty-text="所选区间暂无收退款数据">
            <el-table-column prop="date" label="日期" width="140" />
            <el-table-column label="收款金额" min-width="130">
              <template #default="{ row }">{{ formatMoney(row.paymentAmount) }}</template>
            </el-table-column>
            <el-table-column prop="paymentCount" label="收款笔数" width="100" />
            <el-table-column label="退款金额" min-width="130">
              <template #default="{ row }">{{ formatMoney(row.refundAmount) }}</template>
            </el-table-column>
            <el-table-column prop="refundCount" label="退款笔数" width="100" />
            <el-table-column label="净收入" min-width="130">
              <template #default="{ row }"><b class="money">{{ formatMoney(row.netAmount) }}</b></template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- 支付渠道 -->
        <el-tab-pane label="支付渠道" name="channels">
          <el-alert type="info" :closable="false" show-icon title="在线支付渠道需在后端配置商户参数后启用；未配置时仅支持线下收款登记，系统不会伪造在线支付成功。" style="margin-bottom: 14px" />
          <div class="grid-3">
            <div v-for="c in channels" :key="c.code" class="channel-card">
              <div class="ch-head">
                <span class="ch-name">{{ c.name }}</span>
                <span class="pill" :class="c.configured ? 'green' : 'gray'">{{ c.configured ? '已配置' : '未配置' }}</span>
              </div>
              <div class="ch-tags">
                <span class="pill" :class="c.offline ? 'purple' : ''">{{ c.offline ? '线下登记' : '在线支付' }}</span>
                <span class="muted mono">{{ c.code }}</span>
              </div>
              <div class="ch-hint">{{ c.hint || '-' }}</div>
            </div>
          </div>
          <div v-if="!channels.length" class="empty-box">暂无支付渠道信息</div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <!-- 报价单明细 -->
    <el-dialog v-model="quoteDetailVisible" :title="`报价单明细 ${quoteDetail.quote?.quoteNo || ''}`" width="720px" destroy-on-close>
      <template v-if="quoteDetail.quote">
        <div class="info-grid" style="margin-bottom: 12px">
          <div class="info-item"><span class="info-label">状态</span><span>{{ QUOTE_STATUS_MAP[quoteDetail.quote.status]?.label || quoteDetail.quote.status }}</span></div>
          <div class="info-item"><span class="info-label">版本</span><span>V{{ quoteDetail.quote.version }}</span></div>
          <div class="info-item"><span class="info-label">小计</span><span>{{ formatMoney(quoteDetail.quote.subtotal) }}</span></div>
          <div class="info-item"><span class="info-label">优惠</span><span>-{{ formatMoney(quoteDetail.quote.discountAmount) }}</span></div>
          <div class="info-item"><span class="info-label">税率</span><span>{{ formatNumber(Number(quoteDetail.quote.taxRate || 0) * 100, 2) }}%</span></div>
          <div class="info-item"><span class="info-label">合计</span><span class="money">{{ formatMoney(quoteDetail.quote.totalAmount) }}</span></div>
        </div>
        <el-table :data="quoteDetail.items || []" size="small">
          <el-table-column label="类型" width="90">
            <template #default="{ row }">{{ feeTypeLabel(row.feeType) }}</template>
          </el-table-column>
          <el-table-column prop="name" label="费用名称" min-width="140" />
          <el-table-column prop="quantity" label="数量" width="70" />
          <el-table-column label="单价" width="95">
            <template #default="{ row }">{{ formatMoney(row.unitPrice) }}</template>
          </el-table-column>
          <el-table-column label="金额" width="100">
            <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
          </el-table-column>
          <el-table-column prop="remark" label="备注" min-width="100" show-overflow-tooltip />
        </el-table>
        <div v-if="quoteDetail.quote.remark" class="muted" style="margin-top: 10px">备注：{{ quoteDetail.quote.remark }}</div>
      </template>
    </el-dialog>

    <!-- 登记收款 -->
    <el-dialog v-model="payVisible" title="登记收款" width="540px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="工单" required>
          <el-select v-model="payForm.orderId" filterable placeholder="选择工单" style="width: 100%" @change="onPayOrderChange">
            <el-option v-for="o in activeOrders" :key="o.id" :label="`${o.orderNo} ${o.customerName || ''} [${ORDER_STATUS_MAP[o.status]?.label || o.status}]`" :value="o.id" />
          </el-select>
        </el-form-item>
        <template v-if="finInfo.orderId">
          <el-form-item label="应收信息">
            <div class="fin-line">
              应收 <b>{{ formatMoney(finInfo.payable) }}</b> · 已收 <b>{{ formatMoney(finInfo.paid) }}</b> · 已退 <b>{{ formatMoney(finInfo.refunded) }}</b> · 待收 <b class="text-danger">{{ formatMoney(finInfo.outstanding) }}</b>
            </div>
          </el-form-item>
        </template>
        <el-form-item label="收款金额" required>
          <el-input-number v-model="payForm.amount" :min="0.01" :precision="2" :controls="false" style="width: 100%" />
        </el-form-item>
        <el-form-item label="收款方式" required>
          <el-select v-model="payForm.method" style="width: 100%">
            <el-option v-for="m in PAYMENT_METHOD_OPTIONS" :key="m.value" :label="m.label" :value="m.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="payForm.remark" placeholder="备注信息" />
        </el-form-item>
        <el-form-item label="幂等键">
          <el-input v-model="payForm.idempotencyKey" readonly>
            <template #append><el-button @click="payForm.idempotencyKey = genKey('pay')">重新生成</el-button></template>
          </el-input>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="payVisible = false">取消</el-button>
        <el-button type="primary" :loading="paying" @click="submitPay">确认收款</el-button>
      </template>
    </el-dialog>

    <!-- 登记退款 -->
    <el-dialog v-model="refundVisible" title="登记退款" width="500px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="收款单">
          <span class="mono">{{ refundForm.paymentNo }}</span>（{{ formatMoney(refundForm.paidAmount) }}）
        </el-form-item>
        <el-form-item label="退款金额" required>
          <el-input-number v-model="refundForm.amount" :min="0.01" :max="refundForm.maxAmount" :precision="2" :controls="false" style="width: 100%" />
        </el-form-item>
        <el-form-item label="退款原因">
          <el-input v-model="refundForm.reason" type="textarea" :rows="2" placeholder="请填写退款原因" />
        </el-form-item>
        <el-form-item label="幂等键">
          <el-input v-model="refundForm.idempotencyKey" readonly>
            <template #append><el-button @click="refundForm.idempotencyKey = genKey('refund')">重新生成</el-button></template>
          </el-input>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="refundVisible = false">取消</el-button>
        <el-button type="danger" :loading="refunding" @click="submitRefund">确认退款</el-button>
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
import { formatDateTime, formatMoney, formatNumber, genKey, todayStr } from '@/utils/format'
import {
  ORDER_STATUS_MAP,
  PAYMENT_METHOD_OPTIONS,
  QUOTE_STATUS_OPTIONS,
  QUOTE_STATUS_MAP
} from '@/utils/constants'

const auth = useAuthStore()
const tab = ref('quotes')

function methodLabel(v: string) {
  return PAYMENT_METHOD_OPTIONS.find((m) => m.value === v)?.label || v || '-'
}
function feeTypeLabel(v: string) {
  const map: Record<string, string> = { LABOR: '人工费', MATERIAL: '材料费', TRAVEL: '上门费', OTHER: '其他' }
  return map[v] || v
}

// ---------- 报价 ----------
const {
  query: quoteQuery,
  rows: quoteRows,
  total: quoteTotal,
  loading: quoteLoading,
  load: quoteLoad,
  search: quoteSearch,
  reset: quoteReset,
  onSizeChange: quoteOnSizeChange
} = usePaged<any>((params) => http.get('/api/finance/quotes', params))

const quoteDetailVisible = ref(false)
const quoteDetail = reactive<Record<string, any>>({})
async function showQuote(row: any) {
  const data = await http.get(`/api/finance/quotes/${row.id}`)
  Object.keys(quoteDetail).forEach((k) => delete quoteDetail[k])
  Object.assign(quoteDetail, data || {})
  quoteDetailVisible.value = true
}
async function quoteAction(row: any, action: string, confirmText: string) {
  try {
    await ElMessageBox.confirm(confirmText, '报价操作', { type: 'info' })
  } catch {
    return
  }
  await http.post(`/api/finance/quotes/${row.id}/${action}`)
  ElMessage.success('操作成功')
  quoteLoad()
}
async function rejectQuote(row: any) {
  let reason = ''
  try {
    const res = await ElMessageBox.prompt('请填写客户拒绝原因', '客户拒绝报价', {
      inputType: 'textarea',
      inputValidator: (v: string) => !!(v && v.trim()) || '请填写拒绝原因'
    })
    reason = (res.value || '').trim()
  } catch {
    return
  }
  await http.post(`/api/finance/quotes/${row.id}/reject`, { reason })
  ElMessage.success('已记录客户拒绝')
  quoteLoad()
}

// ---------- 收款 ----------
const {
  query: payQuery,
  rows: payRows,
  total: payTotal,
  loading: payLoading,
  load: payLoad,
  search: paySearch,
  reset: payReset,
  onSizeChange: payOnSizeChange
} = usePaged<any>((params) => http.get('/api/finance/payments', params))

// ---------- 退款 ----------
const {
  query: refundQuery,
  rows: refundRows,
  total: refundTotal,
  loading: refundLoading,
  load: refundLoad,
  onSizeChange: refundOnSizeChange
} = usePaged<any>((params) => http.get('/api/finance/refunds', params))

// ---------- 登记收款 / 退款 ----------
const payVisible = ref(false)
const paying = ref(false)
const activeOrders = ref<any[]>([])
const finInfo = reactive<Record<string, any>>({})
const payForm = reactive({ orderId: null as number | null, amount: 0, method: 'CASH', remark: '', idempotencyKey: '' })
async function openPay() {
  if (!activeOrders.value.length) activeOrders.value = await loadActiveOrders()
  Object.assign(payForm, { orderId: null, amount: 0, method: 'CASH', remark: '', idempotencyKey: genKey('pay') })
  Object.keys(finInfo).forEach((k) => delete finInfo[k])
  payVisible.value = true
}
async function onPayOrderChange(id: any) {
  if (!id) return
  try {
    const data = await http.get(`/api/finance/orders/${id}`)
    Object.keys(finInfo).forEach((k) => delete finInfo[k])
    Object.assign(finInfo, data || {})
    const out = Number(finInfo.outstanding || 0)
    payForm.amount = out > 0 ? out : Number(finInfo.payable || 0)
  } catch {
    // ignore
  }
}
async function submitPay() {
  if (!payForm.orderId) {
    ElMessage.warning('请选择工单')
    return
  }
  if (!payForm.amount || payForm.amount <= 0) {
    ElMessage.warning('请输入收款金额')
    return
  }
  paying.value = true
  try {
    await http.post('/api/finance/payments', {
      orderId: payForm.orderId,
      quoteId: finInfo.quote?.id ?? null,
      amount: payForm.amount,
      method: payForm.method,
      idempotencyKey: payForm.idempotencyKey,
      remark: payForm.remark || null
    })
    ElMessage.success('收款登记成功')
    payVisible.value = false
    payLoad()
  } finally {
    paying.value = false
  }
}

const refundVisible = ref(false)
const refunding = ref(false)
const refundForm = reactive({ paymentId: null as number | null, paymentNo: '', paidAmount: 0, maxAmount: 0, amount: 0, reason: '', idempotencyKey: '' })
function openRefund(row: any) {
  refundForm.paymentId = row.id
  refundForm.paymentNo = row.paymentNo
  refundForm.paidAmount = Number(row.amount || 0)
  refundForm.maxAmount = Number(row.amount || 0)
  refundForm.amount = Number(row.amount || 0)
  refundForm.reason = ''
  refundForm.idempotencyKey = genKey('refund')
  refundVisible.value = true
}
async function submitRefund() {
  if (!refundForm.amount || refundForm.amount <= 0) {
    ElMessage.warning('请输入退款金额')
    return
  }
  if (!refundForm.reason.trim()) {
    ElMessage.warning('请填写退款原因')
    return
  }
  refunding.value = true
  try {
    await http.post('/api/finance/refunds', {
      paymentId: refundForm.paymentId,
      amount: refundForm.amount,
      reason: refundForm.reason.trim(),
      idempotencyKey: refundForm.idempotencyKey
    })
    ElMessage.success('退款登记成功')
    refundVisible.value = false
    refundLoad()
    payLoad()
  } finally {
    refunding.value = false
  }
}

// ---------- 对账 ----------
const reconRange = ref<[string, string] | null>([todayStr(-29), todayStr()])
const reconRows = ref<any[]>([])
const reconLoading = ref(false)
const reconSummary = computed(() => {
  const s = { paymentAmount: 0, refundAmount: 0, netAmount: 0, paymentCount: 0, refundCount: 0 }
  for (const r of reconRows.value) {
    s.paymentAmount += Number(r.paymentAmount || 0)
    s.refundAmount += Number(r.refundAmount || 0)
    s.netAmount += Number(r.netAmount || 0)
    s.paymentCount += Number(r.paymentCount || 0)
    s.refundCount += Number(r.refundCount || 0)
  }
  return s
})
async function loadRecon() {
  reconLoading.value = true
  try {
    const params: any = {}
    if (reconRange.value && reconRange.value.length === 2) {
      params.start = `${reconRange.value[0]}T00:00:00+08:00`
      params.end = `${reconRange.value[1]}T23:59:59+08:00`
    }
    reconRows.value = (await http.get('/api/finance/reconciliation', params)) || []
  } finally {
    reconLoading.value = false
  }
}

// ---------- 支付渠道 ----------
const channels = ref<any[]>([])
async function loadChannels() {
  try {
    channels.value = (await http.get('/api/finance/payment-channels')) || []
  } catch {
    channels.value = []
  }
}

function onTabChange(name: string | number) {
  if (name === 'quotes') quoteLoad()
  else if (name === 'payments') payLoad()
  else if (name === 'refunds') refundLoad()
  else if (name === 'recon') loadRecon()
  else if (name === 'channels') loadChannels()
}

onMounted(() => {
  quoteLoad()
  loadChannels()
})
</script>

<style scoped>
.channel-card {
  border: 1px solid #e7ecf5;
  border-radius: 12px;
  padding: 16px;
  background: #fff;
}
.ch-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}
.ch-name {
  font-weight: 700;
  font-size: 15px;
}
.ch-tags {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}
.ch-hint {
  font-size: 12.5px;
  color: #64748b;
  line-height: 1.6;
}
.fin-line {
  font-size: 12.5px;
  line-height: 1.7;
  color: #475569;
}
</style>
