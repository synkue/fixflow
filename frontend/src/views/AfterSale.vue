<template>
  <div class="page">
    <PageHeader title="售后评价" subtitle="客户满意度评价、投诉处理与回访登记">
      <template #actions>
        <el-button v-if="auth.hasPerm('aft:review:create')" type="primary" @click="openReview()">提交评价</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <el-tabs v-model="tab" @tab-change="onTabChange">
        <!-- 评价 -->
        <el-tab-pane label="客户评价" name="reviews">
          <div class="stat-grid">
            <div class="stat-card">
              <div class="stat-icon orange"><el-icon><Star /></el-icon></div>
              <div>
                <div class="stat-value">{{ formatNumber(stats.avgOverall, 2) }}</div>
                <div class="stat-label">综合评分（{{ stats.count ?? 0 }} 条评价）</div>
              </div>
            </div>
            <div class="stat-card">
              <div class="stat-icon green"><el-icon><Medal /></el-icon></div>
              <div>
                <div class="stat-value">{{ formatNumber(stats.goodRate, 1) }}%</div>
                <div class="stat-label">好评率（4 星及以上）</div>
              </div>
            </div>
            <div class="stat-card">
              <div class="stat-icon"><el-icon><ChatDotRound /></el-icon></div>
              <div>
                <div class="stat-value">{{ formatNumber(stats.avgAttitude, 2) }}</div>
                <div class="stat-label">服务态度</div>
              </div>
            </div>
            <div class="stat-card">
              <div class="stat-icon cyan"><el-icon><Tools /></el-icon></div>
              <div>
                <div class="stat-value">{{ formatNumber(stats.avgQuality, 2) }}</div>
                <div class="stat-label">维修质量</div>
              </div>
            </div>
            <div class="stat-card">
              <div class="stat-icon purple"><el-icon><Timer /></el-icon></div>
              <div>
                <div class="stat-value">{{ formatNumber(stats.avgSpeed, 2) }}</div>
                <div class="stat-label">响应速度</div>
              </div>
            </div>
            <div class="stat-card">
              <div class="stat-icon orange"><el-icon><Histogram /></el-icon></div>
              <div style="flex: 1">
                <div class="dist-bars">
                  <div v-for="(n, i) in stats.distribution || [0, 0, 0, 0, 0]" :key="i" class="dist-row">
                    <span class="muted">{{ i + 1 }}星</span>
                    <div class="dist-track"><div class="dist-fill" :style="{ width: distWidth(n) }"></div></div>
                    <span class="muted">{{ n }}</span>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <div class="filter-bar">
            <el-select v-model="reviewQuery.minRating" placeholder="最低评分" clearable style="width: 130px" @change="reviewSearch">
              <el-option v-for="n in [1, 2, 3, 4, 5]" :key="n" :label="`${n} 星及以上`" :value="n" />
            </el-select>
            <el-button type="primary" @click="reviewSearch">查询</el-button>
            <el-button @click="reviewReset">重置</el-button>
          </div>
          <el-table v-loading="reviewLoading" :data="reviewRows" stripe empty-text="暂无评价">
            <el-table-column prop="orderNo" label="工单号" width="140">
              <template #default="{ row }"><span class="mono">{{ row.orderNo || '-' }}</span></template>
            </el-table-column>
            <el-table-column prop="customerName" label="客户" width="110" />
            <el-table-column prop="technicianName" label="技师" width="100" />
            <el-table-column label="综合评分" width="150">
              <template #default="{ row }"><el-rate :model-value="row.ratingOverall" disabled size="small" /></template>
            </el-table-column>
            <el-table-column label="态度/质量/速度" width="140">
              <template #default="{ row }">{{ row.ratingAttitude }} / {{ row.ratingQuality }} / {{ row.ratingSpeed }}</template>
            </el-table-column>
            <el-table-column prop="content" label="评价内容" min-width="200" show-overflow-tooltip />
            <el-table-column label="评价时间" width="145">
              <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
            </el-table-column>
          </el-table>
          <div class="pagination-bar">
            <el-pagination
              v-model:current-page="reviewQuery.current"
              v-model:page-size="reviewQuery.size"
              :total="reviewTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              @current-change="reviewLoad"
              @size-change="reviewOnSizeChange"
            />
          </div>
        </el-tab-pane>

        <!-- 投诉 -->
        <el-tab-pane label="投诉处理" name="complaints">
          <div class="filter-bar">
            <el-input v-model="complaintQuery.keyword" placeholder="投诉标题/内容" clearable @keyup.enter="complaintSearch" />
            <el-select v-model="complaintQuery.status" placeholder="处理状态" clearable @change="complaintSearch">
              <el-option label="待处理" value="PENDING" />
              <el-option label="处理中" value="PROCESSING" />
              <el-option label="已解决" value="RESOLVED" />
              <el-option label="已关闭" value="CLOSED" />
            </el-select>
            <el-button type="primary" @click="complaintSearch">查询</el-button>
            <el-button @click="complaintReset">重置</el-button>
            <el-button v-if="auth.hasPerm('aft:review:create') || auth.hasPerm('aft:complaint:manage')" type="primary" plain @click="openComplaint()">登记投诉</el-button>
          </div>
          <el-table v-loading="complaintLoading" :data="complaintRows" stripe empty-text="暂无投诉">
            <el-table-column prop="title" label="投诉标题" min-width="150" show-overflow-tooltip />
            <el-table-column prop="content" label="投诉内容" min-width="200" show-overflow-tooltip />
            <el-table-column label="工单" width="90">
              <template #default="{ row }">{{ row.orderId ? '#' + row.orderId : '-' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="95">
              <template #default="{ row }">
                <el-tag size="small" :type="(complaintMap[row.status]?.type as any) || 'info'">{{ complaintMap[row.status]?.label || row.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="handleResult" label="处理结果" min-width="170" show-overflow-tooltip />
            <el-table-column label="登记时间" width="145">
              <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="{ row }">
                <el-button v-if="auth.hasPerm('aft:complaint:manage')" link type="primary" @click="openHandle(row)">处理</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pagination-bar">
            <el-pagination
              v-model:current-page="complaintQuery.current"
              v-model:page-size="complaintQuery.size"
              :total="complaintTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              @current-change="complaintLoad"
              @size-change="complaintOnSizeChange"
            />
          </div>
        </el-tab-pane>

        <!-- 回访 -->
        <el-tab-pane label="回访登记" name="followups">
          <div class="filter-bar">
            <el-input v-model="followQuery.orderId" placeholder="按工单 ID 筛选" clearable @keyup.enter="followSearch" style="width: 160px" />
            <el-button type="primary" @click="followSearch">查询</el-button>
            <el-button @click="followReset">重置</el-button>
            <el-button v-if="auth.hasPerm('aft:followup:create')" type="primary" plain @click="openFollow()">登记回访</el-button>
          </div>
          <el-table v-loading="followLoading" :data="followRows" stripe empty-text="暂无回访记录">
            <el-table-column label="工单" width="90">
              <template #default="{ row }">{{ row.orderId ? '#' + row.orderId : '-' }}</template>
            </el-table-column>
            <el-table-column label="回访方式" width="100">
              <template #default="{ row }">{{ methodLabel(row.method) }}</template>
            </el-table-column>
            <el-table-column prop="content" label="回访内容" min-width="220" show-overflow-tooltip />
            <el-table-column label="满意度" width="140">
              <template #default="{ row }">
                <el-rate v-if="row.satisfaction" :model-value="row.satisfaction" disabled size="small" />
                <span v-else class="muted">-</span>
              </template>
            </el-table-column>
            <el-table-column prop="followByName" label="回访人" width="100" />
            <el-table-column label="回访时间" width="145">
              <template #default="{ row }">{{ formatDateTime(row.followedAt || row.createdAt) }}</template>
            </el-table-column>
          </el-table>
          <div class="pagination-bar">
            <el-pagination
              v-model:current-page="followQuery.current"
              v-model:page-size="followQuery.size"
              :total="followTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              @current-change="followLoad"
              @size-change="followOnSizeChange"
            />
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <!-- 提交评价 -->
    <el-dialog v-model="reviewVisible" title="提交客户评价" width="540px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="工单" required>
          <el-select v-model="reviewForm.orderId" filterable placeholder="选择已完成的工单" style="width: 100%">
            <el-option v-for="o in activeOrders" :key="o.id" :label="`${o.orderNo} ${o.customerName || ''} [${ORDER_STATUS_MAP[o.status]?.label || o.status}]`" :value="o.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="综合评分" required>
          <el-rate v-model="reviewForm.ratingOverall" show-text :texts="['很差', '较差', '一般', '满意', '非常满意']" style="height: 36px" />
        </el-form-item>
        <el-form-item label="服务态度">
          <el-rate v-model="reviewForm.ratingAttitude" />
        </el-form-item>
        <el-form-item label="维修质量">
          <el-rate v-model="reviewForm.ratingQuality" />
        </el-form-item>
        <el-form-item label="响应速度">
          <el-rate v-model="reviewForm.ratingSpeed" />
        </el-form-item>
        <el-form-item label="评价内容">
          <el-input v-model="reviewForm.content" type="textarea" :rows="3" placeholder="客户评价内容" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewVisible = false">取消</el-button>
        <el-button type="primary" :loading="reviewSaving" @click="submitReview">提交评价</el-button>
      </template>
    </el-dialog>

    <!-- 登记投诉 -->
    <el-dialog v-model="complaintVisible" title="登记投诉" width="540px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="关联工单">
          <el-select v-model="complaintForm.orderId" filterable clearable placeholder="选择工单（可选）" style="width: 100%">
            <el-option v-for="o in activeOrders" :key="o.id" :label="`${o.orderNo} ${o.customerName || ''}`" :value="o.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="投诉客户">
          <el-select v-model="complaintForm.customerId" filterable clearable placeholder="选择客户（可选）" style="width: 100%">
            <el-option v-for="c in customers" :key="c.id" :label="`${c.name} ${c.phone || ''}`" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="投诉标题" required>
          <el-input v-model="complaintForm.title" placeholder="简要概括投诉问题" />
        </el-form-item>
        <el-form-item label="投诉内容" required>
          <el-input v-model="complaintForm.content" type="textarea" :rows="3" placeholder="详细描述客户投诉内容" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="complaintVisible = false">取消</el-button>
        <el-button type="primary" :loading="complaintSaving" @click="submitComplaint">提交登记</el-button>
      </template>
    </el-dialog>

    <!-- 处理投诉 -->
    <el-dialog v-model="handleVisible" title="处理投诉" width="520px" destroy-on-close>
      <div class="handle-info">
        <div style="font-weight: 600">{{ handleForm.title }}</div>
        <div class="muted" style="margin-top: 4px; line-height: 1.6">{{ handleForm.content }}</div>
      </div>
      <el-form label-width="90px">
        <el-form-item label="处理状态" required>
          <el-select v-model="handleForm.status" style="width: 100%">
            <el-option label="处理中" value="PROCESSING" />
            <el-option label="已解决" value="RESOLVED" />
            <el-option label="已关闭" value="CLOSED" />
          </el-select>
        </el-form-item>
        <el-form-item label="处理结果" required>
          <el-input v-model="handleForm.handleResult" type="textarea" :rows="3" placeholder="请填写处理措施与结果" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handleVisible = false">取消</el-button>
        <el-button type="primary" :loading="handleSaving" @click="submitHandle">提交处理</el-button>
      </template>
    </el-dialog>

    <!-- 登记回访 -->
    <el-dialog v-model="followVisible" title="登记回访" width="540px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="关联工单">
          <el-select v-model="followForm.orderId" filterable clearable placeholder="选择工单（可选）" style="width: 100%">
            <el-option v-for="o in activeOrders" :key="o.id" :label="`${o.orderNo} ${o.customerName || ''}`" :value="o.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="回访方式">
          <el-select v-model="followForm.method" style="width: 100%">
            <el-option label="电话回访" value="PHONE" />
            <el-option label="微信回访" value="WECHAT" />
            <el-option label="上门回访" value="VISIT" />
          </el-select>
        </el-form-item>
        <el-form-item label="回访内容" required>
          <el-input v-model="followForm.content" type="textarea" :rows="3" placeholder="客户反馈与回访记录" />
        </el-form-item>
        <el-form-item label="满意度">
          <el-rate v-model="followForm.satisfaction" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="followVisible = false">取消</el-button>
        <el-button type="primary" :loading="followSaving" @click="submitFollow">提交回访</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import { http } from '@/api/request'
import { usePaged } from '@/composables/usePaged'
import { useAuthStore } from '@/stores/auth'
import { loadActiveOrders, loadCustomerOptions } from '@/api/common'
import { formatDateTime, formatNumber } from '@/utils/format'
import { ORDER_STATUS_MAP } from '@/utils/constants'

const auth = useAuthStore()
const tab = ref('reviews')

const complaintMap: Record<string, { label: string; type: string }> = {
  PENDING: { label: '待处理', type: 'danger' },
  PROCESSING: { label: '处理中', type: 'warning' },
  RESOLVED: { label: '已解决', type: 'success' },
  CLOSED: { label: '已关闭', type: 'info' }
}
function methodLabel(v: string) {
  const map: Record<string, string> = { PHONE: '电话回访', WECHAT: '微信回访', VISIT: '上门回访' }
  return map[v] || v || '-'
}

// ---------- 评价 ----------
const stats = reactive<Record<string, any>>({})
function distWidth(n: any) {
  const total = Number(stats.count || 0)
  if (!total) return '0%'
  return `${Math.round((Number(n || 0) / total) * 100)}%`
}
async function loadStats() {
  try {
    const data = await http.get('/api/after-sales/reviews/stats')
    Object.keys(stats).forEach((k) => delete stats[k])
    Object.assign(stats, data || {})
  } catch {
    // ignore
  }
}
const {
  query: reviewQuery,
  rows: reviewRows,
  total: reviewTotal,
  loading: reviewLoading,
  load: reviewLoad,
  search: reviewSearch,
  reset: reviewReset,
  onSizeChange: reviewOnSizeChange
} = usePaged<any>((params) => http.get('/api/after-sales/reviews', params))

const reviewVisible = ref(false)
const reviewSaving = ref(false)
const reviewForm = reactive({ orderId: null as number | null, ratingOverall: 5, ratingAttitude: 5, ratingQuality: 5, ratingSpeed: 5, content: '' })
async function openReview() {
  Object.assign(reviewForm, { orderId: null, ratingOverall: 5, ratingAttitude: 5, ratingQuality: 5, ratingSpeed: 5, content: '' })
  activeOrders.value = await loadActiveOrders()
  reviewVisible.value = true
}
async function submitReview() {
  if (!reviewForm.orderId) {
    ElMessage.warning('请选择工单')
    return
  }
  reviewSaving.value = true
  try {
    await http.post('/api/after-sales/reviews', { ...reviewForm })
    ElMessage.success('评价已提交')
    reviewVisible.value = false
    await Promise.all([reviewLoad(), loadStats()])
  } finally {
    reviewSaving.value = false
  }
}

// ---------- 投诉 ----------
const {
  query: complaintQuery,
  rows: complaintRows,
  total: complaintTotal,
  loading: complaintLoading,
  load: complaintLoad,
  search: complaintSearch,
  reset: complaintReset,
  onSizeChange: complaintOnSizeChange
} = usePaged<any>((params) => http.get('/api/after-sales/complaints', params))

const activeOrders = ref<any[]>([])
const customers = ref<any[]>([])
const complaintVisible = ref(false)
const complaintSaving = ref(false)
const complaintForm = reactive({ orderId: null as number | null, customerId: null as number | null, title: '', content: '' })
async function openComplaint() {
  Object.assign(complaintForm, { orderId: null, customerId: null, title: '', content: '' })
  if (!activeOrders.value.length) activeOrders.value = await loadActiveOrders()
  if (!customers.value.length) customers.value = await loadCustomerOptions()
  complaintVisible.value = true
}
async function submitComplaint() {
  if (!complaintForm.title.trim() || !complaintForm.content.trim()) {
    ElMessage.warning('请填写投诉标题和内容')
    return
  }
  complaintSaving.value = true
  try {
    await http.post('/api/after-sales/complaints', {
      orderId: complaintForm.orderId || null,
      customerId: complaintForm.customerId || null,
      title: complaintForm.title.trim(),
      content: complaintForm.content.trim()
    })
    ElMessage.success('投诉已登记')
    complaintVisible.value = false
    complaintLoad()
  } finally {
    complaintSaving.value = false
  }
}

const handleVisible = ref(false)
const handleSaving = ref(false)
const handleForm = reactive({ id: null as number | null, title: '', content: '', status: 'PROCESSING', handleResult: '' })
function openHandle(row: any) {
  Object.assign(handleForm, {
    id: row.id,
    title: row.title,
    content: row.content,
    status: row.status === 'PENDING' ? 'PROCESSING' : row.status,
    handleResult: row.handleResult || ''
  })
  handleVisible.value = true
}
async function submitHandle() {
  if (!handleForm.handleResult.trim()) {
    ElMessage.warning('请填写处理结果')
    return
  }
  handleSaving.value = true
  try {
    await http.post(`/api/after-sales/complaints/${handleForm.id}/handle`, {
      status: handleForm.status,
      handleResult: handleForm.handleResult.trim()
    })
    ElMessage.success('投诉已处理')
    handleVisible.value = false
    complaintLoad()
  } finally {
    handleSaving.value = false
  }
}

// ---------- 回访 ----------
const {
  query: followQuery,
  rows: followRows,
  total: followTotal,
  loading: followLoading,
  load: followLoad,
  search: followSearch,
  reset: followReset,
  onSizeChange: followOnSizeChange
} = usePaged<any>((params) => http.get('/api/after-sales/follow-ups', params))

const followVisible = ref(false)
const followSaving = ref(false)
const followForm = reactive({ orderId: null as number | null, method: 'PHONE', content: '', satisfaction: 5 })
async function openFollow() {
  Object.assign(followForm, { orderId: null, method: 'PHONE', content: '', satisfaction: 5 })
  if (!activeOrders.value.length) activeOrders.value = await loadActiveOrders()
  followVisible.value = true
}
async function submitFollow() {
  if (!followForm.content.trim()) {
    ElMessage.warning('请填写回访内容')
    return
  }
  followSaving.value = true
  try {
    await http.post('/api/after-sales/follow-ups', {
      orderId: followForm.orderId || null,
      customerId: null,
      method: followForm.method,
      content: followForm.content.trim(),
      satisfaction: followForm.satisfaction
    })
    ElMessage.success('回访已登记')
    followVisible.value = false
    followLoad()
  } finally {
    followSaving.value = false
  }
}

function onTabChange(name: string | number) {
  if (name === 'reviews') {
    reviewLoad()
    loadStats()
  } else if (name === 'complaints') complaintLoad()
  else if (name === 'followups') followLoad()
}

onMounted(() => {
  reviewLoad()
  loadStats()
})
</script>

<style scoped>
.dist-bars {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
  flex: 1;
}
.dist-row {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
}
.dist-track {
  flex: 1;
  height: 6px;
  background: #f1f5f9;
  border-radius: 999px;
  overflow: hidden;
  min-width: 50px;
}
.dist-fill {
  height: 100%;
  background: linear-gradient(90deg, #fbbf24, #f59e0b);
  border-radius: 999px;
}
.handle-info {
  background: #f8fafc;
  border-radius: 10px;
  padding: 12px;
  margin-bottom: 14px;
}
</style>
