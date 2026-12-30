<template>
  <div class="page">
    <PageHeader title="登录日志" subtitle="账号登录成功与失败记录" />

    <div class="card">
      <div class="filter-bar">
        <el-input v-model="query.username" placeholder="用户名" clearable @keyup.enter="search" />
        <el-select v-model="query.success" placeholder="登录结果" clearable @change="search" style="width: 130px">
          <el-option label="成功" :value="1" />
          <el-option label="失败" :value="0" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>
      <el-table v-loading="loading" :data="rows" stripe empty-text="暂无登录日志">
        <el-table-column label="时间" width="160">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column prop="username" label="用户名" width="130" />
        <el-table-column prop="ip" label="IP 地址" width="140" />
        <el-table-column label="结果" width="90">
          <template #default="{ row }">
            <span class="pill" :class="row.success === 1 ? 'green' : 'red'">{{ row.success === 1 ? '成功' : '失败' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="message" label="说明" min-width="180" show-overflow-tooltip />
        <el-table-column prop="userAgent" label="浏览器 / 客户端" min-width="220" show-overflow-tooltip />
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
import PageHeader from '@/components/PageHeader.vue'
import { http } from '@/api/request'
import { usePaged } from '@/composables/usePaged'
import { formatDateTime } from '@/utils/format'

const { query, rows, total, loading, load, search, reset, onSizeChange } = usePaged<any>((params) => http.get('/api/system/logs/login', params))

onMounted(load)
</script>
