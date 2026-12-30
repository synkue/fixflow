package com.fixflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fixflow.common.BizException;
import com.fixflow.common.PageResult;
import com.fixflow.dto.AiQaDTO;
import com.fixflow.dto.AiRecommendDTO;
import com.fixflow.entity.*;
import com.fixflow.integration.AiProvider;
import com.fixflow.mapper.*;
import com.fixflow.security.SecurityUtils;
import com.fixflow.service.AiService;
import com.fixflow.service.DispatchService;
import com.fixflow.service.FeatureService;
import com.fixflow.vo.AiResultVO;
import com.fixflow.vo.DispatchRecommendVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiServiceImpl implements AiService {
    private static final String SYSTEM_PROMPT = "你是企业维修知识库助手。必须基于提供的知识库内容给出维修建议，内容仅供参考，"
            + "涉及安全风险、资金、库存扣减与派单的操作必须由人工确认后执行。回答使用简体中文，分条列出。";

    private final AiProvider aiProvider;
    private final FeatureService featureService;
    private final KnwArticleMapper articleMapper;
    private final KnwFaultCaseMapper caseMapper;
    private final KnwAiRecordMapper aiRecordMapper;
    private final WkoOrderMapper orderMapper;
    private final CusCustomerMapper customerMapper;
    private final AstDeviceMapper deviceMapper;
    private final SrvRecordMapper srvRecordMapper;
    private final FinQuoteMapper quoteMapper;
    private final FinQuoteItemMapper quoteItemMapper;
    private final InvStockLogMapper stockLogMapper;
    private final InvMaterialMapper materialMapper;
    private final DispatchService dispatchService;

    @Override
    public Map<String, Object> status() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("configured", aiProvider.isConfigured());
        result.put("provider", aiProvider.isConfigured() ? aiProvider.providerName() : "none");
        result.put("model", aiProvider.isConfigured() ? aiProvider.model() : null);
        result.put("fallbackAvailable", true);
        result.put("fallbackProvider", "local-knowledge");
        result.put("aiFeatureEnabled", featureService.hasFeature("ai"));
        result.put("disclaimer", "AI 建议仅供参考，须人工确认后执行");
        return result;
    }

    private List<String> tokenize(String text) {
        if (text == null) {
            return List.of();
        }
        String lower = text.toLowerCase(Locale.ROOT);
        List<String> tokens = new ArrayList<>();
        for (String part : lower.split("[\\s,，。；;、/|!?！？()（）\\-]+")) {
            if (part.length() >= 2) {
                tokens.add(part);
                if (part.length() > 2) {
                    for (int i = 0; i + 2 <= part.length(); i++) {
                        tokens.add(part.substring(i, i + 2));
                    }
                }
            }
        }
        return tokens;
    }

    private int scoreText(String haystack, List<String> tokens) {
        if (haystack == null) {
            return 0;
        }
        String h = haystack.toLowerCase(Locale.ROOT);
        int score = 0;
        for (String t : tokens) {
            if (h.contains(t)) {
                score += t.length() >= 3 ? 3 : 1;
            }
        }
        return score;
    }

    private List<KnwArticle> retrieveArticles(String faultDesc, String deviceType, String category, String deviceModel) {
        List<KnwArticle> all = articleMapper.selectList(new LambdaQueryWrapper<KnwArticle>()
                .eq(KnwArticle::getStatus, 1).orderByDesc(KnwArticle::getUpdatedAt));
        List<String> tokens = new ArrayList<>();
        tokens.addAll(tokenize(faultDesc));
        tokens.addAll(tokenize(deviceType));
        tokens.addAll(tokenize(deviceModel));
        Map<KnwArticle, Integer> scores = new HashMap<>();
        for (KnwArticle a : all) {
            String haystack = String.join(" ", nullSafe(a.getTitle()), nullSafe(a.getCategory()), nullSafe(a.getDeviceType()),
                    nullSafe(a.getFaultPhenomenon()), nullSafe(a.getCommonCauses()), nullSafe(a.getCheckSteps()),
                    nullSafe(a.getRepairSolution()), nullSafe(a.getTags()), nullSafe(a.getApplicableModels()), nullSafe(a.getTools()));
            int score = scoreText(haystack, tokens);
            if (deviceType != null && !deviceType.isBlank() && haystack.contains(deviceType.trim())) {
                score += 6;
            }
            if (deviceModel != null && !deviceModel.isBlank() && haystack.toLowerCase(Locale.ROOT)
                    .contains(deviceModel.trim().toLowerCase(Locale.ROOT))) {
                score += 5;
            }
            if (category != null && !category.isBlank() && category.equals(a.getCategory())) {
                score += 5;
            }
            if (score > 0) {
                scores.put(a, score);
            }
        }
        List<KnwArticle> matched = new ArrayList<>(scores.keySet());
        matched.sort((x, y) -> scores.get(y) - scores.get(x));
        return matched.stream().limit(3).toList();
    }

    private String nullSafe(String s) {
        return s == null ? "" : s;
    }

    private List<KnwFaultCase> retrieveCases(String faultDesc, String deviceType, String deviceModel) {
        List<KnwFaultCase> all = caseMapper.selectList(new LambdaQueryWrapper<KnwFaultCase>()
                .orderByDesc(KnwFaultCase::getCreatedAt).last("limit 200"));
        List<String> tokens = new ArrayList<>();
        tokens.addAll(tokenize(faultDesc));
        tokens.addAll(tokenize(deviceType));
        tokens.addAll(tokenize(deviceModel));
        Map<KnwFaultCase, Integer> scores = new HashMap<>();
        for (KnwFaultCase c : all) {
            String haystack = String.join(" ", nullSafe(c.getDeviceType()), nullSafe(c.getBrand()), nullSafe(c.getModel()),
                    nullSafe(c.getFaultPhenomenon()), nullSafe(c.getDiagnosis()), nullSafe(c.getSolution()), nullSafe(c.getPartsUsed()));
            int score = scoreText(haystack, tokens);
            if (deviceType != null && !deviceType.isBlank() && haystack.contains(deviceType.trim())) {
                score += 4;
            }
            if (score > 0) {
                scores.put(c, score);
            }
        }
        List<KnwFaultCase> matched = new ArrayList<>(scores.keySet());
        matched.sort((x, y) -> scores.get(y) - scores.get(x));
        return matched.stream().limit(3).toList();
    }

    private List<String> splitLines(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        List<String> lines = new ArrayList<>();
        for (String line : text.split("\\r?\\n")) {
            String cleaned = line.trim();
            if (!cleaned.isEmpty()) {
                lines.add(cleaned);
            }
        }
        return lines;
    }

    private Map<String, Object> articleMap(KnwArticle a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("title", a.getTitle());
        m.put("category", a.getCategory());
        m.put("deviceType", a.getDeviceType());
        m.put("faultPhenomenon", a.getFaultPhenomenon());
        m.put("commonCauses", a.getCommonCauses());
        m.put("checkSteps", a.getCheckSteps());
        m.put("repairSolution", a.getRepairSolution());
        m.put("tools", a.getTools());
        m.put("recommendedParts", a.getRecommendedParts());
        m.put("riskTips", a.getRiskTips());
        m.put("applicableModels", a.getApplicableModels());
        return m;
    }

    private Map<String, Object> caseMap(KnwFaultCase c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("deviceType", c.getDeviceType());
        m.put("brand", c.getBrand());
        m.put("model", c.getModel());
        m.put("faultPhenomenon", c.getFaultPhenomenon());
        m.put("diagnosis", c.getDiagnosis());
        m.put("solution", c.getSolution());
        m.put("partsUsed", c.getPartsUsed());
        m.put("repairMinutes", c.getRepairMinutes());
        return m;
    }

    private String buildArticleContext(List<KnwArticle> articles) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < articles.size(); i++) {
            KnwArticle a = articles.get(i);
            sb.append("【知识条目 ").append(i + 1).append("】").append(a.getTitle()).append('\n');
            sb.append("故障现象：").append(nullSafe(a.getFaultPhenomenon())).append('\n');
            sb.append("常见原因：").append(nullSafe(a.getCommonCauses())).append('\n');
            sb.append("检查步骤：").append(nullSafe(a.getCheckSteps())).append('\n');
            sb.append("维修方案：").append(nullSafe(a.getRepairSolution())).append('\n');
            sb.append("推荐配件：").append(nullSafe(a.getRecommendedParts())).append('\n');
            sb.append("风险提示：").append(nullSafe(a.getRiskTips())).append("\n\n");
        }
        return sb.toString();
    }

    private void logAi(String scene, String provider, String model, String request, String response,
                       boolean success, long durationMs, boolean fallback) {
        KnwAiRecord record = new KnwAiRecord();
        record.setScene(scene);
        record.setProvider(provider);
        record.setModel(model);
        record.setRequestSummary(request != null && request.length() > 950 ? request.substring(0, 950) : request);
        record.setResponseSummary(response != null && response.length() > 950 ? response.substring(0, 950) : response);
        record.setSuccess(success ? 1 : 0);
        record.setDurationMs((int) durationMs);
        record.setFallbackUsed(fallback ? 1 : 0);
        record.setCreatedBy(SecurityUtils.currentOrNull() == null ? null : SecurityUtils.userId());
        aiRecordMapper.insert(record);
    }

    @Override
    public AiResultVO recommend(AiRecommendDTO dto) {
        featureService.requireFeature("ai", "AI 智能维修中心");
        long start = System.currentTimeMillis();
        List<KnwArticle> articles = retrieveArticles(dto.faultDesc(), dto.deviceType(), dto.faultCategory(), dto.deviceModel());
        List<KnwFaultCase> cases = retrieveCases(dto.faultDesc(), dto.deviceType(), dto.deviceModel());

        Map<String, Object> structured = new LinkedHashMap<>();
        structured.put("articles", articles.stream().map(this::articleMap).toList());
        structured.put("cases", cases.stream().map(this::caseMap).toList());
        if (!articles.isEmpty()) {
            KnwArticle top = articles.get(0);
            structured.put("likelyCauses", splitLines(top.getCommonCauses()));
            structured.put("checkSteps", splitLines(top.getCheckSteps()));
            structured.put("repairSolution", top.getRepairSolution());
            structured.put("recommendedParts", top.getRecommendedParts());
            structured.put("tools", top.getTools());
            structured.put("riskTips", top.getRiskTips());
        } else {
            structured.put("likelyCauses", List.of());
            structured.put("checkSteps", List.of());
            structured.put("repairSolution", "知识库暂无匹配条目，请人工根据现场情况判断。");
            structured.put("recommendedParts", "");
            structured.put("tools", "");
            structured.put("riskTips", "知识库暂无匹配条目的风险提示，请注意操作安全并人工确认方案。");
        }
        int minutes = 60;
        if (!cases.isEmpty()) {
            List<Integer> mins = cases.stream().map(KnwFaultCase::getRepairMinutes).filter(Objects::nonNull).toList();
            if (!mins.isEmpty()) {
                minutes = (int) Math.round(mins.stream().mapToInt(Integer::intValue).average().orElse(60));
            }
        }
        structured.put("estimatedMinutes", minutes);

        StringBuilder local = new StringBuilder();
        local.append("【本地知识库检索结果（非大模型生成）】\n");
        local.append("故障描述：").append(dto.faultDesc()).append('\n');
        if (!articles.isEmpty()) {
            KnwArticle top = articles.get(0);
            local.append("匹配条目：").append(top.getTitle()).append('\n');
            local.append("可能原因：\n").append(nullSafe(top.getCommonCauses())).append('\n');
            local.append("检查流程：\n").append(nullSafe(top.getCheckSteps())).append('\n');
            local.append("维修方案：\n").append(nullSafe(top.getRepairSolution())).append('\n');
            local.append("推荐配件：").append(nullSafe(top.getRecommendedParts())).append('\n');
            local.append("所需工具：").append(nullSafe(top.getTools())).append('\n');
            local.append("风险提示：").append(nullSafe(top.getRiskTips())).append('\n');
        } else {
            local.append("知识库中暂未检索到匹配条目。\n");
        }
        local.append("参考历史案例：").append(cases.size()).append(" 条；预计维修时间约 ").append(minutes).append(" 分钟。");

        boolean fallback = true;
        String content = local.toString();
        String logProvider = "local-knowledge";
        String logModel = null;
        boolean success = true;
        if (aiProvider.isConfigured()) {
            logProvider = aiProvider.providerName();
            logModel = aiProvider.model();
            String prompt = "设备类型：" + nullSafe(dto.deviceType()) + "\n设备型号：" + nullSafe(dto.deviceModel())
                    + "\n故障分类：" + nullSafe(dto.faultCategory()) + "\n故障描述：" + dto.faultDesc()
                    + "\n\n知识库检索内容如下：\n" + buildArticleContext(articles)
                    + "\n请给出：可能故障原因、检查流程、维修步骤、所需配件、预计维修时间与风险提醒。";
            try {
                content = aiProvider.chat(SYSTEM_PROMPT, prompt);
                fallback = false;
            } catch (Exception e) {
                log.warn("AI 推荐调用失败，已降级到本地知识库: {}", e.getMessage());
                success = false;
            }
        }
        long duration = System.currentTimeMillis() - start;
        logAi("RECOMMEND", logProvider, logModel, "fault=" + dto.faultDesc(), content, success, duration, fallback);

        AiResultVO vo = new AiResultVO();
        vo.setScene("RECOMMEND");
        vo.setProvider(fallback ? "local-knowledge" : logProvider);
        vo.setModel(fallback ? null : logModel);
        vo.setFallback(fallback);
        vo.setContent(content);
        vo.setStructured(structured);
        vo.setDurationMs(duration);
        return vo;
    }

    @Override
    public AiResultVO qa(AiQaDTO dto) {
        featureService.requireFeature("ai", "AI 智能维修中心");
        long start = System.currentTimeMillis();
        String question = dto.question();
        List<KnwArticle> articles = retrieveArticles(question, null, null, null);
        List<KnwFaultCase> cases = retrieveCases(question, null, null);

        StringBuilder local = new StringBuilder();
        local.append("【本地知识库问答（非大模型生成）】\n");
        if (!articles.isEmpty()) {
            for (int i = 0; i < articles.size(); i++) {
                KnwArticle a = articles.get(i);
                local.append(i + 1).append(". ").append(a.getTitle()).append('\n')
                        .append("   现象：").append(shorten(a.getFaultPhenomenon())).append('\n')
                        .append("   方案：").append(shorten(a.getRepairSolution())).append('\n')
                        .append("   风险：").append(shorten(a.getRiskTips())).append('\n');
            }
        } else {
            local.append("知识库中没有检索到与该问题相关的经验条目。\n");
        }
        local.append("匹配历史案例 ").append(cases.size()).append(" 条。");

        Map<String, Object> structured = new LinkedHashMap<>();
        structured.put("articles", articles.stream().map(this::articleMap).toList());
        structured.put("cases", cases.stream().map(this::caseMap).toList());

        boolean fallback = true;
        String content = local.toString();
        String logProvider = "local-knowledge";
        String logModel = null;
        boolean success = true;
        if (aiProvider.isConfigured()) {
            logProvider = aiProvider.providerName();
            logModel = aiProvider.model();
            String prompt = "维修人员提问：" + question + "\n\n知识库检索内容：\n" + buildArticleContext(articles)
                    + "\n请基于以上知识库内容用简体中文回答，并说明每条建议的依据来自哪些条目，同时提醒需人工确认。";
            try {
                content = aiProvider.chat(SYSTEM_PROMPT, prompt);
                fallback = false;
            } catch (Exception e) {
                log.warn("AI 问答调用失败，已降级到本地知识库: {}", e.getMessage());
                success = false;
            }
        }
        long duration = System.currentTimeMillis() - start;
        logAi("QA", logProvider, logModel, "question=" + question, content, success, duration, fallback);

        AiResultVO vo = new AiResultVO();
        vo.setScene("QA");
        vo.setProvider(fallback ? "local-knowledge" : logProvider);
        vo.setModel(fallback ? null : logModel);
        vo.setFallback(fallback);
        vo.setContent(content);
        vo.setStructured(structured);
        vo.setDurationMs(duration);
        return vo;
    }

    private String shorten(String s) {
        if (s == null) {
            return "";
        }
        String oneLine = s.replaceAll("\\s+", " ").trim();
        return oneLine.length() > 180 ? oneLine.substring(0, 180) + "…" : oneLine;
    }

    @Override
    public AiResultVO dispatchAdvice(Long orderId) {
        featureService.requireFeature("ai", "AI 智能维修中心");
        long start = System.currentTimeMillis();
        WkoOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw BizException.notFound("工单不存在");
        }
        List<DispatchRecommendVO> candidates = dispatchService.recommend(orderId);
        StringBuilder local = new StringBuilder();
        local.append("【智能派单建议（基于技能、区域、负载、可接单状态与历史评分综合评分，仅供参考）】\n");
        local.append("工单：").append(order.getOrderNo()).append("，故障分类：").append(nullSafe(order.getFaultCategory()))
                .append("，服务地址：").append(nullSafe(order.getServiceAddress())).append('\n');
        int idx = 1;
        for (DispatchRecommendVO c : candidates) {
            local.append(idx++).append(". ").append(c.getTechnicianName()).append("（").append(c.getScore()).append(" 分）：")
                    .append(c.getSuggestion()).append("；").append(String.join("；", c.getBreakdown())).append('\n');
        }
        if (candidates.isEmpty()) {
            local.append("暂无可用技师。\n");
        }
        local.append("提示：推荐结果不会自动派单，请由调度人员人工确认后执行派单操作。");

        Map<String, Object> structured = new LinkedHashMap<>();
        structured.put("orderNo", order.getOrderNo());
        structured.put("candidates", candidates);
        structured.put("autoExecuted", false);

        boolean fallback = true;
        String content = local.toString();
        String logProvider = "local-knowledge";
        String logModel = null;
        boolean success = true;
        if (aiProvider.isConfigured() && !candidates.isEmpty()) {
            logProvider = aiProvider.providerName();
            logModel = aiProvider.model();
            String prompt = "请用简体中文解释以下派单评分推荐理由（不要改变排序，不要自动派单）：\n" + local;
            try {
                content = aiProvider.chat(SYSTEM_PROMPT, prompt);
                fallback = false;
            } catch (Exception e) {
                log.warn("AI 派单建议调用失败，已降级: {}", e.getMessage());
                success = false;
            }
        }
        long duration = System.currentTimeMillis() - start;
        logAi("DISPATCH", logProvider, logModel, "orderId=" + orderId, content, success, duration, fallback);
        AiResultVO vo = new AiResultVO();
        vo.setScene("DISPATCH");
        vo.setProvider(fallback ? "local-knowledge" : logProvider);
        vo.setModel(fallback ? null : logModel);
        vo.setFallback(fallback);
        vo.setContent(content);
        vo.setStructured(structured);
        vo.setDurationMs(duration);
        return vo;
    }

    @Override
    public AiResultVO summarize(Long orderId) {
        featureService.requireFeature("ai", "AI 智能维修中心");
        long start = System.currentTimeMillis();
        WkoOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw BizException.notFound("工单不存在");
        }
        CusCustomer customer = order.getCustomerId() == null ? null : customerMapper.selectById(order.getCustomerId());
        AstDevice device = order.getDeviceId() == null ? null : deviceMapper.selectById(order.getDeviceId());
        SrvRecord record = srvRecordMapper.selectOne(new LambdaQueryWrapper<SrvRecord>()
                .eq(SrvRecord::getOrderId, orderId).last("limit 1"));
        List<InvStockLog> partLogs = stockLogMapper.selectList(new LambdaQueryWrapper<InvStockLog>()
                .eq(InvStockLog::getOrderId, orderId).eq(InvStockLog::getType, "OUT"));
        List<String> parts = new ArrayList<>();
        for (InvStockLog l : partLogs) {
            InvMaterial m = materialMapper.selectById(l.getMaterialId());
            parts.add((m == null ? "配件#" + l.getMaterialId() : m.getName()) + " × " + Math.abs(l.getQuantity()));
        }
        FinQuote quote = quoteMapper.selectOne(new LambdaQueryWrapper<FinQuote>()
                .eq(FinQuote::getOrderId, orderId).eq(FinQuote::getStatus, "CONFIRMED")
                .orderByDesc(FinQuote::getVersion).last("limit 1"));
        List<FinQuoteItem> feeItems = quote == null ? List.of() :
                quoteItemMapper.selectList(new LambdaQueryWrapper<FinQuoteItem>().eq(FinQuoteItem::getQuoteId, quote.getId()));
        SysUser technician = order.getTechnicianId() == null ? null : null;

        Map<String, Object> structured = new LinkedHashMap<>();
        structured.put("orderNo", order.getOrderNo());
        structured.put("customerName", customer == null ? null : customer.getName());
        structured.put("deviceName", device == null ? null : device.getName());
        structured.put("deviceModel", device == null ? null : device.getModel());
        structured.put("faultPhenomenon", order.getFaultDesc());
        structured.put("diagnosis", record == null ? null : record.getFaultDiagnosis());
        structured.put("repairSteps", record == null ? null : record.getRepairSteps());
        structured.put("result", record == null ? null : record.getResult());
        structured.put("partsUsed", parts);
        structured.put("feeTotal", quote == null ? BigDecimal.ZERO : quote.getTotalAmount());
        structured.put("feeItems", feeItems.stream().map(i -> Map.of("name", i.getName(), "amount", i.getAmount())).toList());

        StringBuilder local = new StringBuilder();
        local.append("【维修服务报告（本地整理）】\n");
        local.append("工单号：").append(order.getOrderNo()).append('\n');
        local.append("客户：").append(customer == null ? "-" : customer.getName())
                .append("；设备：").append(device == null ? "-" : device.getName()
                        + (device.getModel() == null ? "" : "（" + device.getModel() + "）")).append('\n');
        local.append("故障现象：").append(nullSafe(order.getFaultDesc())).append('\n');
        local.append("故障诊断：").append(record == null ? "（未填写）" : nullSafe(record.getFaultDiagnosis())).append('\n');
        local.append("维修过程：").append(record == null ? "（未填写）" : nullSafe(record.getRepairSteps())).append('\n');
        local.append("使用配件：").append(parts.isEmpty() ? "无" : String.join("、", parts)).append('\n');
        local.append("维修结果：").append(record == null ? "（未填写）" : nullSafe(record.getResult())).append('\n');
        if (quote != null) {
            local.append("费用合计：").append(quote.getTotalAmount()).append(" 元（");
            local.append(feeItems.stream().map(i -> i.getName() + " " + i.getAmount() + " 元").reduce((a, b) -> a + "，" + b).orElse("无明细"));
            local.append("）\n");
        }

        boolean fallback = true;
        String content = local.toString();
        String logProvider = "local-knowledge";
        String logModel = null;
        boolean success = true;
        if (aiProvider.isConfigured()) {
            logProvider = aiProvider.providerName();
            logModel = aiProvider.model();
            String prompt = "请将以下维修记录整理为规范、专业、条理清晰的维修服务报告（中文），包含故障现象、诊断结论、维修过程、更换配件、维修结果与后续注意事项：\n" + local;
            try {
                content = aiProvider.chat(SYSTEM_PROMPT, prompt);
                fallback = false;
            } catch (Exception e) {
                log.warn("AI 总结调用失败，已降级: {}", e.getMessage());
                success = false;
            }
        }
        long duration = System.currentTimeMillis() - start;
        logAi("SUMMARY", logProvider, logModel, "orderId=" + orderId, content, success, duration, fallback);
        AiResultVO vo = new AiResultVO();
        vo.setScene("SUMMARY");
        vo.setProvider(fallback ? "local-knowledge" : logProvider);
        vo.setModel(fallback ? null : logModel);
        vo.setFallback(fallback);
        vo.setContent(content);
        vo.setStructured(structured);
        vo.setDurationMs(duration);
        return vo;
    }

    @Override
    public PageResult<KnwAiRecord> records(long current, long size, String scene) {
        LambdaQueryWrapper<KnwAiRecord> wrapper = new LambdaQueryWrapper<KnwAiRecord>().orderByDesc(KnwAiRecord::getCreatedAt);
        if (scene != null && !scene.isBlank()) {
            wrapper.eq(KnwAiRecord::getScene, scene);
        }
        Page<KnwAiRecord> page = aiRecordMapper.selectPage(new Page<>(current, Math.min(size, 100)), wrapper);
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }
}
