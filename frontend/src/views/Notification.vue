<template>
  <div class="page">
    <PageHeader title="通知消息" subtitle="工单流转、派单、报价审批与收款通知">
      <template #actions>
        <el-switch v-model="query.unreadOnly" active-text="只看未读" @change="search" />
        <el-button type="primary" plain :disabled="!hasUnread" @click="readAll">全部标为已读</el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div v-loading="loading">
        <div v-if="!loading && rows.length === 0" class="empty-box">暂无消息</div>
        <div v-for="m in rows" :key="m.id" class="msg-item" :class="{ unread: !m.isRead }" @click="openMessage(m)">
          <div class="msg-icon">
            <el-icon :size="18"><BellFilled v-if="!m.isRead" /><Bell v-else /></el-icon>
          </div>
          <div class="msg-body">
            <div class="msg-title">
              <span>{{ m.title }}</span>
              <span v-if="!m.isRead" class="pill red">未读</span>
              <span v-if="m.type" class="pill gray">{{ typeLabel(m.type) }}</span>
            </div>
            <div class="msg-content">{{ m.content }}</div>
            <div class="muted">{{ formatDateTime(m.createdAt) }}</div>
          </div>
          <div class="msg-actions">
            <el-button v-if="!m.isRead" size="small" link type="primary" @click.stop="markRead(m)">标为已读</el-button>
            <el-button v-if="m.bizType === 'WORK_ORDER' && m.bizId" size="small" link type="primary" @click.stop="router.push({ path: '/work-order', query: { id: m.bizId } })">查看工单</el-button>
          </div>
        </div>
      </div>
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
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import { http } from '@/api/request'
import { usePaged } from '@/composables/usePaged'
import { formatDateTime } from '@/utils/format'

const router = useRouter()
const { query, rows, total, loading, load, search, onSizeChange } = usePaged<any>(
  (params) => http.get('/api/notifications', params),
  { unreadOnly: false }
)

const hasUnread = computed(() => rows.value.some((m: any) => !m.isRead))

const typeMap: Record<string, string> = {
  SYSTEM: '系统',
  ORDER: '工单',
  DISPATCH: '派单',
  QUOTE: '报价',
  PAYMENT: '收款',
  CONTRACT: '合同',
  REVIEW: '评价'
}
function typeLabel(t: string) {
  return typeMap[t] || t
}

async function markRead(m: any) {
  if (m.isRead) return
  await http.post(`/api/notifications/${m.id}/read`)
  m.isRead = 1
}

async function openMessage(m: any) {
  await markRead(m)
}

async function readAll() {
  await http.post('/api/notifications/read-all')
  ElMessage.success('已全部标为已读')
  load()
}

onMounted(load)
</script>

<style scoped>
.msg-item {
  display: flex;
  gap: 12px;
  padding: 14px 10px;
  border-bottom: 1px solid #f1f5f9;
  cursor: pointer;
  border-radius: 10px;
  transition: background 0.15s;
}
.msg-item:hover {
  background: #f8fafc;
}
.msg-item.unread {
  background: #f0f7ff;
}
.msg-icon {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: #e0edff;
  color: #2563eb;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.msg-body {
  flex: 1;
  min-width: 0;
}
.msg-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  font-size: 14px;
  flex-wrap: wrap;
}
.msg-content {
  font-size: 13px;
  color: #475569;
  margin: 4px 0;
  line-height: 1.6;
  word-break: break-word;
}
.msg-actions {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 4px;
  flex-shrink: 0;
}
</style>
