<template>
  <div class="page">
    <PageHeader title="上门服务" subtitle="技师现场签到、维修记录、现场照片与客户电子签名" />

    <div class="service-layout">
      <!-- 左侧工单列表 -->
      <div class="card side-list">
        <div class="filter-bar" style="margin-bottom: 10px">
          <el-input v-model="query.keyword" placeholder="工单号/客户/故障" clearable size="small" @keyup.enter="search" style="flex: 1; min-width: 120px" />
          <el-select v-model="query.status" placeholder="全部状态" clearable size="small" style="width: 120px" @change="search">
            <el-option v-for="s in statusFilterOptions" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
          <el-button size="small" @click="search">查询</el-button>
        </div>
        <div v-loading="loading" class="order-list">
          <div v-if="!loading && rows.length === 0" class="empty-box">暂无服务工单</div>
          <div
            v-for="o in rows"
            :key="o.id"
            class="order-item"
            :class="{ active: currentId === o.id }"
            @click="selectOrder(o.id)"
          >
            <div class="oi-top">
              <span class="mono" style="font-weight: 600">{{ o.orderNo }}</span>
              <el-tag size="small" :type="(ORDER_STATUS_MAP[o.status]?.type as any) || 'info'">{{ o.statusLabel || ORDER_STATUS_MAP[o.status]?.label || o.status }}</el-tag>
            </div>
            <div class="oi-line">{{ o.customerName || '散客' }} · {{ o.contactName || '-' }}</div>
            <div class="oi-line muted" style="overflow: hidden; text-overflow: ellipsis; white-space: nowrap">{{ o.faultDesc }}</div>
            <div class="oi-line muted">技师：{{ o.technicianName || '未派单' }} · {{ formatDateTime(o.appointmentTime) }}</div>
          </div>
        </div>
        <div class="pagination-bar" style="margin-top: 10px; justify-content: center">
          <el-pagination
            v-model:current-page="query.current"
            :page-size="query.size"
            :total="total"
            layout="prev, pager, next"
            small
            @current-change="load"
          />
        </div>
      </div>

      <!-- 右侧工作区 -->
      <div class="card work-area" v-loading="detailLoading">
        <template v-if="order">
          <div class="order-head">
            <div>
              <div class="oh-title">
                <span class="mono">{{ order.orderNo }}</span>
                <el-tag :type="(ORDER_STATUS_MAP[order.status]?.type as any) || 'info'">{{ ORDER_STATUS_MAP[order.status]?.label || order.status }}</el-tag>
                <span class="pill gray">{{ SERVICE_TYPE_OPTIONS.find((s) => s.value === order.faultCategory)?.label || order.faultCategory || '未分类' }}</span>
              </div>
              <div class="oh-meta">
                <span><el-icon><User /></el-icon>{{ order.contactName || '-' }} {{ order.contactPhone || '' }}</span>
                <span><el-icon><Location /></el-icon>{{ order.serviceAddress || '-' }}</span>
                <span><el-icon><Clock /></el-icon>预约 {{ formatDateTime(order.appointmentTime) }}</span>
              </div>
              <div class="oh-fault">故障描述：{{ order.faultDesc }}</div>
            </div>
            <div class="oh-actions">
              <el-button v-if="order.status === 'ACCEPTED' && canOps" type="primary" @click="orderAction('depart', '确认出发前往客户现场？')">出发</el-button>
              <el-button v-if="['PENDING_VISIT', 'ACCEPTED'].includes(order.status) && canOps" type="primary" @click="orderAction('arrive', '确认已到达现场并开始服务？')">到达签到</el-button>
              <el-button v-if="order.status === 'IN_SERVICE' && auth.hasPerm('fin:quote:manage')" @click="orderAction('request-quote', '确认检测完成并发起报价？')">发起报价</el-button>
              <el-button v-if="order.status === 'IN_SERVICE' && canOps" type="success" @click="finishService">完成服务并提交复核</el-button>
              <el-button v-if="auth.hasPerm('knw:ai:use')" @click="openAi">
                <el-icon><MagicStick /></el-icon><span>AI 辅助诊断</span>
              </el-button>
            </div>
          </div>

          <div class="section-title">维修记录</div>
          <el-form label-width="86px" :disabled="readonly">
            <el-form-item label="故障诊断">
              <el-input v-model="recForm.faultDiagnosis" type="textarea" :rows="2" placeholder="现场检测到的故障原因与诊断结论" />
            </el-form-item>
            <el-form-item label="维修步骤">
              <el-input v-model="recForm.repairSteps" type="textarea" :rows="4" placeholder="详细记录拆检、更换配件、调试等步骤" />
            </el-form-item>
            <el-form-item label="维修结果">
              <el-input v-model="recForm.result" type="textarea" :rows="2" placeholder="如：已修复正常使用 / 需订购配件 / 建议更换设备" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :disabled="readonly" :loading="recSaving" @click="saveRecord">保存维修记录</el-button>
              <span v-if="readonly" class="muted" style="margin-left: 10px">当前工单状态不可编辑服务记录</span>
            </el-form-item>
          </el-form>

          <div class="section-title">现场照片（{{ attachments.length }}）</div>
          <div v-if="!readonly" class="photo-upload-bar">
            <el-select v-model="photoStage" size="small" style="width: 110px">
              <el-option v-for="(label, key) in TICKET_STAGE_LABEL" :key="key" :label="label" :value="key" />
            </el-select>
            <el-upload :show-file-list="false" accept="image/*" :http-request="uploadPhoto">
              <el-button size="small" type="primary" plain :loading="uploading"><el-icon><Upload /></el-icon><span>上传照片</span></el-button>
            </el-upload>
            <span class="muted">支持 JPG/PNG 图片，单张不超过 5MB</span>
          </div>
          <div v-if="attachments.length" class="photo-grid">
            <div v-for="p in attachments" :key="p.id" class="photo-item">
              <el-image :src="p.url" :preview-src-list="previewList" fit="cover" style="width: 100%; height: 100px; border-radius: 8px" />
              <div class="muted">{{ TICKET_STAGE_LABEL[p.stage] || p.stage }}</div>
            </div>
          </div>
          <div v-else class="empty-box" style="padding: 14px 0">暂无现场照片</div>

          <div class="section-title">客户电子签名</div>
          <template v-if="signature">
            <div class="signed-box">
              <img :src="signature.signatureData" alt="客户签名" class="sig-img" />
              <div>
                <div style="font-weight: 600">签署人：{{ signature.signerName }}</div>
                <div class="muted">签署时间：{{ formatDateTime(signature.signedAt) }}</div>
                <el-button v-if="!readonly" size="small" style="margin-top: 8px" @click="resign">重新签署</el-button>
              </div>
            </div>
          </template>
          <template v-else>
            <div v-if="!readonly" class="sign-area">
              <el-input v-model="signerName" placeholder="请填写客户签署人姓名（必填）" style="width: 260px; margin-bottom: 10px" />
              <SignaturePad ref="sigRef" @change="sigData = $event" />
              <div style="margin-top: 10px">
                <el-button type="primary" :loading="signSaving" @click="submitSignature">保存客户签名</el-button>
              </div>
            </div>
            <div v-else class="empty-box">客户尚未签名</div>
          </template>
        </template>
        <div v-else class="empty-box" style="padding: 80px 0">
          <el-icon :size="40" style="color: #cbd5e1"><Van /></el-icon>
          <div style="margin-top: 10px">请从左侧选择需要服务的工单</div>
        </div>
      </div>
    </div>

    <!-- AI 辅助诊断 -->
    <el-dialog v-model="aiVisible" title="AI 辅助诊断建议" width="760px" destroy-on-close>
      <div v-loading="aiLoading">
        <template v-if="aiResult">
          <el-alert :type="aiResult.fallback ? 'info' : 'success'" :closable="false" show-icon style="margin-bottom: 12px">
            <template #title>
              来源：{{ aiResult.provider }} / {{ aiResult.model }}
              <span v-if="aiResult.fallback">（AI 未配置，已使用本地知识库降级）</span>
              · 耗时 {{ aiResult.durationMs }}ms
            </template>
          </el-alert>
          <div class="ai-block" v-if="aiResult.structured?.likelyCauses?.length">
            <h4>可能原因</h4>
            <ul>
              <li v-for="(c, i) in aiResult.structured.likelyCauses" :key="i">{{ c }}</li>
            </ul>
          </div>
          <div class="ai-block" v-if="aiResult.structured?.checkSteps?.length">
            <h4>排查步骤</h4>
            <ol>
              <li v-for="(c, i) in aiResult.structured.checkSteps" :key="i">{{ c }}</li>
            </ol>
          </div>
          <div class="ai-block" v-if="aiResult.structured?.repairSolution">
            <h4>维修方案</h4>
            <div class="ai-text">{{ aiResult.structured.repairSolution }}</div>
          </div>
          <div class="ai-block" v-if="aiResult.structured?.riskTips?.length">
            <h4>风险提示</h4>
            <ul>
              <li v-for="(c, i) in aiResult.structured.riskTips" :key="i">{{ c }}</li>
            </ul>
          </div>
          <div v-if="!aiResult.structured || !aiResult.structured.likelyCauses?.length">
            <div class="ai-text">{{ aiResult.content }}</div>
          </div>
          <div class="muted" style="margin-top: 12px">{{ aiResult.disclaimer }}</div>
        </template>
      </div>
      <template #footer>
        <el-button @click="aiVisible = false">关闭</el-button>
        <el-button v-if="aiResult && !readonly" type="primary" @click="applyAi">将建议填入故障诊断</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import SignaturePad from '@/components/SignaturePad.vue'
