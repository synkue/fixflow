<template>
  <div class="page" v-loading="loading">
    <PageHeader title="经营分析" subtitle="多维度分析工单效率、营收结构、技师绩效与配件消耗">
      <template #actions>
        <el-radio-group v-model="preset" @change="applyPreset">
          <el-radio-button value="7">近 7 天</el-radio-button>
          <el-radio-button value="30">近 30 天</el-radio-button>
          <el-radio-button value="90">近 90 天</el-radio-button>
          <el-radio-button value="month">本月</el-radio-button>
        </el-radio-group>
        <el-date-picker
          v-model="range"
          type="daterange"
          value-format="YYYY-MM-DD"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          style="width: 250px"
          @change="load"
        />
        <el-button type="primary" @click="load">查询</el-button>
      </template>
    </PageHeader>

    <div class="stat-grid">
      <div class="stat-card">
        <div class="stat-icon"><el-icon><Tickets /></el-icon></div>
        <div>
          <div class="stat-value">{{ ov.totalOrders ?? 0 }}</div>
          <div class="stat-label">区间工单总数</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon green"><el-icon><CircleCheck /></el-icon></div>
        <div>
          <div class="stat-value">{{ formatNumber(ov.completionRate ?? 0, 1) }}%</div>
          <div class="stat-label">完成率（完成 {{ ov.completedCount ?? 0 }} 单）</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon cyan"><el-icon><Timer /></el-icon></div>
        <div>
          <div class="stat-value">{{ formatNumber(ov.avgHandleMinutes, 1) }} 分钟</div>
          <div class="stat-label">平均处理时长</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon orange"><el-icon><Money /></el-icon></div>
        <div>
          <div class="stat-value">{{ formatMoney(ov.monthRevenue) }}</div>
          <div class="stat-label">区间收款金额</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon red"><el-icon><Warning /></el-icon></div>
        <div>
          <div class="stat-value">{{ formatMoney(ov.unpaidAmount) }}</div>
          <div class="stat-label">待收金额</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon purple"><el-icon><Star /></el-icon></div>
        <div>
          <div class="stat-value">{{ formatNumber(ov.avgSatisfaction, 2) }}</div>
          <div class="stat-label">平均满意度</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon"><el-icon><Coin /></el-icon></div>
        <div>
          <div class="stat-value">{{ formatMoney(ov.repairCost) }}</div>
          <div class="stat-label">维修成本（领料）</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon orange"><el-icon><AlarmClock /></el-icon></div>
        <div>
          <div class="stat-value">{{ ov.timeoutOrders ?? 0 }}</div>
          <div class="stat-label">超时工单</div>
        </div>
      </div>
    </div>

    <div class="grid-2">
      <div class="chart-card">
        <h3>工单趋势</h3>
        <ChartBox :option="orderTrendOption" :height="300" />
      </div>
      <div class="chart-card">
        <h3>收款趋势</h3>
        <ChartBox :option="revenueTrendOption" :height="300" />
      </div>
    </div>

    <div class="grid-2" style="margin-top: 16px">
      <div class="chart-card">
        <h3>工单状态分布</h3>
        <ChartBox :option="statusOption" :height="300" />
      </div>
      <div class="chart-card">
        <h3>故障类型分布</h3>
        <ChartBox :option="faultOption" :height="300" />
      </div>
    </div>

    <div class="grid-2" style="margin-top: 16px">
      <div class="chart-card">
        <h3>技师工作负载</h3>
        <ChartBox :option="workloadOption" :height="300" />
      </div>
      <div class="chart-card">
        <h3>满意度趋势</h3>
        <ChartBox :option="satisfactionOption" :height="300" />
      </div>
    </div>

    <div class="card" style="margin-top: 16px">
      <div class="section-title" style="margin-top: 0">配件消耗分析</div>
      <div class="grid-2">
        <ChartBox :option="materialOption" :height="300" />
        <el-table :data="all.materialConsumption || []" size="small" empty-text="暂无领料数据">
          <el-table-column prop="materialName" label="配件" min-width="140" show-overflow-tooltip />
          <el-table-column prop="unit" label="单位" width="70" />
          <el-table-column prop="quantity" label="数量" width="80" />
          <el-table-column label="金额" width="120">
            <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
          </el-table-column>
        </el-table>
      </div>
    </div>

    <div class="card" style="margin-top: 16px">
      <div class="section-title" style="margin-top: 0">技师绩效明细</div>
      <el-table :data="all.technicianWorkload || []" size="small" empty-text="暂无数据">
        <el-table-column prop="technicianName" label="技师" min-width="120" />
        <el-table-column prop="total" label="总工单" width="100" />
        <el-table-column prop="completed" label="已完成" width="100" />
        <el-table-column label="完成率" width="120">
          <template #default="{ row }">{{ row.total ? formatNumber((row.completed / row.total) * 100, 1) + '%' : '-' }}</template>
        </el-table-column>
        <el-table-column label="平均评分" width="120">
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
const preset = ref('30')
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

