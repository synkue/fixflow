<template>
  <div class="mobile-page">
    <div class="m-head">
      <div>
        <div class="m-hello">你好，{{ auth.user?.nickname || auth.user?.username }}</div>
        <div class="m-sub">{{ auth.user?.tenantName || 'FixFlow' }} · 技师移动工作台</div>
      </div>
      <el-button circle @click="load"><el-icon><Refresh /></el-icon></el-button>
    </div>

    <div class="m-stats">
      <div class="m-stat"><b>{{ counts.pendingAccept }}</b><span>待接单</span></div>
      <div class="m-stat"><b>{{ counts.inProgress }}</b><span>进行中</span></div>
      <div class="m-stat"><b>{{ counts.pendingReview }}</b><span>待复核/收款</span></div>
      <div class="m-stat"><b>{{ counts.done }}</b><span>已完成</span></div>
    </div>

    <div class="m-tabs">
      <button v-for="t in tabOptions" :key="t.value" class="m-tab" :class="{ active: tab === t.value }" @click="tab = t.value">
        {{ t.label }}
      </button>
    </div>

    <div class="m-search">
      <el-input v-model="keyword" placeholder="搜索工单号 / 客户 / 地址" clearable>
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
    </div>

    <div v-loading="loading" class="m-list">
      <div v-if="!loading && filtered.length === 0" class="empty-box" style="padding: 40px 0">暂无相关工单</div>
      <div v-for="o in filtered" :key="o.id" class="m-card" @click="openOrder(o)">
        <div class="mc-top">
          <span class="mc-no">{{ o.orderNo }}</span>
          <el-tag size="small" :type="(ORDER_STATUS_MAP[o.status]?.type as any) || 'info'">{{ ORDER_STATUS_MAP[o.status]?.label || o.status }}</el-tag>
        </div>
        <div class="mc-line">
          <el-icon><User /></el-icon>
          <span>{{ o.contactName || o.customerName || '客户' }} · {{ o.contactPhone || '-' }}</span>
          <a v-if="o.contactPhone" :href="`tel:${o.contactPhone}`" class="call-link" @click.stop>拨打</a>
        </div>
        <div class="mc-line">
          <el-icon><Location /></el-icon>
          <span>{{ o.serviceAddress || '地址待确认' }}</span>
        </div>
        <div class="mc-line">
          <el-icon><WarnTriangleFilled /></el-icon>
          <span>{{ o.faultDesc }}</span>
        </div>
        <div class="mc-line muted">
          <el-icon><Clock /></el-icon>
          <span>预约 {{ formatDateTime(o.appointmentTime) }}</span>
          <span v-if="o.priority === 'URGENT' || o.priority === 'HIGH'" class="pill red" style="margin-left: auto">{{ PRIORITY_MAP[o.priority]?.label }}</span>
        </div>
        <div class="mc-actions" @click.stop>
          <el-button v-if="o.status === 'PENDING_ACCEPT'" type="success" size="small" @click="act(o, 'accept', '确认接单？')">接单</el-button>
          <el-button v-if="o.status === 'PENDING_ACCEPT'" type="danger" plain size="small" @click="reject(o)">拒单</el-button>
          <el-button v-if="o.status === 'ACCEPTED'" type="primary" size="small" @click="act(o, 'depart', '确认出发前往客户现场？')">出发</el-button>
          <el-button v-if="['PENDING_VISIT', 'ACCEPTED'].includes(o.status)" type="primary" size="small" @click="act(o, 'arrive', '确认已到达现场并开始服务？')">到达签到</el-button>
          <el-button v-if="o.status === 'IN_SERVICE'" type="primary" size="small" @click="openOrder(o)">填写服务记录</el-button>
          <el-button v-if="o.status === 'IN_SERVICE'" size="small" @click="requestQuote(o)">发起报价</el-button>
          <el-button v-if="o.status === 'IN_SERVICE'" type="success" size="small" @click="finish(o)">提交复核</el-button>
          <el-button v-if="!['PENDING_ACCEPT', 'ACCEPTED', 'PENDING_VISIT', 'IN_SERVICE'].includes(o.status)" size="small" @click="openOrder(o)">查看详情</el-button>
        </div>
      </div>
    </div>

    <!-- 工单服务抽屉 -->
    <el-drawer v-model="drawerVisible" :title="current?.orderNo || '工单服务'" size="560px" destroy-on-close>
      <div v-loading="detailLoading" class="m-detail">
        <template v-if="current">
          <div class="md-card">
            <div class="mc-top" style="margin-bottom: 8px">
              <span class="mc-no">{{ current.orderNo }}</span>
              <el-tag :type="(ORDER_STATUS_MAP[current.status]?.type as any) || 'info'">{{ ORDER_STATUS_MAP[current.status]?.label || current.status }}</el-tag>
            </div>
            <div class="info-grid" style="grid-template-columns: 1fr">
              <div class="info-item"><span class="info-label">客户</span><span>{{ current.contactName || current.customerName || '-' }} {{ current.contactPhone || '' }}</span></div>
              <div class="info-item"><span class="info-label">地址</span><span>{{ current.serviceAddress || '-' }}</span></div>
              <div class="info-item"><span class="info-label">故障描述</span><span>{{ current.faultDesc }}</span></div>
              <div class="info-item"><span class="info-label">预约时间</span><span>{{ formatDateTime(current.appointmentTime) }}</span></div>
            </div>
            <div class="md-actions">
              <el-button v-if="current.status === 'ACCEPTED'" type="primary" size="small" @click="act(current, 'depart', '确认出发前往客户现场？')">出发</el-button>
              <el-button v-if="['PENDING_VISIT', 'ACCEPTED'].includes(current.status)" type="primary" size="small" @click="act(current, 'arrive', '确认已到达现场并开始服务？')">到达签到</el-button>
              <el-button v-if="current.status === 'IN_SERVICE'" size="small" @click="act(current, 'request-quote', '确认检测完成并发起报价？')">发起报价</el-button>
              <el-button v-if="current.status === 'IN_SERVICE'" type="success" size="small" @click="finish(current)">完成服务并提交复核</el-button>
            </div>
          </div>

          <template v-if="current.status !== 'PENDING_AUDIT' && current.status !== 'PENDING_DISPATCH' && current.status !== 'PENDING_ACCEPT' && current.status !== 'ACCEPTED' && current.status !== 'PENDING_VISIT' && current.status !== 'CANCELLED'">
            <div class="md-section">维修记录</div>
            <el-form label-position="top" :disabled="isReadonly">
              <el-form-item label="故障诊断">
                <el-input v-model="recForm.faultDiagnosis" type="textarea" :rows="2" placeholder="故障原因与诊断结论" />
              </el-form-item>
              <el-form-item label="维修步骤">
                <el-input v-model="recForm.repairSteps" type="textarea" :rows="3" placeholder="拆检、更换配件、调试等步骤" />
              </el-form-item>
              <el-form-item label="维修结果">
                <el-input v-model="recForm.result" type="textarea" :rows="2" placeholder="如：已修复正常使用" />
              </el-form-item>
              <el-button v-if="!isReadonly" type="primary" :loading="recSaving" @click="saveRecord">保存维修记录</el-button>
            </el-form>

            <div class="md-section">现场照片（{{ attachments.length }}）</div>
            <div v-if="!isReadonly" class="md-upload">
              <el-select v-model="photoStage" size="small" style="width: 105px">
                <el-option v-for="(label, key) in TICKET_STAGE_LABEL" :key="key" :label="label" :value="key" />
              </el-select>
              <el-upload :show-file-list="false" accept="image/*" :http-request="uploadPhoto">
                <el-button size="small" type="primary" plain :loading="uploading">拍照/上传</el-button>
              </el-upload>
            </div>
            <div v-if="attachments.length" class="photo-grid">
              <div v-for="p in attachments" :key="p.id" class="photo-item">
                <el-image :src="p.url" :preview-src-list="attachments.map((x: any) => x.url)" fit="cover" style="width: 100%; height: 84px; border-radius: 8px" />
                <div class="muted">{{ TICKET_STAGE_LABEL[p.stage] || p.stage }}</div>
              </div>
            </div>
            <div v-else class="muted" style="padding: 6px 0">暂无照片</div>

            <div class="md-section">客户签名</div>
            <template v-if="signature">
              <img :src="signature.signatureData" class="sig-img" alt="客户签名" />
              <div class="muted" style="margin-top: 6px">签署人：{{ signature.signerName }} · {{ formatDateTime(signature.signedAt) }}</div>
            </template>
            <template v-else>
              <div v-if="!isReadonly">
                <el-input v-model="signerName" placeholder="客户签署人姓名" size="small" style="margin-bottom: 8px" />
                <SignaturePad ref="sigRef" @change="sigData = $event" />
                <el-button type="primary" size="small" style="margin-top: 8px" :loading="signSaving" @click="submitSignature">保存签名</el-button>
              </div>
              <div v-else class="muted">客户尚未签名</div>
            </template>
          </template>
          <div v-else class="empty-box" style="padding: 20px 0">当前状态暂不能填写服务记录，请先完成接单/到达签到。</div>
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import SignaturePad from '@/components/SignaturePad.vue'
import { http } from '@/api/request'
import { useAuthStore } from '@/stores/auth'
import { formatDateTime } from '@/utils/format'
import { ORDER_STATUS_MAP, PRIORITY_MAP, TICKET_STAGE_LABEL } from '@/utils/constants'