import { http } from '@/api/request'
import { usePaged } from '@/composables/usePaged'
import { useAuthStore } from '@/stores/auth'
import { formatDateTime } from '@/utils/format'
import { ORDER_STATUS_MAP, SERVICE_TYPE_OPTIONS, TICKET_STAGE_LABEL } from '@/utils/constants'

const auth = useAuthStore()
const route = useRoute()

const statusFilterOptions = [
  { label: '待接单', value: 'PENDING_ACCEPT' },
  { label: '已接单', value: 'ACCEPTED' },
  { label: '待上门', value: 'PENDING_VISIT' },
  { label: '服务中', value: 'IN_SERVICE' },
  { label: '待报价', value: 'PENDING_QUOTE' },
  { label: '待客户确认', value: 'PENDING_CONFIRM' },
  { label: '待复核', value: 'PENDING_REVIEW' },
  { label: '待收款', value: 'PENDING_PAYMENT' }
]

const { query, rows, total, loading, load, search } = usePaged<any>((params) => http.get('/api/work-orders', params), {
  status: 'IN_SERVICE',
  size: 20
})

const order = ref<any>(null)
const currentId = ref<number | null>(null)
const record = ref<any>(null)
const attachments = ref<any[]>([])
const signature = ref<any>(null)
const detailLoading = ref(false)
const recForm = reactive({ faultDiagnosis: '', repairSteps: '', result: '' })
const recSaving = ref(false)
const photoStage = ref('BEFORE')
const uploading = ref(false)
const sigRef = ref<any>()
const sigData = ref('')
const signerName = ref('')
const signSaving = ref(false)

