<template>
  <div class="page">
    <PageHeader title="派单调度" subtitle="待派单池、技师档案与排班管理，支持智能推荐排序与人工确认派单" />

    <div class="card">
      <el-tabs v-model="tab" @tab-change="onTabChange">
        <el-tab-pane label="待派单" name="pool">
          <div class="filter-bar">
            <el-input v-model="poolQuery.keyword" placeholder="工单号/客户/故障描述" clearable @keyup.enter="poolSearch" style="width: 240px" />
            <el-select v-model="poolQuery.priority" placeholder="优先级" clearable style="width: 130px">
              <el-option v-for="p in PRIORITY_OPTIONS" :key="p.value" :label="p.label" :value="p.value" />
            </el-select>
            <el-button type="primary" @click="poolSearch">查询</el-button>
            <el-button @click="poolReset">重置</el-button>
          </div>
          <el-table v-loading="poolLoading" :data="poolRows" stripe empty-text="暂无待派单工单">
            <el-table-column prop="orderNo" label="工单号" width="150" />
            <el-table-column prop="customerName" label="客户" min-width="120" show-overflow-tooltip />
            <el-table-column prop="faultDesc" label="故障描述" min-width="180" show-overflow-tooltip />
            <el-table-column label="优先级" width="80">
              <template #default="{ row }">
                <el-tag size="small" :type="(PRIORITY_MAP[row.priority]?.type as any) || 'info'">{{ PRIORITY_MAP[row.priority]?.label || row.priority }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="服务地址" min-width="160" show-overflow-tooltip>
              <template #default="{ row }">{{ row.serviceAddress || '-' }}</template>
            </el-table-column>
            <el-table-column label="预约时间" width="140">
              <template #default="{ row }">{{ formatDateTime(row.appointmentTime) }}</template>
            </el-table-column>
            <el-table-column label="SLA" width="120">
              <template #default="{ row }">
                <span v-if="row.overdue" class="pill red">已超时</span>
                <span v-else>{{ formatDateTime(row.slaDeadline) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="200" fixed="right">
              <template #default="{ row }">
                <el-button v-if="auth.hasPerm('wko:order:assign')" type="primary" size="small" @click="openAssign(row, 'assign')">推荐派单</el-button>
                <el-button v-if="auth.hasPerm('dsp:dispatch:view')" size="small" @click="showAi(row)">AI 建议</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pagination-bar">
            <el-pagination
              v-model:current-page="poolQuery.current"
              v-model:page-size="poolQuery.size"
              :total="poolTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              @current-change="poolLoad"
              @size-change="poolSizeChange"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="技师档案" name="profiles">
          <div class="filter-bar">
            <el-button @click="loadProfiles">刷新</el-button>
            <span class="muted">技能影响派单匹配得分（40%），服务区域匹配占 20%，用户评分 20%，当前负荷 20%。</span>
          </div>
          <el-table v-loading="profileLoading" :data="profiles" stripe empty-text="暂无技师">
            <el-table-column label="技师" min-width="120">
              <template #default="{ row }">
                <div class="tech-cell">
                  <span class="avatar-circle">{{ (row.nickname || '技').slice(0, 1) }}</span>
                  <div>
                    <div style="font-weight: 600">{{ row.nickname }}</div>
                    <div class="muted">{{ row.phone || '-' }}</div>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="技能" min-width="170">
              <template #default="{ row }">
                <span v-for="s in splitSkills(row.skills)" :key="s" class="pill" style="margin: 2px 4px 2px 0">{{ skillLabel(s) }}</span>
                <span v-if="!splitSkills(row.skills).length" class="muted">未配置</span>
              </template>
            </el-table-column>
            <el-table-column label="等级" width="90">
              <template #default="{ row }">
                <span class="pill purple">{{ levelLabel(row.skillLevel) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="serviceAreas" label="服务区域" min-width="140" show-overflow-tooltip>
              <template #default="{ row }">{{ row.serviceAreas || '-' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <span class="pill" :class="row.currentStatus === 'AVAILABLE' ? 'green' : row.currentStatus === 'BUSY' ? 'orange' : 'gray'">{{ statusLabel(row.currentStatus) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="评分" width="80">
              <template #default="{ row }">{{ formatNumber(row.rating, 2) }}</template>
            </el-table-column>
            <el-table-column label="进行中/上限" width="110">
              <template #default="{ row }">{{ row.activeOrders ?? '-' }} / {{ row.maxOrders }}</template>
            </el-table-column>
            <el-table-column prop="completedOrders" label="完成单数" width="90" />
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" size="small" @click="openProfile(row)">{{ row.hasProfile ? '编辑' : '配置' }}</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="排班管理" name="schedules">
          <div class="filter-bar">
            <el-date-picker v-model="scheduleRange" type="daterange" value-format="YYYY-MM-DD" start-placeholder="开始日期" end-placeholder="结束日期" style="width: 260px" @change="loadSchedules" />
            <el-button type="primary" @click="openSchedule()">新增排班</el-button>
            <el-button @click="loadSchedules">刷新</el-button>
          </div>
          <el-table v-loading="scheduleLoading" :data="schedules" stripe empty-text="当前日期范围暂无排班">
            <el-table-column prop="technicianName" label="技师" min-width="110" />
            <el-table-column label="日期" width="120">
              <template #default="{ row }">{{ formatDate(row.workDate) }}</template>
            </el-table-column>
            <el-table-column label="班次" width="110">
              <template #default="{ row }">
                <span class="pill" :class="shiftClass(row.shift)">{{ shiftLabel(row.shift) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="area" label="负责区域" min-width="140">
              <template #default="{ row }">{{ row.area || '-' }}</template>
            </el-table-column>
            <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button size="small" link type="primary" @click="openSchedule(row)">编辑</el-button>
                <el-button size="small" link type="danger" @click="removeSchedule(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>

    <!-- 技师档案编辑 -->
    <el-dialog v-model="profileVisible" title="配置技师档案" width="560px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="技师">
          <span style="font-weight: 600">{{ profileForm.nickname }}</span>
        </el-form-item>
        <el-form-item label="技能">
          <el-checkbox-group v-model="profileForm.skillList">
            <el-checkbox v-for="s in SERVICE_TYPE_OPTIONS" :key="s.value" :value="s.value">{{ s.label }}</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="技能等级">
          <el-select v-model="profileForm.skillLevel" style="width: 100%">
            <el-option v-for="l in skillLevels" :key="l.value" :label="l.label" :value="l.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="服务区域">
          <el-input v-model="profileForm.serviceAreas" placeholder="多个区域用逗号分隔，如：浦东新区,黄浦区" />
        </el-form-item>
        <el-form-item label="当前状态">
          <el-select v-model="profileForm.currentStatus" style="width: 100%">
            <el-option label="可接单" value="AVAILABLE" />
            <el-option label="忙碌" value="BUSY" />
            <el-option label="离线" value="OFFLINE" />
          </el-select>
        </el-form-item>
        <el-form-item label="最大并行单">
          <el-input-number v-model="profileForm.maxOrders" :min="1" :max="50" />
        </el-form-item>
        <div class="grid-2">
          <el-form-item label="纬度">
            <el-input-number v-model="profileForm.lat" :precision="6" :controls="false" style="width: 100%" />
          </el-form-item>
          <el-form-item label="经度">
            <el-input-number v-model="profileForm.lng" :precision="6" :controls="false" style="width: 100%" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="profileVisible = false">取消</el-button>
        <el-button type="primary" :loading="profileSaving" @click="saveProfile">保存</el-button>
      </template>
    </el-dialog>

    <!-- 排班编辑 -->
    <el-dialog v-model="scheduleVisible" title="排班" width="480px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="技师" required>
          <el-select v-model="scheduleForm.technicianId" filterable placeholder="选择技师" style="width: 100%">
            <el-option v-for="p in profiles" :key="p.userId" :label="p.nickname" :value="p.userId" />
          </el-select>
        </el-form-item>
        <el-form-item label="排班日期" required>
          <el-date-picker v-model="scheduleForm.workDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
        </el-form-item>
        <el-form-item label="班次" required>
          <el-select v-model="scheduleForm.shift" style="width: 100%">
            <el-option v-for="s in shiftOptions" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="负责区域">
          <el-input v-model="scheduleForm.area" placeholder="如：浦东新区" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="scheduleForm.remark" type="textarea" :rows="2" placeholder="备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="scheduleVisible = false">取消</el-button>
        <el-button type="primary" :loading="scheduleSaving" @click="saveSchedule">保存</el-button>
      </template>
    </el-dialog>

    <!-- AI 派单建议 -->
    <el-dialog v-model="aiVisible" title="AI 派单建议" width="760px" destroy-on-close>
      <div v-loading="aiLoading">
        <template v-if="aiResult">
          <el-alert :type="aiResult.fallback ? 'info' : 'success'" :closable="false" show-icon style="margin-bottom: 12px">
            <template #title>
              来源：{{ aiResult.provider }} / {{ aiResult.model }}
              <span v-if="aiResult.fallback">（AI 未配置，已使用本地规则降级）</span>
              · 耗时 {{ aiResult.durationMs }}ms
            </template>
          </el-alert>
          <div class="ai-content">{{ aiResult.content }}</div>
          <div v-if="aiResult.structured?.candidates?.length" class="section-title">候选技师排序</div>
          <el-table v-if="aiResult.structured?.candidates?.length" :data="aiResult.structured.candidates" size="small">
            <el-table-column type="index" label="#" width="50" />
            <el-table-column prop="technicianName" label="技师" width="100" />
            <el-table-column prop="score" label="综合得分" width="90" />
            <el-table-column prop="suggestion" label="建议" min-width="200" show-overflow-tooltip />
          </el-table>
          <div class="muted" style="margin-top: 12px">{{ aiResult.disclaimer }}</div>
        </template>
      </div>
    </el-dialog>

    <RecommendDialog v-model="recVisible" :order-id="recOrderId" :mode="recMode" @done="onAssignDone" />
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import RecommendDialog from '@/components/RecommendDialog.vue'
import { http } from '@/api/request'
import { usePaged } from '@/composables/usePaged'
import { useAuthStore } from '@/stores/auth'
import { formatDate, formatDateTime, formatNumber, todayStr } from '@/utils/format'
import { PRIORITY_OPTIONS, PRIORITY_MAP, SERVICE_TYPE_OPTIONS } from '@/utils/constants'

const auth = useAuthStore()
const tab = ref('pool')

// ---------- 待派单 ----------
const {
  query: poolQuery,
  rows: poolRows,
  total: poolTotal,
  loading: poolLoading,
  load: poolLoad,
  search: poolSearch,
  reset: poolReset,
  onSizeChange: poolOnSizeChange
} = usePaged<any>((params) => http.get('/api/work-orders', params), { status: 'PENDING_DISPATCH' })
function poolSizeChange(v: number) {
  poolOnSizeChange(v)
}

const recVisible = ref(false)
const recMode = ref<'assign' | 'reassign'>('assign')
const recOrderId = ref<number | undefined>(undefined)
function openAssign(row: any, mode: 'assign' | 'reassign') {
  recOrderId.value = row.id
  recMode.value = mode
  recVisible.value = true
}
function onAssignDone() {
  poolLoad()
  loadProfiles()
}

const aiVisible = ref(false)
const aiLoading = ref(false)
const aiResult = ref<any>(null)
async function showAi(row: any) {
  aiVisible.value = true
  aiLoading.value = true
  aiResult.value = null
  try {
    aiResult.value = await http.get(`/api/ai/dispatch/${row.id}`)
  } finally {
    aiLoading.value = false
  }
}

// ---------- 技师档案 ----------
const profiles = ref<any[]>([])
const profileLoading = ref(false)
const skillLevels = [
  { label: '初级', value: 'JUNIOR' },
  { label: '中级', value: 'INTERMEDIATE' },
  { label: '高级', value: 'SENIOR' },
  { label: '专家', value: 'EXPERT' }
]
function levelLabel(v: string) {
  return skillLevels.find((l) => l.value === v)?.label || v || '-'
}
function statusLabel(v: string) {
  return v === 'AVAILABLE' ? '可接单' : v === 'BUSY' ? '忙碌' : v === 'OFFLINE' ? '离线' : v || '-'
}
function splitSkills(v: string) {
  return (v || '')
    .split(/[,，]/)
    .map((s) => s.trim())
    .filter(Boolean)
}
function skillLabel(v: string) {
  return SERVICE_TYPE_OPTIONS.find((s) => s.value === v)?.label || v
}

async function loadProfiles() {
  profileLoading.value = true
  try {
    profiles.value = (await http.get('/api/dispatch/profiles')) || []
  } finally {
    profileLoading.value = false
  }
}

const profileVisible = ref(false)
const profileSaving = ref(false)
const profileForm = reactive({
  userId: null as number | null,
  nickname: '',
  skillList: [] as string[],
  skillLevel: 'INTERMEDIATE',
  serviceAreas: '',
  currentStatus: 'AVAILABLE',
  maxOrders: 5,
  lat: undefined as number | undefined,
  lng: undefined as number | undefined
})
function openProfile(row: any) {
  profileForm.userId = row.userId
  profileForm.nickname = row.nickname
  profileForm.skillList = splitSkills(row.skills)
  profileForm.skillLevel = row.skillLevel || 'INTERMEDIATE'
  profileForm.serviceAreas = row.serviceAreas || ''
  profileForm.currentStatus = row.currentStatus || 'AVAILABLE'
  profileForm.maxOrders = row.maxOrders || 5
  profileForm.lat = row.lat ?? undefined
  profileForm.lng = row.lng ?? undefined
  profileVisible.value = true
}
async function saveProfile() {
  profileSaving.value = true
  try {
    await http.post('/api/dispatch/profiles', {
      userId: profileForm.userId,
      skills: profileForm.skillList.join(','),
      skillLevel: profileForm.skillLevel,
      serviceAreas: profileForm.serviceAreas,
      currentStatus: profileForm.currentStatus,
      maxOrders: profileForm.maxOrders,
      lat: profileForm.lat ?? null,
      lng: profileForm.lng ?? null
    })
    ElMessage.success('技师档案已保存')
    profileVisible.value = false
    await loadProfiles()
  } finally {
    profileSaving.value = false
  }
}

// ---------- 排班 ----------
const shiftOptions = [
  { label: '全天', value: 'FULL' },
  { label: '上午', value: 'MORNING' },
  { label: '下午', value: 'AFTERNOON' },
  { label: '休息', value: 'OFF' },
  { label: '请假', value: 'LEAVE' }
]
function shiftLabel(v: string) {
  return shiftOptions.find((s) => s.value === v)?.label || v
}
function shiftClass(v: string) {
  if (v === 'FULL') return 'green'
  if (v === 'MORNING' || v === 'AFTERNOON') return ''
  return 'gray'
}
const scheduleRange = ref<[string, string]>([todayStr(-3), todayStr(10)])
const schedules = ref<any[]>([])
const scheduleLoading = ref(false)
async function loadSchedules() {
  scheduleLoading.value = true
  try {
    const params: any = {}
    if (scheduleRange.value && scheduleRange.value.length === 2) {
      params.start = scheduleRange.value[0]
      params.end = scheduleRange.value[1]
    }
    schedules.value = (await http.get('/api/dispatch/schedules', params)) || []
  } finally {
    scheduleLoading.value = false
  }
}

const scheduleVisible = ref(false)
const scheduleSaving = ref(false)
const scheduleForm = reactive({
  id: null as number | null,
  technicianId: null as number | null,
  workDate: todayStr(),
  shift: 'FULL',
  area: '',
  remark: ''
})
function openSchedule(row?: any) {
  if (row) {
    scheduleForm.id = row.id
    scheduleForm.technicianId = row.technicianId
    scheduleForm.workDate = row.workDate ? String(row.workDate).slice(0, 10) : todayStr()
    scheduleForm.shift = row.shift || 'FULL'
    scheduleForm.area = row.area || ''
    scheduleForm.remark = row.remark || ''
  } else {
    scheduleForm.id = null
    scheduleForm.technicianId = null
    scheduleForm.workDate = todayStr()
    scheduleForm.shift = 'FULL'
    scheduleForm.area = ''
    scheduleForm.remark = ''
  }
  scheduleVisible.value = true
}
async function saveSchedule() {
  if (!scheduleForm.technicianId || !scheduleForm.workDate) {
    ElMessage.warning('请选择技师和排班日期')
    return
  }
  scheduleSaving.value = true
  try {
    await http.post('/api/dispatch/schedules', {
      technicianId: scheduleForm.technicianId,
      workDate: scheduleForm.workDate,
      shift: scheduleForm.shift,
      area: scheduleForm.area || null,
      remark: scheduleForm.remark || null
    })
    ElMessage.success('排班已保存')
    scheduleVisible.value = false
    await loadSchedules()
  } finally {
    scheduleSaving.value = false
  }
}
async function removeSchedule(row: any) {
  try {
    await ElMessageBox.confirm(`确定删除 ${row.technicianName || ''} ${formatDate(row.workDate)} 的排班吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  await http.delete(`/api/dispatch/schedules/${row.id}`)
  ElMessage.success('已删除')
  await loadSchedules()
}

function onTabChange(name: string | number) {
  if (name === 'pool') poolLoad()
  else if (name === 'profiles') loadProfiles()
  else if (name === 'schedules') {
    loadProfiles()
    loadSchedules()
  }
}

onMounted(() => {
  poolLoad()
  loadProfiles()
  loadSchedules()
})
</script>

<style scoped>
.tech-cell {
  display: flex;
  align-items: center;
  gap: 9px;
}
.ai-content {
  white-space: pre-wrap;
  line-height: 1.8;
  font-size: 13.5px;
  background: #f8fafc;
  border-radius: 10px;
  padding: 14px;
}
</style>
