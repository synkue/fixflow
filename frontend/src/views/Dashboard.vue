<template>
  <div class="page" v-loading="loading">
    <PageHeader title="经营看板" subtitle="实时掌握工单流转、营收与服务质量">
      <template #actions>
        <el-date-picker
          v-model="range"
          type="daterange"
          value-format="YYYY-MM-DD"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          style="width: 260px"
          @change="load"
        />
        <el-button @click="load">刷新</el-button>
      </template>
    </PageHeader>

    <div class="stat-grid">
      <div class="stat-card">
        <div class="stat-icon"><el-icon><Tickets /></el-icon></div>
        <div>
          <div class="stat-value">{{ ov.todayNewOrders ?? 0 }}</div>
          <div class="stat-label">今日新增工单</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon orange"><el-icon><Guide /></el-icon></div>
        <div>
          <div class="stat-value">{{ ov.pendingDispatch ?? 0 }} / {{ ov.pendingAccept ?? 0 }}</div>
          <div class="stat-label">待派单 / 待接单</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon cyan"><el-icon><Van /></el-icon></div>
        <div>
          <div class="stat-value">{{ ov.pendingVisit ?? 0 }} / {{ ov.inService ?? 0 }}</div>
          <div class="stat-label">待上门 / 服务中</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon green"><el-icon><CircleCheck /></el-icon></div>
        <div>
          <div class="stat-value">{{ ov.completedCount ?? 0 }}</div>
          <div class="stat-label">已完成工单</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon red"><el-icon><AlarmClock /></el-icon></div>
        <div>
          <div class="stat-value">{{ ov.timeoutOrders ?? 0 }}</div>
          <div class="stat-label">超时工单</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon green"><el-icon><Money /></el-icon></div>
        <div>
          <div class="stat-value">{{ formatMoney(ov.todayRevenue) }}</div>
          <div class="stat-label">今日收款</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon"><el-icon><Wallet /></el-icon></div>
        <div>
          <div class="stat-value">{{ formatMoney(ov.monthRevenue) }}</div>
          <div class="stat-label">本月收款</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon orange"><el-icon><Warning /></el-icon></div>
        <div>
          <div class="stat-value">{{ formatMoney(ov.unpaidAmount) }}</div>
          <div class="stat-label">待收金额 / 应收未收</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon purple"><el-icon><Star /></el-icon></div>
        <div>
          <div class="stat-value">{{ formatNumber(ov.avgSatisfaction, 2) }}</div>
          <div class="stat-label">平均满意度（5 分制）</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon cyan"><el-icon><Clock /></el-icon></div>
        <div>
          <div class="stat-value">{{ formatNumber(ov.avgHandleMinutes, 0) }} 分钟</div>
          <div class="stat-label">平均处理时长</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon"><el-icon><DataLine /></el-icon></div>
        <div>
          <div class="stat-value">{{ formatNumber(ov.completionRate ?? 0, 1) }}%</div>
          <div class="stat-label">工单完成率</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon purple"><el-icon><Coin /></el-icon></div>
        <div>
          <div class="stat-value">{{ formatMoney(ov.repairCost) }}</div>
          <div class="stat-label">维修成本</div>
        </div>
      </div>
    </div>

    <div class="grid-2">
      <div class="chart-card">
        <h3>工单趋势（新增 / 完成）</h3>
        <ChartBox :option="orderTrendOption" :height="280" />
      </div>
      <div class="chart-card">
        <h3>收款趋势</h3>
        <ChartBox :option="revenueTrendOption" :height="280" />
      </div>
    </div>

    <div class="grid-2" style="margin-top: 16px">
      <div class="chart-card">
        <h3>工单状态分布</h3>
        <ChartBox :option="statusOption" :height="280" />
      </div>
      <div class="chart-card">
        <h3>故障类型分布</h3>
        <ChartBox :option="faultOption" :height="280" />
      </div>
    </div>

    <div class="grid-2" style="margin-top: 16px">
      <div class="chart-card">
        <h3>技师工作负载</h3>
        <ChartBox :option="workloadOption" :height="280" />
      </div>
      <div class="chart-card">
        <h3>满意度趋势</h3>
        <ChartBox :option="satisfactionOption" :height="280" />
      </div>
    </div>

    <div class="card" style="margin-top: 16px">
      <div class="section-title" style="margin-top: 0">技师工作量明细</div>
      <el-table :data="all.technicianWorkload || []" size="small" empty-text="暂无数据">
        <el-table-column prop="technicianName" label="技师" min-width="110" />
        <el-table-column prop="total" label="总工单" width="90" />
        <el-table-column prop="completed" label="已完成" width="90" />
        <el-table-column label="平均评分" width="110">
          <template #default="{ row }">{{ formatNumber(row.avgRating, 2) }}</template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import PageHeader from '@/components/PageHeader.vue'
import ChartBox from '@/components/ChartBox.vue'
import { http } from '@/api/request'
import { formatMoney, formatNumber, todayStr } from '@/utils/format'