const canOps = computed(() => auth.hasPerm('wko:order:accept') || auth.hasPerm('srv:record:manage'))
const readonly = computed(() => {
  if (!order.value) return true
  return ['PENDING_AUDIT', 'PENDING_DISPATCH', 'PENDING_ACCEPT', 'ACCEPTED', 'PENDING_VISIT', 'COMPLETED', 'CLOSED', 'CANCELLED'].includes(order.value.status)
})
const previewList = computed(() => attachments.value.map((p: any) => p.url))

async function loadRecord(id: number) {
  detailLoading.value = true
  try {
    const data = await http.get(`/api/service-records/order/${id}`)
    order.value = data.order
    record.value = data.record
    attachments.value = data.attachments || []
    signature.value = data.signature
    recForm.faultDiagnosis = data.record?.faultDiagnosis || ''
    recForm.repairSteps = data.record?.repairSteps || ''
    recForm.result = data.record?.result || ''
    sigData.value = ''
    signerName.value = data.order?.contactName || ''
  } catch {
    order.value = null
  } finally {
    detailLoading.value = false
  }
}

async function selectOrder(id: number) {
  currentId.value = id
  await loadRecord(id)
  window.history.replaceState(null, '', `/service?orderId=${id}`)
}

async function saveRecord() {
  if (!order.value) return
  if (!recForm.faultDiagnosis.trim() && !recForm.repairSteps.trim() && !recForm.result.trim()) {
    ElMessage.warning('请至少填写一项维修记录内容')
    return
  }
  recSaving.value = true
  try {
    await http.put(`/api/service-records/order/${order.value.id}`, {
      orderId: order.value.id,
      faultDiagnosis: recForm.faultDiagnosis,
      repairSteps: recForm.repairSteps,
      result: recForm.result
    })
    ElMessage.success('维修记录已保存')
    await loadRecord(order.value.id)
  } finally {
    recSaving.value = false
  }
}

async function uploadPhoto(opt: any) {
  if (!order.value) return
  const file: File = opt.file
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('单张照片不能超过 5MB')
    return
  }
  uploading.value = true
  try {
    const up: any = await http.upload('/api/files/upload?category=service', file)
    await http.post(`/api/service-records/order/${order.value.id}/photos`, {
      stage: photoStage.value,
      url: up.url,
      fileName: up.fileName || file.name
    })
    ElMessage.success('照片已上传')
    await loadRecord(order.value.id)
  } finally {
    uploading.value = false
  }
}

function resign() {
  signature.value = null
  sigData.value = ''
  if (order.value) signerName.value = order.value.contactName || ''
}

async function submitSignature() {
  if (!order.value) return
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
    await http.post(`/api/service-records/order/${order.value.id}/signature`, {
      signerName: signerName.value.trim(),
      signatureData: sigData.value
    })
    ElMessage.success('客户签名已保存')
    await loadRecord(order.value.id)
  } finally {
    signSaving.value = false
  }
}

