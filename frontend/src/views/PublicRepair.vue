<template>
  <div class="public-page">
    <header class="pub-header">
      <div class="pub-brand">
        <div class="pub-logo">F</div>
        <div>
          <div class="pub-title">{{ tenant.name || 'FixFlow 在线报修' }}</div>
          <div class="pub-sub">快速报修 · 进度可查 · 服务可追溯</div>
        </div>
      </div>
      <div class="pub-contact" v-if="tenant.contactPhone">
        <el-icon><Phone /></el-icon>
        <span>服务热线 {{ tenant.contactPhone }}</span>
      </div>
    </header>

    <section class="pub-hero">
      <h1>在线报修服务</h1>
      <p>提交故障信息后，我们的客服将尽快与您联系；请妥善保存工单号与查询凭证。</p>
      <div class="hero-chips">
        <span><el-icon><CircleCheck /></el-icon> 自动建档</span>
        <span><el-icon><Timer /></el-icon> 全流程进度追踪</span>
        <span><el-icon><Lock /></el-icon> 凭证查询保护隐私</span>
      </div>
    </section>

    <main class="pub-main">
      <div class="pub-card">
        <el-tabs v-model="activeTab" stretch>
          <!-- 报修 -->
          <el-tab-pane label="我要报修" name="repair">
            <template v-if="!repairResult">
              <el-form ref="repairFormRef" :model="repairForm" :rules="repairRules" label-position="top">
                <div class="form-grid">
                  <el-form-item label="联系人" prop="name">
                    <el-input v-model="repairForm.name" placeholder="您的称呼" />
                  </el-form-item>
                  <el-form-item label="联系电话" prop="phone">
                    <el-input v-model="repairForm.phone" maxlength="11" placeholder="11 位手机号" />
                  </el-form-item>
                </div>
                <el-form-item label="服务地址" prop="address">
                  <el-input v-model="repairForm.address" placeholder="省市区街道详细地址" />
                </el-form-item>
                <div class="form-grid">
                  <el-form-item label="设备类型" prop="deviceType">
                    <el-select v-model="repairForm.deviceType" filterable allow-create placeholder="选择或输入设备类型" style="width: 100%">
                      <el-option v-for="d in deviceTypes" :key="d" :label="d" :value="d" />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="设备型号（选填）">
                    <el-input v-model="repairForm.deviceModel" placeholder="如：KFR-35GW" />
                  </el-form-item>
                </div>
                <div class="form-grid">
                  <el-form-item label="故障类别" prop="faultCategory">
                    <el-select v-model="repairForm.faultCategory" placeholder="请选择故障类别" style="width: 100%">
                      <el-option v-for="o in SERVICE_TYPE_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="紧急程度" prop="urgency">
                    <el-select v-model="repairForm.urgency" style="width: 100%">
                      <el-option label="普通" value="NORMAL" />
                      <el-option label="较急" value="HIGH" />
                      <el-option label="紧急" value="URGENT" />
                      <el-option label="不急" value="LOW" />
                    </el-select>
                  </el-form-item>
                </div>
                <el-form-item label="期望上门时间（选填）">
                  <el-date-picker
                    v-model="repairForm.appointmentTime"
                    type="datetime"
                    value-format="YYYY-MM-DDTHH:mm:ss+08:00"
                    placeholder="选择期望上门时间"
                    style="width: 100%"
                  />
                </el-form-item>
                <el-form-item label="故障描述" prop="faultDesc">
                  <el-input v-model="repairForm.faultDesc" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="请描述故障现象、出现频率、已尝试的处理等" />
                </el-form-item>
                <el-form-item label="现场照片（选填，最多 3 张）">
                  <div class="upload-row">
                    <div v-for="(img, idx) in repairForm.images" :key="img" class="thumb">
                      <img :src="img" alt="" />
                      <button type="button" class="thumb-del" @click="repairForm.images.splice(idx, 1)">×</button>
                    </div>
                    <label v-if="repairForm.images.length < 3" class="upload-add" :class="{ loading: uploading }">
                      <input type="file" accept="image/*" hidden @change="onPickImage" />
                      <el-icon><Plus /></el-icon>
                      <span>{{ uploading ? '上传中' : '上传照片' }}</span>
                    </label>
                  </div>
                </el-form-item>
                <el-form-item label="图形验证码" prop="captchaCode">
                  <div class="captcha-row">
                    <el-input v-model="repairForm.captchaCode" placeholder="请输入计算结果" maxlength="4" />
                    <img v-if="captchaImage" :src="captchaImage" class="captcha-img" title="点击刷新" @click="loadCaptcha" />
                  </div>
                </el-form-item>
                <el-button type="primary" size="large" class="submit-btn" :loading="submitting" @click="submitRepair">
                  提交报修
                </el-button>
                <p class="form-tip">提交即表示您同意我们使用以上信息为您提供维修服务。同一手机号将自动关联历史客户档案。</p>
              </el-form>
            </template>
            <template v-else>
              <div class="success-box">
                <div class="success-icon"><el-icon :size="34"><CircleCheck /></el-icon></div>
                <h3>报修提交成功</h3>
                <p class="muted">请保存以下工单号与查询凭证，用于后续进度查询</p>
                <div class="credential">
                  <div class="cred-row">
                    <span>工单号</span>
                    <b class="mono">{{ repairResult.ticketNo }}</b>
                    <el-button link type="primary" @click="copy(repairResult.ticketNo)">复制</el-button>
                  </div>
                  <div class="cred-row">
                    <span>查询凭证</span>
                    <b class="mono">{{ repairResult.queryToken }}</b>
                    <el-button link type="primary" @click="copy(repairResult.queryToken)">复制</el-button>
                  </div>
                  <div class="cred-row">
                    <span>当前状态</span>
                    <span class="pill orange">{{ repairResult.statusLabel }}</span>
                  </div>
                </div>
                <div class="success-actions">
                  <el-button @click="resetRepair">再报一单</el-button>
                  <el-button type="primary" @click="goQuery">查看维修进度</el-button>
                </div>
              </div>
            </template>
          </el-tab-pane>

          <!-- 进度查询 -->
          <el-tab-pane label="进度查询" name="query">
            <el-form :model="queryForm" label-position="top" @submit.prevent>
              <el-form-item label="工单号">
                <el-input v-model="queryForm.ticketNo" placeholder="如 WO202612300001" clearable />
              </el-form-item>
              <el-form-item label="查询凭证">
                <el-input v-model="queryForm.queryToken" placeholder="报修成功时提供的查询凭证" clearable />
              </el-form-item>
              <el-button type="primary" size="large" class="submit-btn" :loading="querying" @click="submitQuery">
                查询进度
              </el-button>
            </el-form>

            <div v-if="progress" class="progress-box">
              <div class="progress-head">
                <div>
                  <div class="muted">工单号</div>
                  <b class="mono">{{ progress.ticketNo }}</b>
                </div>
                <span class="pill" :class="statusPill(progress.status)">{{ progress.statusLabel }}</span>
              </div>
              <div class="progress-desc">{{ progress.faultDesc }}</div>
              <el-timeline class="timeline-box">
                <el-timeline-item
                  v-for="(t, i) in progress.timeline"
                  :key="i"
                  :timestamp="formatDateTime(t.time)"
                  :type="i === progress.timeline.length - 1 ? 'primary' : 'info'"
                  :hollow="i !== progress.timeline.length - 1"
                  placement="top"
                >
                  <b>{{ t.statusLabel }}</b>
                  <div class="muted">{{ t.reason }}</div>
                </el-timeline-item>
              </el-timeline>
            </div>
          </el-tab-pane>

          <!-- 设备查询 -->
          <el-tab-pane label="设备查询" name="device">
            <el-form label-position="top" @submit.prevent>
              <el-form-item label="设备编号">
                <el-input v-model="deviceQueryNo" placeholder="如 DEV-0001" clearable @keyup.enter="queryDevice" />
              </el-form-item>
              <el-button type="primary" size="large" class="submit-btn" :loading="deviceQuerying" @click="queryDevice">
                查询设备信息
              </el-button>
            </el-form>
            <div v-if="deviceInfo" class="device-box">
              <div class="device-head">
                <div>
                  <b>{{ deviceInfo.name }}</b>
                  <div class="muted mono">{{ deviceInfo.deviceNo }}</div>
                </div>
                <span class="pill" :class="warrantyPill(deviceInfo.warrantyEnd)">{{ warrantyText(deviceInfo.warrantyEnd) }}</span>
              </div>
              <div class="info-grid">
                <div class="info-item"><span class="info-label">设备分类</span><span>{{ deviceInfo.categoryName || '-' }}</span></div>
                <div class="info-item"><span class="info-label">品牌型号</span><span>{{ deviceInfo.brand || '-' }} {{ deviceInfo.model || '' }}</span></div>
                <div class="info-item"><span class="info-label">保修期</span><span>{{ formatDate(deviceInfo.warrantyStart) }} 至 {{ formatDate(deviceInfo.warrantyEnd) }}</span></div>
                <div class="info-item"><span class="info-label">安装位置</span><span>{{ deviceInfo.location || '-' }}</span></div>
                <div class="info-item"><span class="info-label">所属客户</span><span>{{ deviceInfo.customerMasked || '-' }}</span></div>
              </div>
              <p class="form-tip">为保护客户隐私，设备信息已脱敏展示。</p>
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>
    </main>

    <footer class="pub-footer">
      <span>FixFlow 维修服务管理平台 · 在线报修</span>
      <a href="/login">员工登录</a>
    </footer>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { http } from '@/api/request'
