<template>
  <div class="page">
    <PageHeader title="操作日志" subtitle="系统关键操作审计记录" />

    <div class="card">
      <div class="filter-bar">
        <el-input v-model="query.keyword" placeholder="操作人/请求地址/动作" clearable @keyup.enter="search" />
        <el-input v-model="query.module" placeholder="模块名称" clearable @keyup.enter="search" style="width: 150px" />
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>
      <el-table v-loading="loading" :data="rows" stripe empty-text="暂无操作日志">
        <el-table-column label="时间" width="150">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column prop="username" label="操作人" width="100" />
        <el-table-column prop="module" label="模块" width="110" />
        <el-table-column prop="action" label="动作" width="140" show-overflow-tooltip />
        <el-table-column label="请求" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="mono">{{ row.requestMethod }} {{ row.requestUri }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="ip" label="IP" width="130" />
        <el-table-column label="结果" width="80">
          <template #default="{ row }">
            <span class="pill" :class="row.success === 1 ? 'green' : 'red'">{{ row.success === 1 ? '成功' : '失败' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="耗时" width="80">
          <template #default="{ row }">{{ row.durationMs }}ms</template>
        </el-table-column>
        <el-table-column label="操作" width="80" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="showDetail(row)">详情</el-button>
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

    <el-drawer v-model="detailVisible" title="操作日志详情" size="560px" destroy-on-close>
      <div v-if="current" class="info-grid">
        <div class="info-item"><span class="info-label">操作人</span><span>{{ current.username }}（ID {{ current.userId }}）</span></div>
        <div class="info-item"><span class="info-label">模块 / 动作</span><span>{{ current.module }} / {{ current.action }}</span></div>
        <div class="info-item"><span class="info-label">请求方法</span><span>{{ current.requestMethod }}</span></div>
        <div class="info-item"><span class="info-label">请求地址</span><span class="mono">{{ current.requestUri }}</span></div>
        <div class="info-item"><span class="info-label">IP</span><span>{{ current.ip || '-' }}</span></div>
        <div class="info-item"><span class="info-label">耗时</span><span>{{ current.durationMs }} ms</span></div>
        <div class="info-item"><span class="info-label">结果</span><span :class="current.success === 1 ? 'text-success' : 'text-danger'">{{ current.success === 1 ? '成功' : '失败' }}</span></div>
        <div class="info-item"><span class="info-label">时间</span><span>{{ formatDateTime(current.createdAt) }}</span></div>
        <div class="info-item" style="grid-column: 1 / -1; flex-direction: column">
          <span class="info-label">请求参数</span>
          <pre class="code-box">{{ pretty(current.params) }}</pre>
        </div>
        <div v-if="current.errorMsg" class="info-item" style="grid-column: 1 / -1; flex-direction: column">
          <span class="info-label">错误信息</span>
          <pre class="code-box text-danger">{{ current.errorMsg }}</pre>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import PageHeader from '@/components/PageHeader.vue'
import { http } from '@/api/request'
import { usePaged } from '@/composables/usePaged'
import { formatDateTime } from '@/utils/format'

const { query, rows, total, loading, load, search, reset, onSizeChange } = usePaged<any>((params) => http.get('/api/system/logs/operation', params))

const detailVisible = ref(false)
const current = ref<any>(null)
function showDetail(row: any) {
  current.value = row
  detailVisible.value = true
}
function pretty(v: any) {
  if (!v) return '-'
  try {
    return JSON.stringify(JSON.parse(v), null, 2)
  } catch {
    return String(v)
  }
}

onMounted(load)
</script>

<style scoped>
.code-box {
  margin: 6px 0 0;
  background: #f8fafc;
  border-radius: 8px;
  padding: 10px;
  font-size: 12px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-all;
  max-height: 320px;
  overflow: auto;
  font-family: 'SFMono-Regular', Consolas, monospace;
  width: 100%;
}
</style>