const auth = useAuthStore()
const loading = ref(false)
const orders = ref<any[]>([])
const tab = ref('all')
const keyword = ref('')

const tabOptions = [
  { label: '全部', value: 'all' },
  { label: '待接单', value: 'PENDING_ACCEPT' },
  { label: '已接单', value: 'ACCEPTED' },
  { label: '待上门', value: 'PENDING_VISIT' },
  { label: '服务中', value: 'IN_SERVICE' },
  { label: '待报价', value: 'PENDING_QUOTE' },
  { label: '待确认', value: 'PENDING_CONFIRM' },
  { label: '待复核', value: 'PENDING_REVIEW' },
  { label: '待收款', value: 'PENDING_PAYMENT' },
  { label: '已完成', value: 'DONE' }
]

const inProgressStatuses = ['ACCEPTED', 'PENDING_VISIT', 'IN_SERVICE', 'PENDING_QUOTE', 'PENDING_CONFIRM']

const counts = computed(() => {
  const list = orders.value
  return {
    pendingAccept: list.filter((o) => o.status === 'PENDING_ACCEPT').length,
    inProgress: list.filter((o) => inProgressStatuses.includes(o.status)).length,
    pendingReview: list.filter((o) => ['PENDING_REVIEW', 'PENDING_PAYMENT'].includes(o.status)).length,
    done: list.filter((o) => ['COMPLETED', 'CLOSED'].includes(o.status)).length
  }
})

