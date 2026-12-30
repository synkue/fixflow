<template>
  <el-dialog
    :model-value="modelValue"
    :title="mode === 'reassign' ? '转派工单' : '智能派单推荐'"
    width="760px"
    top="6vh"
    destroy-on-close
    @update:model-value="(v: boolean) => emit('update:modelValue', v)"
    @open="load"
  >
    <div class="rec-tip">
      <el-icon><InfoFilled /></el-icon>
      <span>推荐依据：技能匹配 40 分、服务区域 20 分、当前负载 20 分、可接单状态 10 分、历史评分 10 分。系统仅给出建议，需人工确认后才真正派单。</span>
    </div>
    <div v-loading="loading">
      <div v-if="!loading && list.length === 0" class="empty-box">暂无可用技师，请先在技师档案中维护人员信息</div>
      <div
        v-for="(r, idx) in list"
        :key="r.technicianId"
        class="rec-card"
        :class="{ active: selectedId === r.technicianId, disabled: r.suggestion?.includes('不可接单') }"
        @click="selectedId = r.technicianId"
      >
        <div class="rec-head">
          <div class="rec-left">
            <span class="rank">#{{ idx + 1 }}</span>
            <span class="avatar-circle">{{ (r.technicianName || '技').slice(0, 1) }}</span>
            <div>
              <div class="rec-name">
                {{ r.technicianName }}
                <span class="pill" :class="r.currentStatus === 'AVAILABLE' ? 'green' : 'gray'">{{ statusText(r.currentStatus) }}</span>
                <span class="pill purple">{{ levelText(r.skillLevel) }}</span>
              </div>
              <div class="rec-meta">
                评分 {{ Number(r.rating || 0).toFixed(2) }} · 进行中 {{ r.activeOrders }}/{{ r.maxOrders }} · {{ r.phone || '-' }}
              </div>
            </div>
          </div>
          <div class="rec-score">
            <b>{{ Number(r.score || 0).toFixed(1) }}</b>
            <span>综合分</span>
          </div>
        </div>
        <div class="rec-tags">
          <span class="muted">技能：</span>
          <span v-for="s in split(r.skills)" :key="s" class="mini-tag">{{ skillLabel(s) }}</span>
          <span v-if="!split(r.skills).length" class="muted">未维护</span>
          <span class="muted" style="margin-left: 10px">区域：</span>
          <span class="muted">{{ r.serviceAreas || '未维护' }}</span>
        </div>
        <div class="rec-breakdown">
          <el-icon><TrendCharts /></el-icon>
          <span v-for="(b, i) in r.breakdown || []" :key="i" class="bd-item">{{ b }}</span>
        </div>
        <div class="rec-suggest">{{ r.suggestion }}</div>
      </div>
      <el-form label-width="86px" style="margin-top: 14px">
        <el-form-item label="派单说明">
          <el-input v-model="reason" type="textarea" :rows="2" placeholder="选填：派单/转派原因说明" />
        </el-form-item>
      </el-form>
    </div>
    <template #footer>
      <el-button @click="emit('update:modelValue', false)">取消</el-button>
      <el-button type="primary" :loading="saving" :disabled="!selectedId" @click="submit">
        确认{{ mode === 'reassign' ? '转派' : '派单' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { http } from '@/api/request'

const props = defineProps<{ modelValue: boolean; orderId?: number | null; mode?: 'assign' | 'reassign' }>()
const emit = defineEmits<{
  (e: 'update:modelValue', v: boolean): void
  (e: 'done'): void
}>()

const loading = ref(false)
const saving = ref(false)
const list = ref<any[]>([])
const selectedId = ref<number | null>(null)
const reason = ref('')

const mode = computed(() => props.mode || 'assign')

const skillMap: Record<string, string> = {
  AIR_CONDITIONER: '空调',
  APPLIANCE_CIRCUIT: '家电电路',
  PLUMBING: '给排水',
  IT_DEVICE: 'IT 设备',
  ELECTROMECHANICAL: '电梯机电',
  OTHER: '其他'
}
function skillLabel(s: string) {
  return skillMap[s.trim()] || s
}
function levelText(l: string) {
  return { JUNIOR: '初级', INTERMEDIATE: '中级', SENIOR: '高级', EXPERT: '专家' }[l] || l || '未定级'
}
function statusText(s: string) {
  return { AVAILABLE: '空闲', BUSY: '忙碌', OFFLINE: '离线' }[s] || s
}
function split(v: string) {
  return (v || '').split(',').map((s) => s.trim()).filter(Boolean)
}

async function load() {
  if (!props.orderId) return
  loading.value = true
  reason.value = ''
  selectedId.value = null
  try {
    list.value = await http.get(`/api/dispatch/recommend/${props.orderId}`)
    if (list.value.length) selectedId.value = list.value[0].technicianId
  } finally {
    loading.value = false
  }
}

async function submit() {
  if (!props.orderId || !selectedId.value) return
  saving.value = true
  try {
    await http.post(`/api/work-orders/${props.orderId}/${props.mode || 'assign'}`, {
      technicianId: selectedId.value,
      mode: 'MANUAL',
      reason: reason.value || undefined
    })
    ElMessage.success(props.mode === 'reassign' ? '转派成功' : '派单成功')
    emit('update:modelValue', false)
    emit('done')
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.rec-tip {
  display: flex;
  gap: 8px;
  align-items: flex-start;
  font-size: 12.5px;
  color: #92400e;
  background: #fffbeb;
  border: 1px solid #fde68a;
  border-radius: 10px;
  padding: 9px 12px;
  line-height: 1.6;
  margin-bottom: 12px;
}
.rec-card {
  border: 1.5px solid #e7ecf5;
  border-radius: 12px;
  padding: 12px 14px;
  margin-bottom: 10px;
  cursor: pointer;
  transition: all 0.15s;
  background: #fff;
}
.rec-card:hover {
  border-color: #93c5fd;
}
.rec-card.active {
  border-color: #2563eb;
  background: #f5f9ff;
  box-shadow: 0 4px 14px rgba(37, 99, 235, 0.12);
}
.rec-card.disabled {
  opacity: 0.72;
}
.rec-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
}
.rec-left {
  display: flex;
  align-items: center;
  gap: 9px;
  min-width: 0;
}
.rank {
  font-size: 12px;
  color: #64748b;
  font-weight: 700;
  width: 24px;
}
.rec-name {
  font-size: 14px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}
.rec-meta {
  font-size: 12px;
  color: #64748b;
  margin-top: 4px;
}
.rec-score {
  text-align: right;
  flex-shrink: 0;
}
.rec-score b {
  display: block;
  font-size: 22px;
  color: #2563eb;
  line-height: 1.1;
}
.rec-score span {
  font-size: 11px;
  color: #94a3b8;
}
.rec-tags {
  margin-top: 9px;
  font-size: 12px;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 5px;
}
.mini-tag {
  background: #eff6ff;
  color: #1d4ed8;
  padding: 1px 7px;
  border-radius: 6px;
  font-size: 11.5px;
}
.rec-breakdown {
  margin-top: 8px;
  background: #f8fafc;
  border-radius: 8px;
  padding: 7px 10px;
  display: flex;
  flex-wrap: wrap;
  gap: 4px 12px;
  font-size: 11.5px;
  color: #475569;
  align-items: center;
}
.bd-item {
  display: inline-flex;
  align-items: center;
}
.rec-suggest {
  margin-top: 7px;
  font-size: 12px;
  color: #1d4ed8;
}
</style>
