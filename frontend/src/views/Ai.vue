<template>
  <div class="page">
    <PageHeader title="AI 维修中心" subtitle="故障诊断推荐、智能问答、派单建议、工单总结与维修知识库">
      <template #actions>
        <div class="ai-status">
          <span class="pill" :class="status.configured ? 'green' : 'orange'">
            <el-icon><MagicStick /></el-icon>
            {{ status.configured ? 'AI 已配置' : 'AI 未配置 · 本地知识库降级' }}
          </span>
          <span class="muted" v-if="status.provider">{{ status.provider }} / {{ status.model }}</span>
        </div>
      </template>
    </PageHeader>

    <el-alert v-if="status.disclaimer" type="info" :closable="false" show-icon :title="status.disclaimer" style="margin-bottom: 14px" />

    <div class="card">
      <el-tabs v-model="tab" @tab-change="onTabChange">
        <!-- 诊断推荐 -->
        <el-tab-pane label="故障诊断推荐" name="recommend">
          <el-form label-width="86px" class="ai-form">
            <div class="grid-2">
              <el-form-item label="设备类型">
                <el-select v-model="recForm.deviceType" clearable placeholder="选择设备/故障类型" style="width: 100%">
                  <el-option v-for="s in SERVICE_TYPE_OPTIONS" :key="s.value" :label="s.label" :value="s.value" />
                </el-select>
              </el-form-item>
              <el-form-item label="设备型号">
                <el-input v-model="recForm.deviceModel" placeholder="如：KFR-35GW 格力 1.5 匹" />
              </el-form-item>
            </div>
            <el-form-item label="故障描述" required>
              <el-input v-model="recForm.faultDesc" type="textarea" :rows="3" placeholder="请详细描述故障现象，如：空调开机后不制冷，外机风扇不转，有异响" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="recLoading" :disabled="!auth.hasPerm('knw:ai:use')" @click="doRecommend">
                <el-icon><MagicStick /></el-icon><span>生成诊断建议</span>
              </el-button>
              <span v-if="!auth.hasPerm('knw:ai:use')" class="muted" style="margin-left: 10px">当前账号无 AI 使用权限</span>
            </el-form-item>
          </el-form>

          <template v-if="recResult">
            <div class="result-head">
              <el-alert :type="recResult.fallback ? 'warning' : 'success'" :closable="false" show-icon>
                <template #title>
                  {{ recResult.fallback ? 'AI 服务未配置，已使用本地知识库生成降级建议' : 'AI 已生成建议' }}
                  · 来源 {{ recResult.provider }} / {{ recResult.model }} · 耗时 {{ recResult.durationMs }}ms
                </template>
              </el-alert>
            </div>
            <div class="ai-grid">
              <div class="ai-card" v-if="recStructured.likelyCauses?.length">
                <h4><el-icon><Warning /></el-icon>可能原因</h4>
                <ol>
                  <li v-for="(c, i) in recStructured.likelyCauses" :key="i">{{ c }}</li>
                </ol>
              </div>
              <div class="ai-card" v-if="recStructured.checkSteps?.length">
                <h4><el-icon><List /></el-icon>排查步骤</h4>
                <ol>
                  <li v-for="(c, i) in recStructured.checkSteps" :key="i">{{ c }}</li>
                </ol>
              </div>
              <div class="ai-card wide" v-if="recStructured.repairSolution">
                <h4><el-icon><Tools /></el-icon>维修方案</h4>
                <div class="ai-text">{{ recStructured.repairSolution }}</div>
              </div>
              <div class="ai-card" v-if="recStructured.recommendedParts?.length">
                <h4><el-icon><Box /></el-icon>建议配件</h4>
                <div class="tag-list">
                  <span v-for="(p, i) in recStructured.recommendedParts" :key="i" class="pill">{{ p }}</span>
                </div>
              </div>
              <div class="ai-card" v-if="recStructured.tools?.length">
                <h4><el-icon><Setting /></el-icon>所需工具</h4>
                <div class="tag-list">
                  <span v-for="(p, i) in recStructured.tools" :key="i" class="pill purple">{{ p }}</span>
                </div>
              </div>
              <div class="ai-card" v-if="recStructured.riskTips?.length">
                <h4><el-icon><WarningFilled /></el-icon>风险提示</h4>
                <ul>
                  <li v-for="(c, i) in recStructured.riskTips" :key="i">{{ c }}</li>
                </ul>
              </div>
              <div class="ai-card" v-if="recStructured.estimatedMinutes">
                <h4><el-icon><Clock /></el-icon>预计耗时</h4>
                <div class="ai-big">{{ recStructured.estimatedMinutes }} 分钟</div>
              </div>
              <div class="ai-card wide" v-if="recStructured.articles?.length || recStructured.cases?.length">
                <h4><el-icon><Collection /></el-icon>匹配的知识库内容</h4>
                <div v-if="recStructured.articles?.length" style="margin-bottom: 8px">
                  <div class="muted" style="margin-bottom: 4px">知识条目</div>
                  <div v-for="(a, i) in recStructured.articles" :key="i" class="ref-item">
                    <b>{{ a.title }}</b>
                    <span class="muted" v-if="a.category"> · {{ a.category }}</span>
                  </div>
                </div>
                <div v-if="recStructured.cases?.length">
                  <div class="muted" style="margin-bottom: 4px">历史故障案例</div>
                  <div v-for="(c, i) in recStructured.cases" :key="i" class="ref-item">
                    <b>{{ c.faultPhenomenon }}</b>
                    <div class="muted">{{ c.solution }}</div>
                  </div>
                </div>
              </div>
              <div class="ai-card wide" v-if="recResult.content">
                <h4><el-icon><Document /></el-icon>建议正文</h4>
                <div class="ai-text">{{ recResult.content }}</div>
              </div>
            </div>
            <div class="muted" style="margin-top: 10px">{{ recResult.disclaimer }}</div>
          </template>
        </el-tab-pane>

        <!-- 智能问答 -->
        <el-tab-pane label="智能问答" name="qa">
          <div class="qa-box">
            <el-input v-model="qaQuestion" type="textarea" :rows="3" placeholder="输入维修相关的问题，如：空调外机不启动怎么排查？" @keyup.ctrl.enter="doQa" />
            <div class="qa-bar">
              <span class="muted">Ctrl + Enter 快速提问，回答仅供维修参考</span>
              <el-button type="primary" :loading="qaLoading" :disabled="!auth.hasPerm('knw:ai:use')" @click="doQa">
                <el-icon><Promotion /></el-icon><span>提问</span>
              </el-button>
            </div>
          </div>
          <div v-if="qaHistory.length" class="qa-history">
            <div v-for="(item, idx) in qaHistory" :key="idx" class="qa-item">
              <div class="qa-q">
                <span class="avatar-circle" style="width: 28px; height: 28px; font-size: 12px">问</span>
                <div>{{ item.question }}</div>
              </div>
              <div class="qa-a">
                <span class="avatar-circle" style="width: 28px; height: 28px; font-size: 12px; background: linear-gradient(135deg, #a78bfa, #7c3aed)">答</span>
                <div style="flex: 1">
                  <div class="qa-meta">
                    <span class="pill" :class="item.result.fallback ? 'orange' : 'green'">{{ item.result.fallback ? '本地知识库降级' : 'AI 回答' }}</span>
                    <span class="muted">{{ item.result.provider }} / {{ item.result.model }} · {{ item.result.durationMs }}ms</span>
                  </div>
                  <div class="qa-content">{{ item.result.content }}</div>
                  <div class="muted" style="margin-top: 6px">{{ item.result.disclaimer }}</div>
                </div>
              </div>
            </div>
          </div>
          <div v-else class="empty-box" style="padding: 50px 0">输入问题开始智能问答</div>
        </el-tab-pane>

        <!-- 工单 AI 分析 -->
        <el-tab-pane label="工单分析" name="order">
          <div class="filter-bar">
            <el-select v-model="orderId" filterable placeholder="选择工单" style="width: 380px">
              <el-option v-for="o in orders" :key="o.id" :label="`${o.orderNo} ${o.customerName || ''} [${ORDER_STATUS_MAP[o.status]?.label || o.status}]`" :value="o.id" />
            </el-select>
            <el-button :loading="dispatchLoading" :disabled="!orderId || !auth.hasPerm('knw:ai:use') && !auth.hasPerm('dsp:dispatch:view')" @click="doDispatch">
              <el-icon><Guide /></el-icon><span>派单建议</span>
            </el-button>
            <el-button type="primary" :loading="summaryLoading" :disabled="!orderId || !auth.hasPerm('knw:ai:use')" @click="doSummary">
              <el-icon><Document /></el-icon><span>生成工单总结</span>
            </el-button>
          </div>

          <template v-if="dispatchResult">
            <div class="section-title">AI 派单建议</div>
            <el-alert :type="dispatchResult.fallback ? 'warning' : 'success'" :closable="false" show-icon style="margin-bottom: 10px">
              <template #title>{{ dispatchResult.fallback ? '本地规则降级' : 'AI 生成' }} · {{ dispatchResult.provider }} / {{ dispatchResult.model }} · {{ dispatchResult.durationMs }}ms</template>
            </el-alert>
            <div class="ai-text" style="margin-bottom: 10px">{{ dispatchResult.content }}</div>
            <el-table v-if="dispatchResult.structured?.candidates?.length" :data="dispatchResult.structured.candidates" size="small" border>
              <el-table-column type="index" label="#" width="50" />
              <el-table-column prop="technicianName" label="技师" width="110" />
              <el-table-column prop="score" label="得分" width="80" />
              <el-table-column prop="suggestion" label="建议说明" min-width="220" show-overflow-tooltip />
            </el-table>
            <div class="muted" style="margin-top: 8px">{{ dispatchResult.disclaimer }}</div>
          </template>

          <template v-if="summaryResult">
            <div class="section-title">AI 工单总结</div>
            <el-alert :type="summaryResult.fallback ? 'warning' : 'success'" :closable="false" show-icon style="margin-bottom: 10px">
              <template #title>{{ summaryResult.fallback ? '本地规则降级' : 'AI 生成' }} · {{ summaryResult.provider }} / {{ summaryResult.model }} · {{ summaryResult.durationMs }}ms</template>
            </el-alert>
            <div v-if="summaryResult.structured" class="info-grid summary-grid">
              <div class="info-item"><span class="info-label">工单号</span><span class="mono">{{ summaryResult.structured.orderNo }}</span></div>
              <div class="info-item"><span class="info-label">客户</span><span>{{ summaryResult.structured.customerName || '-' }}</span></div>
              <div class="info-item"><span class="info-label">设备</span><span>{{ summaryResult.structured.deviceName || '-' }} {{ summaryResult.structured.deviceModel || '' }}</span></div>
              <div class="info-item"><span class="info-label">故障现象</span><span>{{ summaryResult.structured.faultPhenomenon || '-' }}</span></div>
              <div class="info-item" style="grid-column: 1 / -1"><span class="info-label">故障诊断</span><span>{{ summaryResult.structured.diagnosis || '-' }}</span></div>
              <div class="info-item" style="grid-column: 1 / -1"><span class="info-label">维修过程</span><span style="white-space: pre-wrap">{{ summaryResult.structured.repairSteps || '-' }}</span></div>
              <div class="info-item" style="grid-column: 1 / -1"><span class="info-label">维修结果</span><span>{{ summaryResult.structured.result || '-' }}</span></div>
              <div class="info-item" style="grid-column: 1 / -1" v-if="summaryResult.structured.partsUsed?.length">
                <span class="info-label">使用配件</span>
                <span>
                  <span v-for="(p, i) in summaryResult.structured.partsUsed" :key="i" class="pill" style="margin-right: 6px">{{ p }}</span>
                </span>
              </div>
              <div class="info-item" style="grid-column: 1 / -1" v-if="summaryResult.structured.feeItems?.length">
                <span class="info-label">费用明细</span>
                <span>
                  <span v-for="(f, i) in summaryResult.structured.feeItems" :key="i" style="margin-right: 12px">{{ f.name }} <b>{{ formatMoney(f.amount) }}</b></span>
                  <span>合计 <b class="money">{{ formatMoney(summaryResult.structured.feeTotal) }}</b></span>
                </span>
              </div>
            </div>
            <div class="ai-text" style="margin-top: 10px">{{ summaryResult.content }}</div>
            <div class="muted" style="margin-top: 8px">{{ summaryResult.disclaimer }}</div>
          </template>

          <div v-if="!dispatchResult && !summaryResult" class="empty-box" style="padding: 50px 0">选择工单后可生成派单建议或工单维修总结</div>
        </el-tab-pane>

        <!-- 知识库 -->
        <el-tab-pane label="维修知识库" name="kb">
          <div class="filter-bar">
            <el-input v-model="kbQuery.keyword" placeholder="标题/故障现象/关键词" clearable @keyup.enter="kbSearch" />
            <el-select v-model="kbQuery.category" placeholder="分类" clearable @change="kbSearch" style="width: 140px">
              <el-option v-for="c in kbCategories" :key="c" :label="c" :value="c" />
            </el-select>
            <el-button type="primary" @click="kbSearch">查询</el-button>
            <el-button @click="kbReset">重置</el-button>
            <el-button v-if="auth.hasPerm('knw:article:manage')" type="primary" plain @click="openArticle()">新增知识条目</el-button>
          </div>
          <el-table v-loading="kbLoading" :data="kbRows" stripe empty-text="暂无知识条目">
            <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip>
              <template #default="{ row }">
                <button class="link-btn" @click="viewArticle(row)">{{ row.title }}</button>
              </template>
            </el-table-column>
            <el-table-column prop="category" label="分类" width="100" />
            <el-table-column label="设备类型" width="130">
              <template #default="{ row }">{{ FAULT_CASE_LABELS[row.deviceType] || row.deviceType || '-' }}</template>
            </el-table-column>
            <el-table-column prop="faultPhenomenon" label="故障现象" min-width="200" show-overflow-tooltip />
            <el-table-column prop="tags" label="标签" width="140" show-overflow-tooltip />
            <el-table-column label="状态" width="80">
              <template #default="{ row }">
                <span class="pill" :class="row.status === 1 ? 'green' : 'gray'">{{ row.status === 1 ? '启用' : '停用' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="160" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="viewArticle(row)">查看</el-button>
                <el-button v-if="auth.hasPerm('knw:article:manage')" link type="primary" @click="openArticle(row)">编辑</el-button>
                <el-button v-if="auth.hasPerm('knw:article:manage')" link type="danger" @click="removeArticle(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pagination-bar">
            <el-pagination
              v-model:current-page="kbQuery.current"
              v-model:page-size="kbQuery.size"
              :total="kbTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              @current-change="kbLoad"
              @size-change="kbOnSizeChange"
            />
          </div>
        </el-tab-pane>

        <!-- 故障案例 -->
        <el-tab-pane label="故障案例" name="cases">
          <div class="filter-bar">
            <el-input v-model="caseQuery.keyword" placeholder="故障现象/诊断/方案" clearable @keyup.enter="caseSearch" />
            <el-button type="primary" @click="caseSearch">查询</el-button>
            <el-button v-if="auth.hasPerm('knw:article:manage') || auth.hasPerm('knw:ai:use')" type="primary" plain @click="openCase">新增故障案例</el-button>
          </div>
          <el-table v-loading="caseLoading" :data="caseRows" stripe empty-text="暂无故障案例">
            <el-table-column prop="faultPhenomenon" label="故障现象" min-width="180" show-overflow-tooltip />
            <el-table-column label="设备" width="160">
              <template #default="{ row }">{{ FAULT_CASE_LABELS[row.deviceType] || row.deviceType || '-' }} {{ row.brand || '' }} {{ row.model || '' }}</template>
            </el-table-column>
            <el-table-column prop="diagnosis" label="诊断" min-width="150" show-overflow-tooltip />
            <el-table-column prop="solution" label="解决方案" min-width="180" show-overflow-tooltip />
            <el-table-column prop="partsUsed" label="更换配件" width="130" show-overflow-tooltip />
            <el-table-column label="耗时" width="80">
              <template #default="{ row }">{{ row.repairMinutes ? row.repairMinutes + ' 分钟' : '-' }}</template>
            </el-table-column>
            <el-table-column label="记录时间" width="140">
              <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
            </el-table-column>
          </el-table>
          <div class="pagination-bar">
            <el-pagination
              v-model:current-page="caseQuery.current"
              v-model:page-size="caseQuery.size"
              :total="caseTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              @current-change="caseLoad"
              @size-change="caseOnSizeChange"
            />
          </div>
        </el-tab-pane>

        <!-- AI 记录 -->
        <el-tab-pane label="AI 调用记录" name="records">
          <div class="filter-bar">
            <el-select v-model="recordQuery.scene" placeholder="场景" clearable @change="recordSearch" style="width: 150px">
              <el-option v-for="(label, key) in sceneLabels" :key="key" :label="label" :value="key" />
            </el-select>
            <el-button type="primary" @click="recordSearch">查询</el-button>
            <el-button @click="recordReset">重置</el-button>
          </div>
          <el-table v-loading="recordLoading" :data="recordRows" stripe empty-text="暂无调用记录">
            <el-table-column label="场景" width="105">
              <template #default="{ row }">{{ sceneLabels[row.scene] || row.scene }}</template>
            </el-table-column>
            <el-table-column prop="requestSummary" label="请求摘要" min-width="200" show-overflow-tooltip />
            <el-table-column prop="responseSummary" label="响应摘要" min-width="220" show-overflow-tooltip />
            <el-table-column label="来源" width="170">
              <template #default="{ row }">
                {{ row.provider }} / {{ row.model }}
                <span v-if="row.fallbackUsed" class="pill orange" style="margin-left: 4px">降级</span>
              </template>
            </el-table-column>
            <el-table-column label="结果" width="80">
              <template #default="{ row }">
                <span class="pill" :class="row.success ? 'green' : 'red'">{{ row.success ? '成功' : '失败' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="耗时" width="80">
              <template #default="{ row }">{{ row.durationMs }}ms</template>
            </el-table-column>
            <el-table-column label="时间" width="140">
              <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
            </el-table-column>
          </el-table>
          <div class="pagination-bar">
            <el-pagination
              v-model:current-page="recordQuery.current"
              v-model:page-size="recordQuery.size"
              :total="recordTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              @current-change="recordLoad"
              @size-change="recordOnSizeChange"
            />
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <!-- 知识条目编辑 -->
    <el-dialog v-model="articleVisible" :title="articleForm.id ? '编辑知识条目' : '新增知识条目'" width="760px" top="5vh" destroy-on-close>
      <el-form label-width="96px">
        <div class="grid-2">
          <el-form-item label="标题" required>
            <el-input v-model="articleForm.title" placeholder="故障标题" />
          </el-form-item>
          <el-form-item label="分类">
            <el-input v-model="articleForm.category" placeholder="如：空调 / 电路 / 管道" />
          </el-form-item>
          <el-form-item label="设备类型">
            <el-select v-model="articleForm.deviceType" clearable placeholder="选择设备类型" style="width: 100%">
              <el-option v-for="(label, key) in FAULT_CASE_LABELS" :key="key" :label="label" :value="key" />
            </el-select>
          </el-form-item>
          <el-form-item label="适用型号">
            <el-input v-model="articleForm.applicableModels" placeholder="适用品牌/型号" />
          </el-form-item>
          <el-form-item label="标签">
            <el-input v-model="articleForm.tags" placeholder="多个标签用逗号分隔" />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="articleForm.status" style="width: 100%">
              <el-option label="启用" :value="1" />
              <el-option label="停用" :value="0" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="故障现象" required>
          <el-input v-model="articleForm.faultPhenomenon" type="textarea" :rows="2" placeholder="典型故障现象描述" />
        </el-form-item>
        <el-form-item label="常见原因">
          <el-input v-model="articleForm.commonCauses" type="textarea" :rows="2" placeholder="多个原因换行分隔" />
        </el-form-item>
        <el-form-item label="排查步骤">
          <el-input v-model="articleForm.checkSteps" type="textarea" :rows="3" placeholder="排查步骤，每行一步" />
        </el-form-item>
        <el-form-item label="维修方案">
          <el-input v-model="articleForm.repairSolution" type="textarea" :rows="3" placeholder="维修处理方案" />
        </el-form-item>
        <div class="grid-2">
          <el-form-item label="工具">
            <el-input v-model="articleForm.tools" placeholder="所需工具，逗号分隔" />
          </el-form-item>
          <el-form-item label="建议配件">
            <el-input v-model="articleForm.recommendedParts" placeholder="建议配件，逗号分隔" />
          </el-form-item>
        </div>
        <el-form-item label="风险提示">
          <el-input v-model="articleForm.riskTips" type="textarea" :rows="2" placeholder="安全与风险提示" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="articleVisible = false">取消</el-button>
        <el-button type="primary" :loading="articleSaving" @click="saveArticle">保存</el-button>
      </template>
    </el-dialog>

    <!-- 知识条目查看 -->
    <el-dialog v-model="articleViewVisible" :title="articleView.title || '知识条目'" width="720px" destroy-on-close>
      <div v-if="articleView.id">
        <div class="info-grid" style="margin-bottom: 12px">
          <div class="info-item"><span class="info-label">分类</span><span>{{ articleView.category || '-' }}</span></div>
          <div class="info-item"><span class="info-label">设备类型</span><span>{{ FAULT_CASE_LABELS[articleView.deviceType] || articleView.deviceType || '-' }}</span></div>
          <div class="info-item"><span class="info-label">适用型号</span><span>{{ articleView.applicableModels || '-' }}</span></div>
          <div class="info-item"><span class="info-label">标签</span><span>{{ articleView.tags || '-' }}</span></div>
        </div>
        <div class="kb-section"><h4>故障现象</h4><div class="ai-text">{{ articleView.faultPhenomenon || '-' }}</div></div>
        <div class="kb-section"><h4>常见原因</h4><div class="ai-text">{{ articleView.commonCauses || '-' }}</div></div>
        <div class="kb-section"><h4>排查步骤</h4><div class="ai-text">{{ articleView.checkSteps || '-' }}</div></div>
        <div class="kb-section"><h4>维修方案</h4><div class="ai-text">{{ articleView.repairSolution || '-' }}</div></div>
        <div class="kb-section"><h4>工具 / 配件</h4><div class="ai-text">工具：{{ articleView.tools || '-' }}；建议配件：{{ articleView.recommendedParts || '-' }}</div></div>
        <div class="kb-section"><h4>风险提示</h4><div class="ai-text">{{ articleView.riskTips || '-' }}</div></div>
      </div>
    </el-dialog>

    <!-- 故障案例新增 -->
    <el-dialog v-model="caseVisible" title="新增故障案例" width="680px" destroy-on-close>
      <el-form label-width="90px">
        <div class="grid-2">
          <el-form-item label="设备类型">
            <el-select v-model="caseForm.deviceType" clearable placeholder="选择类型" style="width: 100%">
              <el-option v-for="(label, key) in FAULT_CASE_LABELS" :key="key" :label="label" :value="key" />
            </el-select>
          </el-form-item>
          <el-form-item label="关联工单">
            <el-select v-model="caseForm.orderId" filterable clearable placeholder="选择工单（可选）" style="width: 100%">
              <el-option v-for="o in orders" :key="o.id" :label="`${o.orderNo} ${o.customerName || ''}`" :value="o.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="品牌">
            <el-input v-model="caseForm.brand" placeholder="品牌" />
          </el-form-item>
          <el-form-item label="型号">
            <el-input v-model="caseForm.model" placeholder="型号" />
          </el-form-item>
          <el-form-item label="维修耗时">
            <el-input-number v-model="caseForm.repairMinutes" :min="0" :precision="0" style="width: 100%" />
          </el-form-item>
          <el-form-item label="更换配件">
            <el-input v-model="caseForm.partsUsed" placeholder="更换的配件，逗号分隔" />
          </el-form-item>
        </div>
        <el-form-item label="故障现象" required>
          <el-input v-model="caseForm.faultPhenomenon" type="textarea" :rows="2" placeholder="故障现象" />
        </el-form-item>
        <el-form-item label="诊断过程">
          <el-input v-model="caseForm.diagnosis" type="textarea" :rows="2" placeholder="诊断过程与结论" />
        </el-form-item>
        <el-form-item label="解决方案">
          <el-input v-model="caseForm.solution" type="textarea" :rows="3" placeholder="解决方案" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="caseVisible = false">取消</el-button>
        <el-button type="primary" :loading="caseSaving" @click="saveCase">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import { http } from '@/api/request'
import { usePaged } from '@/composables/usePaged'
import { useAuthStore } from '@/stores/auth'
import { loadActiveOrders } from '@/api/common'
import { formatDateTime, formatMoney } from '@/utils/format'
import { FAULT_CASE_LABELS, ORDER_STATUS_MAP, SERVICE_TYPE_OPTIONS } from '@/utils/constants'

const auth = useAuthStore()
const tab = ref('recommend')

const status = reactive<Record<string, any>>({})
async function loadStatus() {
  try {
    const s = await http.get('/api/ai/status')
    Object.keys(status).forEach((k) => delete status[k])
    Object.assign(status, s || {})
  } catch {
    // ignore
  }
}

// ---------- 诊断推荐 ----------
const recForm = reactive({ deviceType: '', deviceModel: '', faultDesc: '' })
const recLoading = ref(false)
const recResult = ref<any>(null)
const recStructured = computed(() => recResult.value?.structured || {})
async function doRecommend() {
  if (!recForm.faultDesc.trim()) {
    ElMessage.warning('请填写故障描述')
    return
  }
  recLoading.value = true
  try {
    recResult.value = await http.post('/api/ai/recommend', {
      deviceType: recForm.deviceType || '',
      deviceModel: recForm.deviceModel || '',
      faultCategory: recForm.deviceType || '',
      faultDesc: recForm.faultDesc.trim()
    })
  } finally {
    recLoading.value = false
  }
}

// ---------- 问答 ----------
const qaQuestion = ref('')
const qaLoading = ref(false)
const qaHistory = ref<any[]>([])
async function doQa() {
  const q = qaQuestion.value.trim()
  if (!q) {
    ElMessage.warning('请输入问题')
    return
  }
  qaLoading.value = true
  try {
    const result = await http.post('/api/ai/qa', { question: q })
    qaHistory.value.unshift({ question: q, result })
    qaQuestion.value = ''
  } finally {
    qaLoading.value = false
  }
}

// ---------- 工单分析 ----------
const orders = ref<any[]>([])
const orderId = ref<number | null>(null)
const dispatchLoading = ref(false)
const dispatchResult = ref<any>(null)
const summaryLoading = ref(false)
const summaryResult = ref<any>(null)
async function loadOrders() {
  orders.value = await loadActiveOrders()
}
async function doDispatch() {
  if (!orderId.value) return
  dispatchLoading.value = true
  try {
    dispatchResult.value = await http.get(`/api/ai/dispatch/${orderId.value}`)
  } finally {
    dispatchLoading.value = false
  }
}
async function doSummary() {
  if (!orderId.value) return
  summaryLoading.value = true
  try {
    summaryResult.value = await http.post(`/api/ai/summary/${orderId.value}`)
  } finally {
    summaryLoading.value = false
  }
}

// ---------- 知识库 ----------
const kbCategories = ['空调', '电路', '给排水', 'IT 设备', '机电', '其他']
const {
  query: kbQuery,
  rows: kbRows,
  total: kbTotal,
  loading: kbLoading,
  load: kbLoad,
  search: kbSearch,
  reset: kbReset,
  onSizeChange: kbOnSizeChange
} = usePaged<any>((params) => http.get('/api/knowledge/articles', params))

const articleVisible = ref(false)
const articleSaving = ref(false)
const emptyArticle = () => ({
  id: null as number | null,
  title: '',
  category: '',
  deviceType: '',
  faultPhenomenon: '',
  commonCauses: '',
  checkSteps: '',
  repairSolution: '',
  tools: '',
  recommendedParts: '',
  riskTips: '',
  applicableModels: '',
  tags: '',
  status: 1
})
const articleForm = reactive(emptyArticle())
async function openArticle(row?: any) {
  Object.assign(articleForm, emptyArticle())
  if (row) {
    try {
      const data = await http.get(`/api/knowledge/articles/${row.id}`)
      Object.assign(articleForm, emptyArticle(), data || {})
    } catch {
      return
    }
  }
  articleVisible.value = true
}
async function saveArticle() {
  if (!articleForm.title.trim() || !articleForm.faultPhenomenon.trim()) {
    ElMessage.warning('请填写标题和故障现象')
    return
  }
  articleSaving.value = true
  try {
    const payload: any = { ...articleForm }
    delete payload.id
    if (articleForm.id) {
      await http.put(`/api/knowledge/articles/${articleForm.id}`, payload)
      ElMessage.success('知识条目已更新')
    } else {
      await http.post('/api/knowledge/articles', payload)
      ElMessage.success('知识条目已新增')
    }
    articleVisible.value = false
    kbLoad()
  } finally {
    articleSaving.value = false
  }
}
async function removeArticle(row: any) {
  try {
    await ElMessageBox.confirm(`确定删除知识条目「${row.title}」吗？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  await http.delete(`/api/knowledge/articles/${row.id}`)
  ElMessage.success('已删除')
  kbLoad()
}
const articleViewVisible = ref(false)
const articleView = reactive<Record<string, any>>({})
async function viewArticle(row: any) {
  try {
    const data = await http.get(`/api/knowledge/articles/${row.id}`)
    Object.keys(articleView).forEach((k) => delete articleView[k])
    Object.assign(articleView, data || {})
    articleViewVisible.value = true
  } catch {
    // ignore
  }
}

// ---------- 故障案例 ----------
const {
  query: caseQuery,
  rows: caseRows,
  total: caseTotal,
  loading: caseLoading,
  load: caseLoad,
  search: caseSearch,
  onSizeChange: caseOnSizeChange
} = usePaged<any>((params) => http.get('/api/knowledge/cases', params))
const caseVisible = ref(false)
const caseSaving = ref(false)
const caseForm = reactive({
  articleId: null as number | null,
  deviceType: '',
  brand: '',
  model: '',
  faultPhenomenon: '',
  diagnosis: '',
  solution: '',
  partsUsed: '',
  repairMinutes: 0,
  orderId: null as number | null
})
async function openCase() {
  Object.assign(caseForm, {
    articleId: null,
    deviceType: '',
    brand: '',
    model: '',
    faultPhenomenon: '',
    diagnosis: '',
    solution: '',
    partsUsed: '',
    repairMinutes: 0,
    orderId: null
  })
  if (!orders.value.length) await loadOrders()
  caseVisible.value = true
}
async function saveCase() {
  if (!caseForm.faultPhenomenon.trim()) {
    ElMessage.warning('请填写故障现象')
    return
  }
  caseSaving.value = true
  try {
    await http.post('/api/knowledge/cases', { ...caseForm, repairMinutes: caseForm.repairMinutes || 0, orderId: caseForm.orderId || null })
    ElMessage.success('故障案例已保存')
    caseVisible.value = false
    caseLoad()
  } finally {
    caseSaving.value = false
  }
}

// ---------- AI 记录 ----------
const sceneLabels: Record<string, string> = {
  RECOMMEND: '诊断推荐',
  QA: '智能问答',
  DISPATCH: '派单建议',
  SUMMARY: '工单总结'
}
const {
  query: recordQuery,
  rows: recordRows,
  total: recordTotal,
  loading: recordLoading,
  load: recordLoad,
  search: recordSearch,
  reset: recordReset,
  onSizeChange: recordOnSizeChange
} = usePaged<any>((params) => http.get('/api/ai/records', params))

function onTabChange(name: string | number) {
  if (name === 'order' && !orders.value.length) loadOrders()
  else if (name === 'kb') kbLoad()
  else if (name === 'cases') caseLoad()
  else if (name === 'records') recordLoad()
}

onMounted(() => {
  loadStatus()
  kbLoad()
})
</script>

<style scoped>
.ai-status {
  display: flex;
  align-items: center;
  gap: 8px;
}
.ai-form {
  max-width: 760px;
}
.result-head {
  margin: 12px 0;
}
.ai-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}
.ai-card {
  background: #f8fafc;
  border-radius: 12px;
  padding: 14px 16px;
  border: 1px solid #eef2f7;
}
.ai-card.wide {
  grid-column: 1 / -1;
}
.ai-card h4 {
  margin: 0 0 8px;
  font-size: 14px;
  display: flex;
  align-items: center;
  gap: 6px;
}
.ai-card ol,
.ai-card ul {
  margin: 0;
  padding-left: 20px;
  line-height: 1.85;
  font-size: 13.5px;
}
.ai-text {
  white-space: pre-wrap;
  line-height: 1.8;
  font-size: 13.5px;
}
.tag-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.ai-big {
  font-size: 22px;
  font-weight: 700;
  color: #2563eb;
}
.ref-item {
  font-size: 13px;
  line-height: 1.7;
  padding: 6px 0;
  border-bottom: 1px dashed #e2e8f0;
}
.qa-box {
  background: #f8fafc;
  border-radius: 12px;
  padding: 14px;
  margin-bottom: 16px;
}
.qa-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 10px;
  gap: 10px;
  flex-wrap: wrap;
}
.qa-item {
  border: 1px solid #eef2f7;
  border-radius: 12px;
  padding: 14px;
  margin-bottom: 12px;
}
.qa-q {
  display: flex;
  gap: 10px;
  font-weight: 600;
  margin-bottom: 10px;
  align-items: flex-start;
}
.qa-a {
  display: flex;
  gap: 10px;
  align-items: flex-start;
}
.qa-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
  flex-wrap: wrap;
}
.qa-content {
  white-space: pre-wrap;
  line-height: 1.8;
  font-size: 13.5px;
}
.summary-grid {
  background: #f8fafc;
  border-radius: 12px;
  padding: 14px;
}
.kb-section {
  margin-bottom: 12px;
}
.kb-section h4 {
  margin: 0 0 6px;
  font-size: 14px;
}
@media (max-width: 992px) {
  .ai-grid {
    grid-template-columns: 1fr;
  }
}
</style>