const loading = ref(false)
const range = ref<[string, string] | null>([todayStr(-29), todayStr()])
const ov = reactive<Record<string, any>>({})
const all = reactive<Record<string, any>>({})

function params() {
  const p: Record<string, any> = {}
  if (range.value && range.value.length === 2) {
    p.start = range.value[0]
    p.end = range.value[1]
  }
  return p
}

async function load() {
  loading.value = true
  try {
    const data = await http.get('/api/dashboard', params())
    Object.keys(all).forEach((k) => delete all[k])
    Object.assign(all, data || {})
    Object.assign(ov, data?.overview || {})
  } finally {
    loading.value = false
  }
}

const axisStyle = { axisLine: { lineStyle: { color: '#cbd5e1' } }, axisLabel: { color: '#64748b' } }

const orderTrendOption = computed(() => {
  const rows = all.orderTrend || []
  return {
    tooltip: { trigger: 'axis' },
    legend: { data: ['新增', '完成'], top: 0 },
    grid: { left: 40, right: 20, top: 34, bottom: 28 },
    xAxis: { type: 'category', data: rows.map((r: any) => String(r.date).slice(5)), ...axisStyle },
    yAxis: { type: 'value', minInterval: 1, ...axisStyle },
    series: [
      { name: '新增', type: 'line', smooth: true, data: rows.map((r: any) => r.created), itemStyle: { color: '#2563eb' }, areaStyle: { color: 'rgba(37,99,235,0.10)' } },
      { name: '完成', type: 'line', smooth: true, data: rows.map((r: any) => r.completed), itemStyle: { color: '#16a34a' }, areaStyle: { color: 'rgba(22,163,74,0.10)' } }
    ]
  }
})

const revenueTrendOption = computed(() => {
  const rows = all.revenueTrend || []
  return {
    tooltip: { trigger: 'axis', valueFormatter: (v: any) => `¥${Number(v).toFixed(2)}` },
    grid: { left: 56, right: 20, top: 24, bottom: 28 },
    xAxis: { type: 'category', data: rows.map((r: any) => String(r.date).slice(5)), ...axisStyle },
    yAxis: { type: 'value', ...axisStyle },
    series: [
      { name: '收款金额', type: 'bar', barMaxWidth: 22, data: rows.map((r: any) => Number(r.revenue || 0)), itemStyle: { color: '#f59e0b', borderRadius: [6, 6, 0, 0] } }
    ]
  }
})

const statusOption = computed(() => {
  const rows = (all.statusDistribution || []).filter((r: any) => Number(r.count) > 0)
  return {
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0, type: 'scroll' },
    series: [
      {
        type: 'pie',
        radius: ['42%', '68%'],
        center: ['50%', '46%'],
        label: { formatter: '{b}\n{c}' },
        data: rows.map((r: any) => ({ name: r.statusLabel || r.status, value: r.count }))
      }
    ]
  }
})

const faultOption = computed(() => {
  const rows = all.faultDistribution || []
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 80, right: 30, top: 16, bottom: 24 },
    xAxis: { type: 'value', minInterval: 1, ...axisStyle },
    yAxis: { type: 'category', data: rows.map((r: any) => r.category || '未分类'), ...axisStyle },
    series: [
      { type: 'bar', barMaxWidth: 22, data: rows.map((r: any) => r.count), itemStyle: { color: '#6366f1', borderRadius: [0, 6, 6, 0] } }
    ]
  }
})

const workloadOption = computed(() => {
  const rows = all.technicianWorkload || []
  return {
    tooltip: { trigger: 'axis' },
    legend: { data: ['总工单', '已完成'], top: 0 },
    grid: { left: 40, right: 20, top: 34, bottom: 28 },
    xAxis: { type: 'category', data: rows.map((r: any) => r.technicianName || '-'), ...axisStyle },
    yAxis: { type: 'value', minInterval: 1, ...axisStyle },
    series: [
      { name: '总工单', type: 'bar', barMaxWidth: 22, data: rows.map((r: any) => r.total), itemStyle: { color: '#93c5fd', borderRadius: [6, 6, 0, 0] } },
      { name: '已完成', type: 'bar', barMaxWidth: 22, data: rows.map((r: any) => r.completed), itemStyle: { color: '#2563eb', borderRadius: [6, 6, 0, 0] } }
    ]
  }
})

const satisfactionOption = computed(() => {
  const rows = all.satisfactionTrend || []
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 20, top: 24, bottom: 28 },
    xAxis: { type: 'category', data: rows.map((r: any) => String(r.date).slice(5)), ...axisStyle },
    yAxis: { type: 'value', min: 0, max: 5, ...axisStyle },
    series: [
      { name: '平均评分', type: 'line', smooth: true, data: rows.map((r: any) => Number(r.rating || 0)), itemStyle: { color: '#8b5cf6' }, areaStyle: { color: 'rgba(139,92,246,0.10)' } }
    ]
  }
})

onMounted(load)
</script>