const filtered = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  return orders.value.filter((o) => {
    let okTab = true
    if (tab.value === 'DONE') okTab = ['COMPLETED', 'CLOSED'].includes(o.status)
    else if (tab.value !== 'all') okTab = o.status === tab.value
    if (!okTab) return false
    if (!kw) return true
    return [o.orderNo, o.customerName, o.contactName, o.serviceAddress, o.faultDesc].some((v) => String(v || '').toLowerCase().includes(kw))
  })
})

async function load() {
  loading.value = true
  try {
    const res = await http.get('/api/work-orders', { current: 1, size: 100, mine: true })
    orders.value = res.records || []
  } finally {
    loading.value = false
  }
}

async function act(o: any, action: string, confirmText: string) {
  try {
    await ElMessageBox.confirm(confirmText, '操作确认', { type: 'info' })
  } catch {
    return
  }
  await http.post(`/api/work-orders/${o.id}/${action}`)
  ElMessage.success('操作成功')
  await load()
  if (drawerVisible.value && current.value?.id === o.id) {
    await loadDetail(o.id)
  }
}
async function reject(o: any) {
  let reason = ''
  try {
    const res = await ElMessageBox.prompt('请填写拒单原因', '拒单', {
      inputType: 'textarea',
      inputValidator: (v: string) => !!(v && v.trim()) || '请填写拒单原因'
    })
    reason = (res.value || '').trim()
  } catch {
    return
  }
  await http.post(`/api/work-orders/${o.id}/reject`, { reason })
  ElMessage.success('已拒单，工单退回派单队列')
  await load()
}
async function requestQuote(o: any) {
  try {
    await ElMessageBox.confirm('确认检测完成并发起报价？发起后请通知调度或财务制作报价单。', '发起报价', { type: 'info' })
  } catch {
    return
  }
  await http.post(`/api/work-orders/${o.id}/request-quote`)
  ElMessage.success('已发起报价，工单进入待报价状态')
  await load()
}
async function finish(o: any) {
  try {
    await ElMessageBox.confirm('确认已完成维修并提交复核？请确保已填写维修记录并获取客户签名。', '完成服务', { type: 'info' })
  } catch {
    return
  }
  await http.post(`/api/service-records/order/${o.id}/finish`)
  ElMessage.success('已提交复核')
  await load()
  if (drawerVisible.value && current.value?.id === o.id) {
    await loadDetail(o.id)
  }
}

// ---------- 抽屉 ----------
const drawerVisible = ref(false)
const detailLoading = ref(false)
const current = ref<any>(null)
const record = ref<any>(null)
const attachments = ref<any[]>([])
const signature = ref<any>(null)
const recForm = reactive({ faultDiagnosis: '', repairSteps: '', result: '' })
const recSaving = ref(false)
const photoStage = ref('BEFORE')
const uploading = ref(false)
const sigRef = ref<any>()
const sigData = ref('')
const signerName = ref('')
const signSaving = ref(false)

const isReadonly = computed(() => {
  if (!current.value) return true
  return ['COMPLETED', 'CLOSED', 'CANCELLED'].includes(current.value.status)
})