async function orderAction(action: string, confirmText: string) {
  try {
    await ElMessageBox.confirm(confirmText, '操作确认', { type: 'info' })
  } catch {
    return
  }
  await http.post(`/api/work-orders/${order.value.id}/${action}`)
  ElMessage.success('操作成功')
  load()
  await loadRecord(order.value.id)
}

async function finishService() {
  try {
    await ElMessageBox.confirm('确认维修完成并提交复核？提交后工单进入待复核状态。', '完成服务', { type: 'info' })
  } catch {
    return
  }
  await http.post(`/api/service-records/order/${order.value.id}/finish`)
  ElMessage.success('服务已完成，工单已提交复核')
  load()
  await loadRecord(order.value.id)
}

// AI
const aiVisible = ref(false)
const aiLoading = ref(false)
const aiResult = ref<any>(null)
async function openAi() {
  if (!order.value) return
  aiVisible.value = true
  aiLoading.value = true
  aiResult.value = null
  try {
    aiResult.value = await http.post('/api/ai/recommend', {
      deviceType: order.value.faultCategory || '',
      deviceModel: '',
      faultCategory: order.value.faultCategory || '',
      faultDesc: order.value.faultDesc || ''
    })
  } finally {
    aiLoading.value = false
  }
}
function applyAi() {
  if (!aiResult.value) return
  const s = aiResult.value.structured || {}
  const parts: string[] = []
  if (s.likelyCauses?.length) parts.push(`可能原因：${s.likelyCauses.join('；')}`)
  if (s.repairSolution) parts.push(`建议方案：${s.repairSolution}`)
  recForm.faultDiagnosis = parts.length ? parts.join('\n') : aiResult.value.content
  aiVisible.value = false
  ElMessage.success('已填入故障诊断，请核对后保存')
}

onMounted(async () => {
  await load()
  const qid = Number(route.query.orderId)
  if (qid) {
    await selectOrder(qid)
  } else if (rows.value.length) {
    await selectOrder(rows.value[0].id)
  }
})
</script>

<style scoped>
.service-layout {
  display: grid;
  grid-template-columns: 320px minmax(0, 1fr);
  gap: 16px;
  align-items: start;
}
.side-list {
  position: sticky;
  top: 76px;
}
.order-list {
  max-height: calc(100vh - 280px);
  overflow-y: auto;
}
.order-item {
  padding: 10px 12px;
  border-radius: 10px;
  border: 1px solid #eef2f7;
  margin-bottom: 8px;
  cursor: pointer;
  transition: all 0.15s;
}
.order-item:hover {
  border-color: #bfdbfe;
  background: #f8fbff;
}
.order-item.active {
  border-color: #2563eb;
  background: #eff6ff;
  box-shadow: 0 0 0 2px rgba(37, 99, 235, 0.12);
}
.oi-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
}
.oi-line {
  font-size: 12.5px;
  margin-top: 4px;
}
.order-head {
  display: flex;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
  background: #f8fafc;
  border-radius: 12px;
  padding: 14px 16px;
}
.oh-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 700;
  flex-wrap: wrap;
}
.oh-meta {
  display: flex;
  gap: 14px;
  flex-wrap: wrap;
  margin-top: 8px;
  font-size: 12.5px;
  color: #475569;
}
.oh-meta span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.oh-fault {
  margin-top: 8px;
  font-size: 13px;
  color: #334155;
  line-height: 1.6;
  white-space: pre-wrap;
}
.oh-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  align-items: flex-start;
}
.photo-upload-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 10px;
}
.photo-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(120px, 1fr));
  gap: 10px;
}
.photo-item {
  text-align: center;
}
.signed-box {
  display: flex;
  gap: 16px;
  align-items: flex-start;
  flex-wrap: wrap;
}
.sig-img {
  max-width: 320px;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  background: #fff;
}
.sign-area {
  max-width: 520px;
}
.ai-block {
  margin-bottom: 12px;
}
.ai-block h4 {
  margin: 0 0 6px;
  font-size: 14px;
}
.ai-block ul,
.ai-block ol {
  margin: 0;
  padding-left: 20px;
  line-height: 1.8;
  font-size: 13.5px;
}
.ai-text {
  white-space: pre-wrap;
  line-height: 1.8;
  font-size: 13.5px;
  background: #f8fafc;
  border-radius: 10px;
  padding: 12px;
}
@media (max-width: 992px) {
  .service-layout {
    grid-template-columns: 1fr;
  }
  .side-list {
    position: static;
  }
  .order-list {
    max-height: 260px;
  }
}
</style>
