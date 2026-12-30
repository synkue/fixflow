<template>
  <div class="page">
    <PageHeader title="平台订单" subtitle="租户订阅续费订单与线下收款确认">
      <template #actions>
        <el-button @click="load">刷新</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="filter-bar">
        <el-input v-model="query.keyword" placeholder="订单号/租户名称" clearable @keyup.enter="search" />
        <el-select v-model="query.status" placeholder="订单状态" clearable @change="search" style="width: 140px">
          <el-option label="待支付" value="PENDING" />
          <el-option label="已支付" value="PAID" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="rows" stripe empty-text="暂无平台订单">
        <el-table-column prop="orderNo" label="订单号" width="175">
          <template #default="{ row }"><span class="mono">{{ row.orderNo }}</span></template>
        </el-table-column>
        <el-table-column prop="tenantName" label="租户" min-width="140" show-overflow-tooltip />
        <el-table-column prop="planName" label="套餐" width="110" />
        <el-table-column prop="periodMonths" label="月数" width="70" />
        <el-table-column label="金额" width="115">
          <template #default="{ row }"><span class="money">{{ formatMoney(row.amount) }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="95">
          <template #default="{ row }">
            <span class="pill" :class="row.status === 'PAID' ? 'green' : 'orange'">{{ row.status === 'PAID' ? '已收款' : row.status === 'PENDING' ? '待收款' : row.status }}</span>
          </template>
        </el-table-column>
        <el-table-column label="收款渠道" width="95">
          <template #default="{ row }">{{ channelLabel(row.paymentChannel) }}</template>
        </el-table-column>
        <el-table-column label="支付时间" width="145">
          <template #default="{ row }">{{ formatDateTime(row.paidAt) }}</template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
        <el-table-column label="创建时间" width="145">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'PENDING'" size="small" type="primary" @click="confirmPay(row)">确认收款</el-button>
            <span v-else class="muted">已完成</span>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-bar">
        <el-pagination
          v-model:current-page="query.current"
          v-model:page-size="query.size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @current-change="load"
          @size-change="onSizeChange"
        />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import { http } from '@/api/request'
import { usePaged } from '@/composables/usePaged'
import { formatDateTime, formatMoney } from '@/utils/format'

const { query, rows, total, loading, load, search, reset, onSizeChange } = usePaged<any>((params) => http.get('/api/platform/orders', params))

function channelLabel(v: string) {
  if (!v) return '-'
  if (v === 'OFFLINE') return '线下转账'
  if (v === 'WECHAT') return '微信支付'
  if (v === 'ALIPAY') return '支付宝'
  return v
}

async function confirmPay(row: any) {
  try {
    await ElMessageBox.confirm(
      `确认已收到租户「${row.tenantName}」的线下转账 ${formatMoney(row.amount)}？确认后订单变为已支付，并自动开通/续费套餐。`,
      '确认收款',
      { type: 'warning', confirmButtonText: '确认已收款', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  await http.post(`/api/platform/orders/${row.id}/pay`, { channel: 'OFFLINE' })
  ElMessage.success('已确认收款，套餐已开通/续费')
  load()
}

onMounted(load)
</script>