function applyPreset(val: string | number | boolean | undefined) {
  if (val === 'month') {
    const now = new Date()
    const first = new Date(now.getFullYear(), now.getMonth(), 1)
    const p = (n: number) => String(n).padStart(2, '0')
    range.value = [`${first.getFullYear()}-${p(first.getMonth() + 1)}-${p(first.getDate())}`, todayStr()]
  } else {
    const days = Number(val) || 30
    range.value = [todayStr(-(days - 1)), todayStr()]
  }
  load()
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
    grid: { left: 40, right: 20, top: 34, bottom: 30 },
    xAxis: { type: 'category', data: rows.map((r: any) => String(r.date).slice(5)), ...axisStyle },
    yAxis: { type: 'value', minInterval: 1, ...axisStyle },
    series: [
      { name: '新增', type: 'bar', barMaxWidth: 18, data: rows.map((r: any) => r.created), itemStyle: { color: '#3b82f6', borderRadius: [4, 4, 0, 0] } },
      { name: '完成', type: 'line', smooth: true, data: rows.map((r: any) => r.completed), itemStyle: { color: '#16a34a' } }
    ]
  }
})

const revenueTrendOption = computed(() => {
  const rows = all.revenueTrend || []
  let sum = 0
  const acc = rows.map((r: any) => {
    sum += Number(r.revenue || 0)
    return Number(sum.toFixed(2))
  })
  return {
    tooltip: { trigger: 'axis' },
    legend: { data: ['当日收款', '累计收款'], top: 0 },
    grid: { left: 60, right: 20, top: 34, bottom: 30 },
    xAxis: { type: 'category', data: rows.map((r: any) => String(r.date).slice(5)), ...axisStyle },
    yAxis: { type: 'value', ...axisStyle },
    series: [
      { name: '当日收款', type: 'bar', barMaxWidth: 18, data: rows.map((r: any) => Number(r.revenue || 0)), itemStyle: { color: '#fbbf24', borderRadius: [4, 4, 0, 0] } },
      { name: '累计收款', type: 'line', smooth: true, data: acc, itemStyle: { color: '#d97706' } }
    ]
  }
})

const statusOption = computed(() => {
  const rows = (all.statusDistribution || []).filter((r: any) => Number(r.count) > 0)
  return {
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0, type: 'scroll' },
    series: [
      { type: 'pie', radius: ['38%', '66%'], center: ['50%', '45%'], label: { formatter: '{b}\n{c}' }, data: rows.map((r: any) => ({ name: r.statusLabel || r.status, value: r.count })) }
    ]
  }
})

const faultOption = computed(() => {
  const rows = all.faultDistribution || []
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 90, right: 30, top: 16, bottom: 24 },
    xAxis: { type: 'value', minInterval: 1, ...axisStyle },
    yAxis: { type: 'category', data: rows.map((r: any) => r.category || '未分类'), ...axisStyle },
    series: [{ type: 'bar', barMaxWidth: 20, data: rows.map((r: any) => r.count), itemStyle: { color: '#6366f1', borderRadius: [0, 6, 6, 0] } }]
  }
})

const workloadOption = computed(() => {
  const rows = all.technicianWorkload || []
  return {
    tooltip: { trigger: 'axis' },
    legend: { data: ['总工单', '已完成'], top: 0 },
    grid: { left: 40, right: 20, top: 34, bottom: 30 },
    xAxis: { type: 'category', data: rows.map((r: any) => r.technicianName || '-'), ...axisStyle },
    yAxis: { type: 'value', minInterval: 1, ...axisStyle },
    series: [
      { name: '总工单', type: 'bar', barMaxWidth: 20, data: rows.map((r: any) => r.total), itemStyle: { color: '#93c5fd', borderRadius: [4, 4, 0, 0] } },
      { name: '已完成', type: 'bar', barMaxWidth: 20, data: rows.map((r: any) => r.completed), itemStyle: { color: '#2563eb', borderRadius: [4, 4, 0, 0] } }
    ]
  }
})

const satisfactionOption = computed(() => {
  const rows = all.satisfactionTrend || []
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 20, top: 24, bottom: 30 },
    xAxis: { type: 'category', data: rows.map((r: any) => String(r.date).slice(5)), ...axisStyle },
    yAxis: { type: 'value', min: 0, max: 5, ...axisStyle },
    series: [{ name: '平均评分', type: 'line', smooth: true, data: rows.map((r: any) => Number(r.rating || 0)), itemStyle: { color: '#8b5cf6' }, areaStyle: { color: 'rgba(139,92,246,0.10)' } }]
  }
})

const materialOption = computed(() => {
  const rows = all.materialConsumption || []
  const top = [...rows].sort((a: any, b: any) => Number(b.amount || 0) - Number(a.amount || 0)).slice(0, 10)
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 100, right: 30, top: 16, bottom: 24 },
    xAxis: { type: 'value', ...axisStyle },
    yAxis: { type: 'category', data: top.map((r: any) => r.materialName), ...axisStyle },
    series: [{ type: 'bar', barMaxWidth: 18, data: top.map((r: any) => Number(r.amount || 0)), itemStyle: { color: '#14b8a6', borderRadius: [0, 6, 6, 0] } }]
  }
})

onMounted(load)
</script>