import { SERVICE_TYPE_OPTIONS } from '@/utils/constants'
import { copyText, formatDate, formatDateTime, toDateStr } from '@/utils/format'

const route = useRoute()
const tenantCode = String(route.params.tenantCode || 'demo')

const tenant = reactive<Record<string, any>>({})
const activeTab = ref('repair')
const deviceTypes = ['家用空调', '中央空调', '冰箱冷柜', '洗衣机', '热水器', '办公 IT 设备', '电梯机电', '其他']

const repairFormRef = ref<FormInstance>()
const repairForm = reactive({
  name: '',
  phone: '',
  address: '',
  deviceType: '',
  deviceModel: '',
  faultCategory: '',
  urgency: 'NORMAL',
  appointmentTime: '',
  faultDesc: '',
  images: [] as string[],
  captchaId: '',
  captchaCode: ''
})

const repairRules: FormRules = {
  name: [{ required: true, message: '请填写联系人', trigger: 'blur' }],
  phone: [
    { required: true, message: '请填写联系电话', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  address: [{ required: true, message: '请填写服务地址', trigger: 'blur' }],
  deviceType: [{ required: true, message: '请选择或输入设备类型', trigger: 'change' }],
  faultCategory: [{ required: true, message: '请选择故障类别', trigger: 'change' }],
  faultDesc: [{ required: true, message: '请描述故障现象', trigger: 'blur' }],
  captchaCode: [{ required: true, message: '请输入验证码', trigger: 'blur' }]
}

const captchaImage = ref('')
const submitting = ref(false)
const uploading = ref(false)
const repairResult = ref<any>(null)

const queryForm = reactive({ ticketNo: '', queryToken: '' })
const querying = ref(false)
const progress = ref<any>(null)

const deviceQueryNo = ref('')
const deviceQuerying = ref(false)
const deviceInfo = ref<any>(null)

const statusPillMap: Record<string, string> = {
  PENDING_AUDIT: 'orange',
  COMPLETED: 'green',
  CLOSED: 'gray',
  CANCELLED: 'gray'
}
function statusPill(status: string) {
  return statusPillMap[status] || ''
}

async function loadTenant() {
  try {
    const data = await http.get(`/api/public/${tenantCode}/info`)
    Object.assign(tenant, data)
    document.title = `${data.name || 'FixFlow'} · 在线报修`
  } catch {
    tenant.name = '在线报修'
  }
}

async function loadCaptcha() {
  try {
    const data = await http.get(`/api/public/${tenantCode}/captcha`)
    repairForm.captchaId = data.captchaId
    captchaImage.value = data.captchaImage
    repairForm.captchaCode = ''
  } catch {
    // ignore
  }
}

async function onPickImage(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  uploading.value = true
  try {
    const data = await http.upload(`/api/public/${tenantCode}/upload`, file)
    repairForm.images.push(data.url)
  } catch {
    // message handled
  } finally {
    uploading.value = false
    input.value = ''
  }
}

async function submitRepair() {
  await repairFormRef.value?.validate()
  submitting.value = true
  try {
    const payload: Record<string, any> = {
      name: repairForm.name,
      phone: repairForm.phone,
      address: repairForm.address,
      deviceType: repairForm.deviceType,
      deviceModel: repairForm.deviceModel || undefined,
      faultCategory: repairForm.faultCategory,
      faultDesc: repairForm.faultDesc,
      urgency: repairForm.urgency,
      images: repairForm.images,
      captchaId: repairForm.captchaId,
      captchaCode: repairForm.captchaCode
    }
    if (repairForm.appointmentTime) payload.appointmentTime = repairForm.appointmentTime
    const data = await http.post(`/api/public/${tenantCode}/repair`, payload)
    repairResult.value = data
    ElMessage.success('报修提交成功')
  } catch {
    loadCaptcha()
  } finally {
    submitting.value = false
  }
}

function resetRepair() {
  repairResult.value = null
  repairForm.faultDesc = ''
  repairForm.images = []
  repairForm.captchaCode = ''
  repairForm.appointmentTime = ''
  loadCaptcha()
}

function goQuery() {
  if (repairResult.value) {
    queryForm.ticketNo = repairResult.value.ticketNo
    queryForm.queryToken = repairResult.value.queryToken
  }
  activeTab.value = 'query'
  setTimeout(submitQuery, 100)
}

async function submitQuery() {
  if (!queryForm.ticketNo || !queryForm.queryToken) {
    ElMessage.warning('请输入工单号与查询凭证')
    return
  }
  querying.value = true
  try {
    progress.value = await http.post(`/api/public/${tenantCode}/query`, {
      ticketNo: queryForm.ticketNo.trim(),
      queryToken: queryForm.queryToken.trim()
    })
  } catch {
    progress.value = null
  } finally {
    querying.value = false
  }
}

async function queryDevice() {
  if (!deviceQueryNo.value.trim()) {
    ElMessage.warning('请输入设备编号')
    return
  }
  deviceQuerying.value = true
  try {
    deviceInfo.value = await http.get(`/api/public/${tenantCode}/devices/${encodeURIComponent(deviceQueryNo.value.trim())}`)
  } catch {
    deviceInfo.value = null
  } finally {
    deviceQuerying.value = false
  }
}

function warrantyText(end: string) {
  if (!end) return '未知'
  const endDate = new Date(String(end).slice(0, 10) + 'T23:59:59')
  return endDate.getTime() >= Date.now() ? '保修期内' : '已过保修期'
}
function warrantyPill(end: string) {
  return warrantyText(end) === '保修期内' ? 'green' : 'gray'
}

function copy(text: string) {
  copyText(text).then(() => ElMessage.success('已复制'))
}

onMounted(() => {
  loadTenant()
  loadCaptcha()
})
</script>

<style scoped>
.public-page {
  min-height: 100vh;
  background: linear-gradient(180deg, #eff6ff 0%, #f8fafc 360px);
}

.pub-header {
  max-width: 860px;
  margin: 0 auto;
  padding: 18px 18px 10px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.pub-brand {
  display: flex;
  align-items: center;
  gap: 10px;
}

.pub-logo {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background: linear-gradient(135deg, #3b82f6, #1d4ed8);
  color: #fff;
  font-weight: 800;
  font-size: 21px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 6px 14px rgba(37, 99, 235, 0.35);
}

.pub-title {
  font-size: 16px;
  font-weight: 700;
  line-height: 1.3;
}

.pub-sub {
  font-size: 11.5px;
  color: #64748b;
  margin-top: 2px;
}

.pub-contact {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 12.5px;
  color: #1d4ed8;
  background: #fff;
  padding: 7px 12px;
  border-radius: 999px;
  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.05);
  white-space: nowrap;
}

.pub-hero {
  max-width: 860px;
  margin: 0 auto;
  padding: 18px 20px 22px;
}

.pub-hero h1 {
  font-size: 28px;
  margin: 0 0 8px;
  letter-spacing: -0.02em;
}

.pub-hero p {
  margin: 0 0 14px;
  color: #64748b;
  font-size: 13.5px;
  line-height: 1.6;
}

.hero-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.hero-chips span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #1e40af;
  background: #dbeafe;
  padding: 4px 10px;
  border-radius: 999px;
}

.pub-main {
  max-width: 860px;
  margin: 0 auto;
  padding: 0 16px 30px;
}

.pub-card {
  background: #fff;
  border-radius: 18px;
  box-shadow: 0 14px 40px rgba(15, 23, 42, 0.08);
  padding: 18px 22px 24px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 14px;
}

.submit-btn {
  width: 100%;
  height: 46px;
  border-radius: 10px;
  font-weight: 600;
  font-size: 15px;
}

.form-tip {
  font-size: 12px;
  color: #94a3b8;
  margin: 12px 0 0;
  line-height: 1.6;
}

.upload-row {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.thumb {
  width: 78px;
  height: 78px;
  border-radius: 10px;
  overflow: hidden;
  position: relative;
  border: 1px solid #e2e8f0;
}

.thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.thumb-del {
  position: absolute;
  right: 2px;
  top: 2px;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  border: none;
  background: rgba(15, 23, 42, 0.7);
  color: #fff;
  cursor: pointer;
  line-height: 18px;
}

.upload-add {
  width: 78px;
  height: 78px;
  border-radius: 10px;
  border: 1px dashed #cbd5e1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  color: #64748b;
  font-size: 11px;
  cursor: pointer;
  background: #f8fafc;
}

.upload-add:hover {
  border-color: #60a5fa;
  color: #2563eb;
}

.captcha-row {
  display: flex;
  gap: 10px;
  width: 100%;
}

.captcha-img {
  height: 40px;
  width: 128px;
  border-radius: 8px;
  border: 1px solid #e2e8f0;
  cursor: pointer;
  background: #f8fafc;
  flex-shrink: 0;
}

.success-box {
  text-align: center;
  padding: 14px 0 6px;
}

.success-icon {
  width: 68px;
  height: 68px;
  border-radius: 50%;
  margin: 0 auto 12px;
  background: #dcfce7;
  color: #16a34a;
  display: flex;
  align-items: center;
  justify-content: center;
}

.success-box h3 {
  margin: 0 0 6px;
  font-size: 20px;
}

.credential {
  margin: 18px auto 0;
  max-width: 460px;
  background: #f8fafc;
  border-radius: 12px;
  padding: 8px 16px;
  text-align: left;
}

.cred-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 0;
  border-bottom: 1px dashed #e2e8f0;
  font-size: 13px;
}

.cred-row:last-child {
  border-bottom: none;
}

.cred-row span:first-child {
  width: 66px;
  color: #64748b;
  flex-shrink: 0;
}

.cred-row b {
  flex: 1;
  word-break: break-all;
}

.success-actions {
  margin-top: 20px;
  display: flex;
  gap: 10px;
  justify-content: center;
}

.progress-box {
  margin-top: 20px;
  border-top: 1px solid #eef2f7;
  padding-top: 18px;
}

.progress-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.progress-desc {
  background: #f8fafc;
  border-radius: 10px;
  padding: 10px 12px;
  font-size: 13px;
  line-height: 1.6;
  margin-bottom: 16px;
}

.device-box {
  margin-top: 20px;
  border-top: 1px solid #eef2f7;
  padding-top: 18px;
}

.device-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.pub-footer {
  max-width: 860px;
  margin: 0 auto;
  padding: 0 18px 26px;
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #94a3b8;
}

@media (max-width: 640px) {
  .pub-hero {
    padding: 12px 16px 16px;
  }
  .pub-hero h1 {
    font-size: 22px;
  }
  .form-grid {
    grid-template-columns: 1fr;
  }
  .pub-card {
    padding: 12px 14px 18px;
    border-radius: 14px;
  }
  .pub-contact {
    display: none;
  }
  .success-actions {
    flex-direction: column;
  }
}
</style>
