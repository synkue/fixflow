<template>
  <div class="page">
    <PageHeader title="工单管理" subtitle="工单受理、审核、派单、上门服务、报价收款到归档的全流程管理">
      <template #actions>
        <el-button @click="load">刷新</el-button>
        <el-button v-if="auth.hasPerm('wko:order:create')" type="primary" @click="openCreate">
          <el-icon><Plus /></el-icon><span>新增工单</span>
        </el-button>
      </template>
    </PageHeader>

    <div class="card">
      <div class="filter-bar">
        <el-input v-model="query.keyword" placeholder="工单号/客户/故障描述/联系人" clearable @keyup.enter="search" />
        <el-select v-model="query.status" placeholder="工单状态" clearable>
          <el-option v-for="s in ORDER_STATUS_OPTIONS" :key="s.value" :label="s.label" :value="s.value" />
        </el-select>
        <el-select v-model="query.priority" placeholder="优先级" clearable>
          <el-option v-for="p in PRIORITY_OPTIONS" :key="p.value" :label="p.label" :value="p.value" />
        </el-select>
        <el-select v-model="query.source" placeholder="来源" clearable>
          <el-option v-for="s in SOURCE_OPTIONS" :key="s.value" :label="s.label" :value="s.value" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="rows" stripe empty-text="暂无工单数据" @row-dblclick="openDetail">
        <el-table-column prop="orderNo" label="工单号" width="150" fixed="left">
          <template #default="{ row }">
            <button class="link-btn mono" @click="openDetail(row)">{{ row.orderNo }}</button>
            <span v-if="row.overdue" class="pill red" style="margin-left: 4px">超时</span>
          </template>
        </el-table-column>
        <el-table-column prop="customerName" label="客户" min-width="120" show-overflow-tooltip />
        <el-table-column label="联系人" width="130">
          <template #default="{ row }">
            <div>{{ row.contactName || '-' }}</div>
            <div class="muted">{{ row.contactPhone }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="faultDesc" label="故障描述" min-width="170" show-overflow-tooltip />
        <el-table-column label="优先级" width="80">
          <template #default="{ row }">
            <el-tag size="small" :type="(PRIORITY_MAP[row.priority]?.type as any) || 'info'" effect="light">{{ PRIORITY_MAP[row.priority]?.label || row.priority }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag size="small" :type="(ORDER_STATUS_MAP[row.status]?.type as any) || 'info'">{{ row.statusLabel || ORDER_STATUS_MAP[row.status]?.label || row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="technicianName" label="技师" width="90">
          <template #default="{ row }">{{ row.technicianName || '-' }}</template>
        </el-table-column>
        <el-table-column label="应收/实收" width="140">
          <template #default="{ row }">
            <div>{{ formatMoney(row.estimatedAmount) }}</div>
            <div class="muted">{{ formatMoney(row.actualAmount) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="140">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button v-if="canEdit(row)" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="row.status === 'PENDING_AUDIT' && auth.hasPerm('wko:order:edit')" link type="success" @click="quickAudit(row)">审核</el-button>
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

    <!-- 新增/编辑工单 -->
    <el-dialog v-model="editVisible" :title="form.id ? '编辑工单' : '新增工单'" width="720px" top="5vh" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <div class="grid-2">
          <el-form-item label="所属客户" prop="customerId">
            <el-select v-model="form.customerId" filterable clearable placeholder="选择客户（可空）" style="width: 100%" @change="onCustomerChange">
              <el-option v-for="c in customers" :key="c.id" :label="`${c.name} ${c.phone || ''}`" :value="c.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="关联设备">
            <el-select v-model="form.deviceId" clearable filterable placeholder="选择设备（可空）" style="width: 100%" @change="onDeviceChange">
              <el-option v-for="d in devices" :key="d.id" :label="`${d.name} ${d.deviceNo || ''}`" :value="d.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="联系人">
            <el-input v-model="form.contactName" placeholder="联系人姓名" />
          </el-form-item>
          <el-form-item label="联系电话">
            <el-input v-model="form.contactPhone" placeholder="联系电话" />
          </el-form-item>
          <el-form-item label="故障分类">
            <el-select v-model="form.faultCategory" clearable placeholder="故障类型" style="width: 100%">
              <el-option v-for="s in SERVICE_TYPE_OPTIONS" :key="s.value" :label="s.label" :value="s.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="优先级">
            <el-select v-model="form.priority" style="width: 100%">
              <el-option v-for="p in PRIORITY_OPTIONS" :key="p.value" :label="p.label" :value="p.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="工单来源">
            <el-select v-model="form.source" style="width: 100%">
              <el-option v-for="s in SOURCE_OPTIONS" :key="s.value" :label="s.label" :value="s.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="预约时间">
            <el-date-picker v-model="form.appointmentTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss+08:00" placeholder="预约上门时间" style="width: 100%" />
          </el-form-item>
          <el-form-item label="预估金额">
            <el-input-number v-model="form.estimatedAmount" :min="0" :precision="2" :controls="false" placeholder="预估维修金额" style="width: 100%" />
          </el-form-item>
        </div>
        <el-form-item label="服务地址">
          <el-input v-model="form.serviceAddress" placeholder="上门服务地址" />
        </el-form-item>
        <el-form-item label="故障描述" prop="faultDesc">
          <el-input v-model="form.faultDesc" type="textarea" :rows="3" placeholder="请详细描述故障现象" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <!-- 工单详情 -->
    <el-drawer v-model="detailVisible" :title="`工单详情 ${detail.order?.orderNo || ''}`" size="920px" destroy-on-close>
      <div v-loading="detailLoading">
        <template v-if="detail.order">
          <div class="detail-head">
            <div class="head-main">
              <span class="order-no">{{ detail.order.orderNo }}</span>
              <el-tag :type="(ORDER_STATUS_MAP[detail.order.status]?.type as any) || 'info'">{{ detail.order.statusLabel || ORDER_STATUS_MAP[detail.order.status]?.label || detail.order.status }}</el-tag>
              <el-tag :type="(PRIORITY_MAP[detail.order.priority]?.type as any) || 'info'" effect="plain">{{ PRIORITY_MAP[detail.order.priority]?.label || detail.order.priority }}</el-tag>
              <span v-if="detail.order.overdue" class="pill red">SLA 超时</span>
              <span class="pill gray">{{ sourceLabel(detail.order.source) }}</span>
            </div>
            <div class="head-actions">
              <el-button v-if="detail.order.status === 'PENDING_AUDIT' && auth.hasPerm('wko:order:edit')" type="primary" size="small" @click="doAudit">审核通过</el-button>
              <el-button v-if="detail.order.status === 'PENDING_DISPATCH' && auth.hasPerm('wko:order:assign')" type="primary" size="small" @click="openRecommend('assign')">派单</el-button>
              <el-button v-if="['PENDING_ACCEPT', 'ACCEPTED', 'PENDING_VISIT'].includes(detail.order.status) && auth.hasPerm('wko:order:reassign')" size="small" @click="openRecommend('reassign')">转派</el-button>
              <el-button v-if="detail.order.status === 'PENDING_ACCEPT' && auth.hasPerm('wko:order:accept')" type="success" size="small" @click="doAction('accept', '确认接单？')">接单</el-button>
              <el-button v-if="detail.order.status === 'PENDING_ACCEPT' && auth.hasPerm('wko:order:reject')" type="danger" plain size="small" @click="doReject">拒单</el-button>
              <el-button v-if="detail.order.status === 'ACCEPTED' && (auth.hasPerm('wko:order:accept') || auth.hasPerm('srv:record:manage'))" type="primary" size="small" @click="doAction('depart', '确认已出发前往客户现场？')">出发</el-button>
              <el-button v-if="['PENDING_VISIT', 'ACCEPTED'].includes(detail.order.status) && (auth.hasPerm('wko:order:accept') || auth.hasPerm('srv:record:manage'))" type="primary" size="small" @click="doAction('arrive', '确认已到达现场并开始服务？')">到达签到</el-button>
              <el-button v-if="detail.order.status === 'IN_SERVICE' && (auth.hasPerm('srv:record:manage') || auth.hasPerm('fin:quote:manage') || auth.hasPerm('wko:order:edit'))" size="small" @click="doAction('request-quote', '确认检测完成并发起报价？')">发起报价</el-button>
              <el-button v-if="detail.order.status === 'IN_SERVICE' && auth.hasPerm('fin:quote:manage')" type="primary" size="small" @click="openQuote">创建报价单</el-button>
              <el-button v-if="detail.order.status === 'IN_SERVICE' && (auth.hasPerm('srv:record:manage') || auth.hasPerm('wko:order:edit'))" type="success" size="small" @click="doAction('submit-review', '确认维修完成并提交复核？')">提交复核</el-button>
              <el-button v-if="detail.order.status === 'PENDING_REVIEW' && auth.hasPerm('wko:order:edit')" type="primary" size="small" @click="doAction('approve-review', '确认复核通过？')">复核通过</el-button>
              <el-button v-if="detail.order.status === 'PENDING_PAYMENT' && auth.hasPerm('fin:payment:create')" type="success" size="small" @click="openPay">登记收款</el-button>
              <el-button v-if="detail.order.status === 'PENDING_PAYMENT' && (auth.hasPerm('wko:order:edit') || auth.hasPerm('fin:payment:create'))" type="primary" size="small" @click="doAction('complete', '确认款项已结清并完成工单？')">完成工单</el-button>
              <el-button v-if="detail.order.status === 'COMPLETED' && auth.hasPerm('wko:order:close')" size="small" @click="doAction('close', '确认归档关闭该工单？')">关闭归档</el-button>
              <el-button v-if="['PENDING_AUDIT', 'PENDING_DISPATCH', 'PENDING_ACCEPT', 'ACCEPTED', 'PENDING_VISIT'].includes(detail.order.status) && auth.hasPerm('wko:order:cancel')" type="danger" plain size="small" @click="doReasonAction('cancel', '撤销工单', '撤销原因')">撤销</el-button>
              <el-button v-if="['COMPLETED', 'CLOSED', 'CANCELLED'].includes(detail.order.status) && auth.hasPerm('wko:order:reopen')" size="small" @click="doReasonAction('reopen', '重开工单', '重开原因')">重开</el-button>
              <el-button v-if="detail.order.status !== 'CLOSED' && auth.hasPerm('srv:record:list')" size="small" @click="goService">服务记录</el-button>
            </div>
          </div>

          <el-tabs v-model="detailTab">
            <el-tab-pane label="基本信息" name="info">
              <div class="info-grid">
                <div class="info-item"><span class="info-label">客户</span><span>{{ detail.customer?.name || detail.order.customerName || '-' }}</span></div>
                <div class="info-item"><span class="info-label">联系人</span><span>{{ detail.order.contactName || '-' }} {{ detail.order.contactPhone || '' }}</span></div>
                <div class="info-item"><span class="info-label">设备</span><span>{{ detail.device?.name || detail.order.deviceName || '-' }} {{ detail.device?.brand || '' }} {{ detail.device?.model || '' }}</span></div>
                <div class="info-item"><span class="info-label">故障分类</span><span>{{ serviceTypeLabel(detail.order.faultCategory) }}</span></div>
                <div class="info-item"><span class="info-label">技师</span><span>{{ detail.technician?.nickname || detail.order.technicianName || '未派单' }} {{ detail.order.technicianPhone || detail.technician?.phone || '' }}</span></div>
                <div class="info-item"><span class="info-label">预约时间</span><span>{{ formatDateTime(detail.order.appointmentTime) }}</span></div>
                <div class="info-item"><span class="info-label">SLA 截止</span><span>{{ formatDateTime(detail.order.slaDeadline) }}</span></div>
                <div class="info-item"><span class="info-label">完成时间</span><span>{{ formatDateTime(detail.order.completedAt) }}</span></div>
                <div class="info-item"><span class="info-label">预估金额</span><span>{{ formatMoney(detail.order.estimatedAmount) }}</span></div>
                <div class="info-item"><span class="info-label">实际金额</span><span>{{ formatMoney(detail.order.actualAmount) }}</span></div>
                <div class="info-item"><span class="info-label">已收 / 已退</span><span>{{ formatMoney(detail.paidAmount) }} / {{ formatMoney(detail.refundedAmount) }}</span></div>
                <div class="info-item"><span class="info-label">创建时间</span><span>{{ formatDateTime(detail.order.createdAt) }}</span></div>
                <div class="info-item" style="grid-column: 1 / -1"><span class="info-label">服务地址</span><span>{{ detail.order.serviceAddress || '-' }}</span></div>
                <div class="info-item" style="grid-column: 1 / -1"><span class="info-label">故障描述</span><span>{{ detail.order.faultDesc || '-' }}</span></div>
                <div v-if="detail.order.cancelReason" class="info-item" style="grid-column: 1 / -1"><span class="info-label">撤销原因</span><span class="text-danger">{{ detail.order.cancelReason }}</span></div>
                <div v-if="detail.order.rejectReason" class="info-item" style="grid-column: 1 / -1"><span class="info-label">拒单原因</span><span>{{ detail.order.rejectReason }}</span></div>
              </div>

              <div class="section-title">状态流转记录</div>
              <div class="timeline-box">
                <el-timeline v-if="(detail.statusLogs || []).length">
                  <el-timeline-item
                    v-for="log in detail.statusLogs"
                    :key="log.id"
                    :timestamp="formatDateTime(log.createdAt)"
                    :type="log.toStatus === 'COMPLETED' || log.toStatus === 'CLOSED' ? 'success' : log.toStatus === 'CANCELLED' ? 'danger' : 'primary'"
                    placement="top"
                  >
                    <div class="log-title">
                      <b>{{ ORDER_STATUS_MAP[log.toStatus]?.label || log.toStatus }}</b>
                      <span v-if="log.operatorName" class="muted"> · {{ log.operatorName }}</span>
                    </div>
                    <div class="log-reason">{{ log.reason || '-' }}</div>
                  </el-timeline-item>
                </el-timeline>
                <div v-else class="empty-box">暂无状态记录</div>
              </div>
            </el-tab-pane>

            <el-tab-pane label="服务记录" name="service">
              <template v-if="detail.serviceRecord">
                <div class="info-grid">
                  <div class="info-item"><span class="info-label">故障诊断</span><span>{{ detail.serviceRecord.faultDiagnosis || '-' }}</span></div>
                  <div class="info-item"><span class="info-label">维修结果</span><span>{{ detail.serviceRecord.result || '-' }}</span></div>
                  <div class="info-item" style="grid-column: 1 / -1"><span class="info-label">维修步骤</span><span style="white-space: pre-wrap">{{ detail.serviceRecord.repairSteps || '-' }}</span></div>
                  <div class="info-item"><span class="info-label">到达时间</span><span>{{ formatDateTime(detail.serviceRecord.arrivalAt) }}</span></div>
                  <div class="info-item"><span class="info-label">完成时间</span><span>{{ formatDateTime(detail.serviceRecord.finishAt) }}</span></div>
                </div>
                <div class="section-title">现场照片（{{ (detail.serviceAttachments || []).length }}）</div>
                <div v-if="(detail.serviceAttachments || []).length" class="photo-grid">
                  <div v-for="p in detail.serviceAttachments" :key="p.id" class="photo-item">
                    <el-image :src="p.url" :preview-src-list="photoUrls" fit="cover" style="width: 100%; height: 110px; border-radius: 8px" />
                    <div class="muted">{{ TICKET_STAGE_LABEL[p.stage] || p.stage }}</div>
                  </div>
                </div>
                <div v-else class="empty-box" style="padding: 14px 0">暂无现场照片</div>
                <div class="section-title">客户签名</div>
                <div v-if="detail.signature">
                  <div class="muted" style="margin-bottom: 6px">签署人：{{ detail.signature.signerName }} · {{ formatDateTime(detail.signature.signedAt) }}</div>
                  <img :src="detail.signature.signatureData" alt="客户签名" class="sig-img" />
                </div>
                <div v-else class="empty-box" style="padding: 14px 0">客户尚未签名</div>
              </template>
              <div v-else class="empty-box">尚未填写服务记录，技师到达现场后可在“上门服务”中填写</div>
            </el-tab-pane>

            <el-tab-pane :label="`报价与收款（${(detail.quotes || []).length}）`" name="finance">
              <div class="section-title" style="margin-top: 0">
                报价单
                <el-button v-if="['IN_SERVICE', 'PENDING_QUOTE'].includes(detail.order.status) && auth.hasPerm('fin:quote:manage')" type="primary" size="small" link @click="openQuote">+ 创建报价</el-button>
              </div>
              <el-table :data="detail.quotes || []" size="small" empty-text="暂无报价单">
                <el-table-column prop="quoteNo" label="报价单号" width="140">
                  <template #default="{ row }">
                    <button class="link-btn mono" @click="showQuote(row)">{{ row.quoteNo }}</button>
                  </template>
                </el-table-column>
                <el-table-column prop="version" label="版本" width="60">
                  <template #default="{ row }">V{{ row.version }}</template>
                </el-table-column>
                <el-table-column label="合计金额" width="110">
                  <template #default="{ row }">{{ formatMoney(row.totalAmount) }}</template>
                </el-table-column>
                <el-table-column label="状态" width="110">
                  <template #default="{ row }">
                    <el-tag size="small" :type="(QUOTE_STATUS_MAP[row.status]?.type as any) || 'info'">{{ QUOTE_STATUS_MAP[row.status]?.label || row.status }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="操作" min-width="180">
                  <template #default="{ row }">
                    <el-button v-if="row.status === 'DRAFT' && auth.hasPerm('fin:quote:manage')" link type="primary" @click="quoteAction(row, 'submit', '提交审批')">提交审批</el-button>
                    <el-button v-if="row.status === 'PENDING_APPROVAL' && auth.hasPerm('fin:quote:approve')" link type="success" @click="quoteAction(row, 'approve', '审批通过')">审批通过</el-button>
                    <el-button v-if="row.status === 'APPROVED' && auth.hasPerm('fin:quote:manage')" link type="primary" @click="quoteAction(row, 'send', '发送客户确认')">发送客户</el-button>
                    <el-button v-if="row.status === 'SENT' && auth.hasPerm('fin:quote:confirm') && detail.order.status === 'PENDING_CONFIRM'" link type="success" @click="quoteAction(row, 'confirm', '客户确认该报价？')">客户确认</el-button>
                    <el-button v-if="row.status === 'SENT' && auth.hasPerm('fin:quote:confirm') && detail.order.status === 'PENDING_CONFIRM'" link type="danger" @click="rejectQuote(row)">客户拒绝</el-button>
                  </template>
                </el-table-column>
              </el-table>

              <div class="section-title">
                收款记录
                <el-button v-if="detail.order.status === 'PENDING_PAYMENT' && auth.hasPerm('fin:payment:create')" type="primary" size="small" link @click="openPay">+ 登记收款</el-button>
              </div>
              <el-table :data="detail.payments || []" size="small" empty-text="暂无收款记录">
                <el-table-column prop="paymentNo" label="收款单号" width="150" />
                <el-table-column label="金额" width="110">
                  <template #default="{ row }"><span class="money">{{ formatMoney(row.amount) }}</span></template>
                </el-table-column>
                <el-table-column label="方式" width="100">
                  <template #default="{ row }">{{ methodLabel(row.method) }}</template>
                </el-table-column>
                <el-table-column label="收款时间" width="140">
                  <template #default="{ row }">{{ formatDateTime(row.paidAt) }}</template>
                </el-table-column>
                <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
                <el-table-column label="操作" width="80">
                  <template #default="{ row }">
                    <el-button v-if="auth.hasPerm('fin:refund:create')" link type="danger" @click="openRefund(row)">退款</el-button>
                  </template>
                </el-table-column>
              </el-table>

              <div class="section-title">退款记录</div>
              <el-table :data="detail.refunds || []" size="small" empty-text="暂无退款记录">
                <el-table-column prop="refundNo" label="退款单号" width="150" />
                <el-table-column label="金额" width="110">
                  <template #default="{ row }"><span class="text-danger">{{ formatMoney(row.amount) }}</span></template>
                </el-table-column>
                <el-table-column prop="reason" label="原因" min-width="140" show-overflow-tooltip />
                <el-table-column label="状态" width="90">
                  <template #default="{ row }">{{ row.status === 'SUCCESS' ? '已退款' : row.status }}</template>
                </el-table-column>
                <el-table-column label="时间" width="140">
                  <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
                </el-table-column>
              </el-table>
            </el-tab-pane>

            <el-tab-pane label="派单记录" name="dispatch">
              <el-table :data="detail.dispatchRecords || []" size="small" empty-text="暂无派单记录">
                <el-table-column label="技师" min-width="110">
                  <template #default="{ row }">{{ row.technicianName || techName(row.technicianId) }}</template>
                </el-table-column>
                <el-table-column label="方式" width="90">
                  <template #default="{ row }">{{ row.mode === 'AUTO' ? '自动推荐' : '人工派单' }}</template>
                </el-table-column>
                <el-table-column prop="score" label="评分" width="80" />
                <el-table-column prop="reason" label="说明" min-width="180" show-overflow-tooltip />
                <el-table-column label="时间" width="140">
                  <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
                </el-table-column>
              </el-table>
            </el-tab-pane>

            <el-tab-pane label="评价" name="review">
              <template v-if="detail.review">
                <div class="info-grid">
                  <div class="info-item"><span class="info-label">总体评分</span><span><el-rate :model-value="detail.review.ratingOverall" disabled /></span></div>
                  <div class="info-item"><span class="info-label">服务态度</span><span>{{ detail.review.ratingAttitude || '-' }} 星</span></div>
                  <div class="info-item"><span class="info-label">维修质量</span><span>{{ detail.review.ratingQuality || '-' }} 星</span></div>
                  <div class="info-item"><span class="info-label">响应速度</span><span>{{ detail.review.ratingSpeed || '-' }} 星</span></div>
                  <div class="info-item" style="grid-column: 1 / -1"><span class="info-label">评价内容</span><span>{{ detail.review.content || '-' }}</span></div>
                  <div class="info-item"><span class="info-label">评价时间</span><span>{{ formatDateTime(detail.review.createdAt) }}</span></div>
                </div>
              </template>
              <div v-else class="empty-box">该工单暂无客户评价</div>
            </el-tab-pane>
          </el-tabs>
        </template>
      </div>
    </el-drawer>

    <QuoteFormDialog v-model="quoteVisible" :order-id="detail.order?.id" :order-no="detail.order?.orderNo" @saved="onQuoteSaved" />
    <RecommendDialog v-model="recVisible" :order-id="detail.order?.id" :mode="recMode" @done="onAssignDone" />

    <!-- 报价单详情 -->
    <el-dialog v-model="quoteDetailVisible" :title="`报价单 ${quoteDetail.quote?.quoteNo || ''}`" width="700px" destroy-on-close>
      <template v-if="quoteDetail.quote">
        <div class="info-grid" style="margin-bottom: 12px">
          <div class="info-item"><span class="info-label">状态</span><span>{{ QUOTE_STATUS_MAP[quoteDetail.quote.status]?.label || quoteDetail.quote.status }}</span></div>
          <div class="info-item"><span class="info-label">版本</span><span>V{{ quoteDetail.quote.version }}</span></div>
          <div class="info-item"><span class="info-label">小计</span><span>{{ formatMoney(quoteDetail.quote.subtotal) }}</span></div>
          <div class="info-item"><span class="info-label">优惠</span><span>-{{ formatMoney(quoteDetail.quote.discountAmount) }}</span></div>
          <div class="info-item"><span class="info-label">税率</span><span>{{ formatNumber(Number(quoteDetail.quote.taxRate || 0) * 100, 2) }}%</span></div>
          <div class="info-item"><span class="info-label">合计</span><span class="money">{{ formatMoney(quoteDetail.quote.totalAmount) }}</span></div>
        </div>
        <el-table :data="quoteDetail.items || []" size="small">
          <el-table-column label="类型" width="90">
            <template #default="{ row }">{{ feeTypeLabel(row.feeType) }}</template>
          </el-table-column>
          <el-table-column prop="name" label="费用名称" min-width="140" />
          <el-table-column prop="quantity" label="数量" width="70" />
          <el-table-column label="单价" width="90">
            <template #default="{ row }">{{ formatMoney(row.unitPrice) }}</template>
          </el-table-column>
          <el-table-column label="金额" width="100">
            <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
          </el-table-column>
          <el-table-column prop="remark" label="备注" min-width="100" show-overflow-tooltip />
        </el-table>
        <div v-if="quoteDetail.quote.remark" class="muted" style="margin-top: 10px">备注：{{ quoteDetail.quote.remark }}</div>
      </template>
    </el-dialog>

    <!-- 登记收款 -->
    <el-dialog v-model="payVisible" title="登记收款" width="520px" destroy-on-close>
      <div v-if="finInfo.orderId" class="pay-summary">
        <div><span class="muted">应收</span><b>{{ formatMoney(finInfo.payable) }}</b></div>
        <div><span class="muted">已收</span><b>{{ formatMoney(finInfo.paid) }}</b></div>
        <div><span class="muted">已退</span><b>{{ formatMoney(finInfo.refunded) }}</b></div>
        <div><span class="muted">待收</span><b class="text-danger">{{ formatMoney(finInfo.outstanding) }}</b></div>
      </div>
      <el-alert v-if="finInfo.orderId && !finInfo.quote" type="warning" :closable="false" show-icon title="该工单尚无已确认的报价单，登记收款前请确认应收金额。" style="margin-bottom: 12px" />
      <el-form label-width="90px">
        <el-form-item label="收款金额" required>
          <el-input-number v-model="payForm.amount" :min="0.01" :precision="2" :controls="false" style="width: 100%" />
        </el-form-item>
        <el-form-item label="收款方式" required>
          <el-select v-model="payForm.method" style="width: 100%">
            <el-option v-for="m in PAYMENT_METHOD_OPTIONS" :key="m.value" :label="m.label" :value="m.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="payForm.remark" placeholder="如：现金收讫 / 转账流水号" />
        </el-form-item>
        <el-form-item label="幂等键">
          <el-input v-model="payForm.idempotencyKey" readonly>
            <template #append><el-button @click="payForm.idempotencyKey = genKey('pay')">重新生成</el-button></template>
          </el-input>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="payVisible = false">取消</el-button>
        <el-button type="primary" :loading="paying" @click="submitPay">确认收款</el-button>
      </template>
    </el-dialog>

    <!-- 登记退款 -->
    <el-dialog v-model="refundVisible" title="登记退款" width="480px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="收款单">
          <span class="mono">{{ refundForm.paymentNo }}</span>（{{ formatMoney(refundForm.paidAmount) }}）
        </el-form-item>
        <el-form-item label="退款金额" required>
          <el-input-number v-model="refundForm.amount" :min="0.01" :max="Number(refundForm.maxAmount || 0.01)" :precision="2" :controls="false" style="width: 100%" />
        </el-form-item>
        <el-form-item label="退款原因">
          <el-input v-model="refundForm.reason" type="textarea" :rows="2" placeholder="请填写退款原因" />
        </el-form-item>
        <el-form-item label="幂等键">
          <el-input v-model="refundForm.idempotencyKey" readonly>
            <template #append><el-button @click="refundForm.idempotencyKey = genKey('refund')">重新生成</el-button></template>
          </el-input>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="refundVisible = false">取消</el-button>
        <el-button type="danger" :loading="refunding" @click="submitRefund">确认退款</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import QuoteFormDialog from '@/components/QuoteFormDialog.vue'
import RecommendDialog from '@/components/RecommendDialog.vue'
import { http } from '@/api/request'
import { usePaged } from '@/composables/usePaged'
import { useAuthStore } from '@/stores/auth'
import { loadCustomerOptions } from '@/api/common'
import { formatDateTime, formatMoney, formatNumber, genKey } from '@/utils/format'
import {
  ORDER_STATUS_OPTIONS,
  ORDER_STATUS_MAP,
  PRIORITY_OPTIONS,
  PRIORITY_MAP,
  SERVICE_TYPE_OPTIONS,
  SOURCE_OPTIONS,
  QUOTE_STATUS_MAP,
  PAYMENT_METHOD_OPTIONS,
  TICKET_STAGE_LABEL
} from '@/utils/constants'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const { query, rows, total, loading, load, search, reset, onSizeChange } = usePaged<any>((params) => http.get('/api/work-orders', params))

const customers = ref<any[]>([])
const devices = ref<any[]>([])

function serviceTypeLabel(v: string) {
  return SERVICE_TYPE_OPTIONS.find((s) => s.value === v)?.label || v || '-'
}
function sourceLabel(v: string) {
  return SOURCE_OPTIONS.find((s) => s.value === v)?.label || v || '-'
}
function methodLabel(v: string) {
  return PAYMENT_METHOD_OPTIONS.find((s) => s.value === v)?.label || v || '-'
}
function feeTypeLabel(v: string) {
  const map: Record<string, string> = { LABOR: '人工费', MATERIAL: '材料费', TRAVEL: '上门费', OTHER: '其他' }
  return map[v] || v
}
function canEdit(row: any) {
  return auth.hasPerm('wko:order:edit') && ['PENDING_AUDIT', 'PENDING_DISPATCH'].includes(row.status)
}
function techName(id: any) {
  return id ? `技师#${id}` : '-'
}

// ---------- 新增/编辑 ----------
const editVisible = ref(false)
const saving = ref(false)
const formRef = ref<FormInstance>()
const emptyForm = () => ({
  id: null as number | null,
  customerId: null as number | null,
  contactName: '',
  contactPhone: '',
  deviceId: null as number | null,
  serviceAddress: '',
  faultCategory: '',
  faultDesc: '',
  priority: 'NORMAL',
  source: 'PHONE',
  appointmentTime: '',
  estimatedAmount: undefined as number | undefined
})
const form = reactive(emptyForm())
const rules: FormRules = {
  faultDesc: [{ required: true, message: '请填写故障描述', trigger: 'blur' }]
}

async function loadDevices(customerId: number | null) {
  if (!customerId) {
    devices.value = []
    return
  }
  try {
    const res = await http.get('/api/devices', { current: 1, size: 100, customerId })
    devices.value = res.records || []
  } catch {
    devices.value = []
  }
}
function onCustomerChange(id: any) {
  const c = customers.value.find((x) => x.id === id)
  if (c) {
    if (!form.contactName) form.contactName = c.contactName || c.name || ''
    if (!form.contactPhone) form.contactPhone = c.phone || ''
    if (!form.serviceAddress) form.serviceAddress = c.address || ''
  }
  form.deviceId = null
  loadDevices(id || null)
}
function onDeviceChange(id: any) {
  const d = devices.value.find((x) => x.id === id)
  if (d && !form.serviceAddress) form.serviceAddress = d.location || ''
}

async function openCreate() {
  Object.assign(form, emptyForm())
  devices.value = []
  editVisible.value = true
  if (!customers.value.length) customers.value = await loadCustomerOptions()
}
async function openEdit(row: any) {
  if (!customers.value.length) customers.value = await loadCustomerOptions()
  try {
    const data = await http.get(`/api/work-orders/${row.id}`)
    const o = data.order || {}
    Object.assign(form, emptyForm(), {
      id: o.id,
      customerId: o.customerId || null,
      contactName: o.contactName || '',
      contactPhone: o.contactPhone || '',
      deviceId: o.deviceId || null,
      serviceAddress: o.serviceAddress || '',
      faultCategory: o.faultCategory || '',
      faultDesc: o.faultDesc || '',
      priority: o.priority || 'NORMAL',
      source: o.source || 'PHONE',
      appointmentTime: o.appointmentTime || '',
      estimatedAmount: o.estimatedAmount ?? undefined
    })
    await loadDevices(form.customerId)
    editVisible.value = true
  } catch {
    // 拦截器已提示
  }
}
async function submit() {
  await formRef.value?.validate()
  saving.value = true
  try {
    const payload: any = {
      customerId: form.customerId || null,
      contactName: form.contactName || null,
      contactPhone: form.contactPhone || null,
      deviceId: form.deviceId || null,
      serviceAddress: form.serviceAddress || null,
      faultCategory: form.faultCategory || null,
      faultDesc: form.faultDesc,
      priority: form.priority,
      source: form.source,
      appointmentTime: form.appointmentTime || null,
      estimatedAmount: form.estimatedAmount ?? null
    }
    if (form.id) {
      await http.put(`/api/work-orders/${form.id}`, payload)
      ElMessage.success('工单已更新')
    } else {
      await http.post('/api/work-orders', payload)
      ElMessage.success('工单已创建')
    }
    editVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function quickAudit(row: any) {
  try {
    await ElMessageBox.confirm(`确认审核通过工单 ${row.orderNo}？`, '审核确认', { type: 'info' })
  } catch {
    return
  }
  await http.post(`/api/work-orders/${row.id}/audit`)
  ElMessage.success('审核通过，工单进入派单队列')
  load()
}

// ---------- 详情 ----------
const detailVisible = ref(false)
const detailLoading = ref(false)
const detailTab = ref('info')
const detail = reactive<Record<string, any>>({})
const photoUrls = computed(() => (detail.serviceAttachments || []).map((p: any) => p.url))

async function loadDetail(id: number) {
  detailLoading.value = true
  try {
    const data = await http.get(`/api/work-orders/${id}`)
    Object.keys(detail).forEach((k) => delete detail[k])
    Object.assign(detail, data || {})
  } finally {
    detailLoading.value = false
  }
}
async function openDetail(row: any) {
  detailTab.value = 'info'
  detailVisible.value = true
  await loadDetail(row.id)
}

async function refreshAll() {
  if (detail.order?.id) await loadDetail(detail.order.id)
  load()
}

async function doAction(action: string, confirmText: string) {
  try {
    await ElMessageBox.confirm(confirmText, '操作确认', { type: 'info' })
  } catch {
    return
  }
  await http.post(`/api/work-orders/${detail.order.id}/${action}`)
  ElMessage.success('操作成功')
  await refreshAll()
}
async function doAudit() {
  try {
    await ElMessageBox.confirm('确认审核通过该工单？通过后进入派单队列。', '审核确认', { type: 'info' })
  } catch {
    return
  }
  await http.post(`/api/work-orders/${detail.order.id}/audit`)
  ElMessage.success('审核通过')
  await refreshAll()
}
async function askReason(title: string, label: string): Promise<string | null> {
  try {
    const { value } = await ElMessageBox.prompt(label, title, {
      inputType: 'textarea',
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputValidator: (v: string) => !!(v && v.trim()) || `请填写${label}`
    })
    return (value || '').trim()
  } catch {
    return null
  }
}
async function doReject() {
  const reason = await askReason('拒单', '拒单原因')
  if (!reason) return
  await http.post(`/api/work-orders/${detail.order.id}/reject`, { reason })
  ElMessage.success('已拒单，工单退回派单队列')
  await refreshAll()
}
async function doReasonAction(action: string, title: string, label: string) {
  const reason = await askReason(title, label)
  if (!reason) return
  await http.post(`/api/work-orders/${detail.order.id}/${action}`, { reason })
  ElMessage.success('操作成功')
  await refreshAll()
}

const recVisible = ref(false)
const recMode = ref<'assign' | 'reassign'>('assign')
function openRecommend(mode: 'assign' | 'reassign') {
  recMode.value = mode
  recVisible.value = true
}
async function onAssignDone() {
  await refreshAll()
}

const quoteVisible = ref(false)
function openQuote() {
  quoteVisible.value = true
}
async function onQuoteSaved() {
  await refreshAll()
}

const quoteDetailVisible = ref(false)
const quoteDetail = reactive<Record<string, any>>({})
async function showQuote(row: any) {
  try {
    const data = await http.get(`/api/finance/quotes/${row.id}`)
    Object.keys(quoteDetail).forEach((k) => delete quoteDetail[k])
    Object.assign(quoteDetail, data || {})
    quoteDetailVisible.value = true
  } catch {
    // ignore
  }
}
async function quoteAction(row: any, action: string, confirmText: string) {
  try {
    await ElMessageBox.confirm(confirmText, '报价操作', { type: 'info' })
  } catch {
    return
  }
  await http.post(`/api/finance/quotes/${row.id}/${action}`)
  ElMessage.success('操作成功')
  await refreshAll()
}
async function rejectQuote(row: any) {
  const reason = await askReason('客户拒绝报价', '拒绝原因')
  if (!reason) return
  await http.post(`/api/finance/quotes/${row.id}/reject`, { reason })
  ElMessage.success('已记录客户拒绝')
  await refreshAll()
}

// ---------- 收款 ----------
const payVisible = ref(false)
const paying = ref(false)
const finInfo = reactive<Record<string, any>>({})
const payForm = reactive({ amount: 0, method: 'CASH', remark: '', idempotencyKey: '' })
async function openPay() {
  const data = await http.get(`/api/finance/orders/${detail.order.id}`)
  Object.keys(finInfo).forEach((k) => delete finInfo[k])
  Object.assign(finInfo, data || {})
  payForm.amount = Number(finInfo.outstanding || 0) > 0 ? Number(finInfo.outstanding) : Number(finInfo.payable || 0)
  payForm.method = 'CASH'
  payForm.remark = ''
  payForm.idempotencyKey = genKey('pay')
  payVisible.value = true
}
async function submitPay() {
  if (!payForm.amount || payForm.amount <= 0) {
    ElMessage.warning('请输入收款金额')
    return
  }
  paying.value = true
  try {
    await http.post('/api/finance/payments', {
      orderId: detail.order.id,
      quoteId: finInfo.quote?.id ?? null,
      amount: payForm.amount,
      method: payForm.method,
      idempotencyKey: payForm.idempotencyKey,
      remark: payForm.remark || null
    })
    ElMessage.success('收款登记成功')
    payVisible.value = false
    await refreshAll()
  } finally {
    paying.value = false
  }
}

// ---------- 退款 ----------
const refundVisible = ref(false)
const refunding = ref(false)
const refundForm = reactive({ paymentId: null as number | null, paymentNo: '', paidAmount: 0, maxAmount: 0, amount: 0, reason: '', idempotencyKey: '' })
function openRefund(payment: any) {
  refundForm.paymentId = payment.id
  refundForm.paymentNo = payment.paymentNo
  refundForm.paidAmount = Number(payment.amount || 0)
  refundForm.maxAmount = Math.max(refundForm.paidAmount - Number(detail.refundedAmount || 0), 0.01)
  refundForm.amount = Math.min(refundForm.paidAmount, refundForm.maxAmount)
  refundForm.reason = ''
  refundForm.idempotencyKey = genKey('refund')
  refundVisible.value = true
}
async function submitRefund() {
  if (!refundForm.amount || refundForm.amount <= 0) {
    ElMessage.warning('请输入退款金额')
    return
  }
  if (!refundForm.reason.trim()) {
    ElMessage.warning('请填写退款原因')
    return
  }
  refunding.value = true
  try {
    await http.post('/api/finance/refunds', {
      paymentId: refundForm.paymentId,
      amount: refundForm.amount,
      reason: refundForm.reason.trim(),
      idempotencyKey: refundForm.idempotencyKey
    })
    ElMessage.success('退款登记成功')
    refundVisible.value = false
    await refreshAll()
  } finally {
    refunding.value = false
  }
}

function goService() {
  router.push({ path: '/service', query: { orderId: detail.order.id } })
}

onMounted(async () => {
  customers.value = await loadCustomerOptions()
  await load()
  const id = Number(route.query.id)
  if (id) {
    try {
      await openDetail({ id })
    } catch {
      // ignore
    }
  }
})
</script>

<style scoped>
.detail-head {
  background: #f8fafc;
  border-radius: 12px;
  padding: 14px 16px;
  margin-bottom: 14px;
}
.head-main {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 10px;
}
.order-no {
  font-size: 17px;
  font-weight: 700;
  font-family: 'SFMono-Regular', Consolas, monospace;
}
.head-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.head-actions .el-button + .el-button {
  margin-left: 0;
}
.log-title {
  font-size: 13.5px;
}
.log-reason {
  font-size: 12.5px;
  color: #64748b;
  margin-top: 3px;
  white-space: pre-wrap;
  word-break: break-word;
}
.photo-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(120px, 1fr));
  gap: 10px;
}
.photo-item {
  text-align: center;
}
.sig-img {
  max-width: 100%;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  background: #fff;
}
.pay-summary {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
  background: #f8fafc;
  border-radius: 10px;
  padding: 12px;
  margin-bottom: 14px;
  text-align: center;
}
.pay-summary b {
  display: block;
  margin-top: 4px;
  font-size: 15px;
}
</style>