async function loadDetail(id: number) {
  detailLoading.value = true
  try {
    const data = await http.get(`/api/service-records/order/${id}`)
    current.value = data.order
    record.value = data.record
    attachments.value = data.attachments || []
    signature.value = data.signature
    recForm.faultDiagnosis = data.record?.faultDiagnosis || ''
    recForm.repairSteps = data.record?.repairSteps || ''
    recForm.result = data.record?.result || ''
    sigData.value = ''
    signerName.value = data.order?.contactName || ''
  } finally {
    detailLoading.value = false
  }
}
async function openOrder(o: any) {
  drawerVisible.value = true
  current.value = o
  await loadDetail(o.id)
}
async function saveRecord() {
  if (!current.value) return
  recSaving.value = true
  try {
    await http.put(`/api/service-records/order/${current.value.id}`, {
      orderId: current.value.id,
      faultDiagnosis: recForm.faultDiagnosis,
      repairSteps: recForm.repairSteps,
      result: recForm.result
    })
    ElMessage.success('维修记录已保存')
    await loadDetail(current.value.id)
  } finally {
    recSaving.value = false
  }
}
async function uploadPhoto(opt: any) {
  if (!current.value) return
  const file: File = opt.file
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('单张照片不能超过 5MB')
    return
  }
  uploading.value = true
  try {
    const up: any = await http.upload('/api/files/upload?category=service', file)
    await http.post(`/api/service-records/order/${current.value.id}/photos`, {
      stage: photoStage.value,
      url: up.url,
      fileName: up.fileName || file.name
    })
    ElMessage.success('照片已上传')
    await loadDetail(current.value.id)
  } finally {
    uploading.value = false
  }
}
async function submitSignature() {
  if (!current.value) return
  if (!signerName.value.trim()) {
    ElMessage.warning('请填写客户签署人姓名')
    return
  }
  if (!sigRef.value || sigRef.value.isEmpty() || !sigData.value) {
    ElMessage.warning('请先在签名区域手写签名')
    return
  }
  signSaving.value = true
  try {
    await http.post(`/api/service-records/order/${current.value.id}/signature`, {
      signerName: signerName.value.trim(),
      signatureData: sigData.value
    })
    ElMessage.success('客户签名已保存')
    await loadDetail(current.value.id)
  } finally {
    signSaving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.mobile-page {
  max-width: 720px;
  margin: 0 auto;
  padding: 16px 16px 40px;
}
.m-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px;
}
.m-hello {
  font-size: 19px;
  font-weight: 700;
}
.m-sub {
  font-size: 12px;
  color: #64748b;
  margin-top: 3px;
}
.m-stats {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
  margin-bottom: 14px;
}
.m-stat {
  background: #fff;
  border-radius: 12px;
  padding: 10px 6px;
  text-align: center;
  box-shadow: var(--ff-shadow);
}
.m-stat b {
  display: block;
  font-size: 20px;
  color: #2563eb;
}
.m-stat span {
  font-size: 11.5px;
  color: #64748b;
}
.m-tabs {
  display: flex;
  gap: 8px;
  overflow-x: auto;
  padding-bottom: 6px;
  margin-bottom: 10px;
}
.m-tab {
  flex-shrink: 0;
  border: 1px solid #e2e8f0;
  background: #fff;
  color: #475569;
  border-radius: 999px;
  padding: 6px 14px;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.15s;
}
.m-tab.active {
  background: #2563eb;
  border-color: #2563eb;
  color: #fff;
  font-weight: 600;
}
.m-search {
  margin-bottom: 12px;
}
.m-card {
  background: #fff;
  border-radius: 14px;
  padding: 14px;
  box-shadow: var(--ff-shadow);
  margin-bottom: 12px;
  cursor: pointer;
}
.mc-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}
.mc-no {
  font-family: 'SFMono-Regular', Consolas, monospace;
  font-weight: 700;
  font-size: 14px;
}
.mc-line {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  font-size: 13px;
  line-height: 1.6;
  color: #334155;
  margin-bottom: 4px;
  word-break: break-word;
}
.mc-line .el-icon {
  margin-top: 3px;
  color: #64748b;
  flex-shrink: 0;
}
.call-link {
  margin-left: auto;
  flex-shrink: 0;
  font-weight: 600;
}
.mc-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed #e2e8f0;
}
.mc-actions .el-button + .el-button {
  margin-left: 0;
}
.md-card {
  background: #f8fafc;
  border-radius: 12px;
  padding: 14px;
  margin-bottom: 12px;
}
.md-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-top: 10px;
}
.md-section {
  font-size: 14px;
  font-weight: 700;
  margin: 14px 0 8px;
  padding-left: 8px;
  border-left: 3px solid #2563eb;
}
.md-upload {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}
.sig-img {
  max-width: 100%;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  background: #fff;
}
.photo-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(96px, 1fr));
  gap: 8px;
}
.photo-item {
  text-align: center;
}
</style>
