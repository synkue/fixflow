package com.fixflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fixflow.common.BizException;
import com.fixflow.common.PageResult;
import com.fixflow.dto.ArticleDTO;
import com.fixflow.dto.FaultCaseDTO;
import com.fixflow.entity.KnwArticle;
import com.fixflow.entity.KnwFaultCase;
import com.fixflow.mapper.KnwArticleMapper;
import com.fixflow.mapper.KnwFaultCaseMapper;
import com.fixflow.security.SecurityUtils;
import com.fixflow.service.KnowledgeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class KnowledgeServiceImpl implements KnowledgeService {
    private final KnwArticleMapper articleMapper;
    private final KnwFaultCaseMapper caseMapper;

    @Override
    public PageResult<KnwArticle> articles(long current, long size, String keyword, String category, String deviceType) {
        LambdaQueryWrapper<KnwArticle> wrapper = new LambdaQueryWrapper<KnwArticle>().orderByDesc(KnwArticle::getUpdatedAt);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(KnwArticle::getTitle, keyword).or().like(KnwArticle::getFaultPhenomenon, keyword)
                    .or().like(KnwArticle::getTags, keyword).or().like(KnwArticle::getApplicableModels, keyword));
        }
        if (category != null && !category.isBlank()) {
            wrapper.eq(KnwArticle::getCategory, category);
        }
        if (deviceType != null && !deviceType.isBlank()) {
            wrapper.eq(KnwArticle::getDeviceType, deviceType);
        }
        Page<KnwArticle> page = articleMapper.selectPage(new Page<>(current, Math.min(size, 100)), wrapper);
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public KnwArticle articleDetail(Long id) {
        KnwArticle article = articleMapper.selectById(id);
        if (article == null) {
            throw BizException.notFound("知识条目不存在");
        }
        return article;
    }

    @Override
    public Long createArticle(ArticleDTO dto) {
        KnwArticle article = new KnwArticle();
        apply(article, dto);
        article.setStatus(dto.status() == null ? 1 : dto.status());
        article.setCreatedBy(SecurityUtils.userId());
        articleMapper.insert(article);
        return article.getId();
    }

    private void apply(KnwArticle article, ArticleDTO dto) {
        article.setTitle(dto.title());
        article.setCategory(dto.category());
        article.setDeviceType(dto.deviceType());
        article.setFaultPhenomenon(dto.faultPhenomenon());
        article.setCommonCauses(dto.commonCauses());
        article.setCheckSteps(dto.checkSteps());
        article.setRepairSolution(dto.repairSolution());
        article.setTools(dto.tools());
        article.setRecommendedParts(dto.recommendedParts());
        article.setRiskTips(dto.riskTips());
        article.setApplicableModels(dto.applicableModels());
        article.setTags(dto.tags());
    }

    @Override
    public void updateArticle(Long id, ArticleDTO dto) {
        KnwArticle article = articleMapper.selectById(id);
        if (article == null) {
            throw BizException.notFound("知识条目不存在");
        }
        apply(article, dto);
        if (dto.status() != null) {
            article.setStatus(dto.status());
        }
        articleMapper.updateById(article);
    }

    @Override
    public void deleteArticle(Long id) {
        if (articleMapper.deleteById(id) == 0) {
            throw BizException.notFound("知识条目不存在");
        }
    }

    @Override
    public PageResult<KnwFaultCase> cases(long current, long size, String keyword) {
        LambdaQueryWrapper<KnwFaultCase> wrapper = new LambdaQueryWrapper<KnwFaultCase>().orderByDesc(KnwFaultCase::getCreatedAt);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(KnwFaultCase::getFaultPhenomenon, keyword).or().like(KnwFaultCase::getModel, keyword)
                    .or().like(KnwFaultCase::getDiagnosis, keyword).or().like(KnwFaultCase::getSolution, keyword));
        }
        Page<KnwFaultCase> page = caseMapper.selectPage(new Page<>(current, Math.min(size, 100)), wrapper);
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public Long createCase(FaultCaseDTO dto) {
        KnwFaultCase c = new KnwFaultCase();
        c.setArticleId(dto.articleId());
        c.setDeviceType(dto.deviceType());
        c.setBrand(dto.brand());
        c.setModel(dto.model());
        c.setFaultPhenomenon(dto.faultPhenomenon());
        c.setDiagnosis(dto.diagnosis());
        c.setSolution(dto.solution());
        c.setPartsUsed(dto.partsUsed());
        c.setRepairMinutes(dto.repairMinutes());
        c.setOrderId(dto.orderId());
        c.setTechnicianId(SecurityUtils.currentOrNull() == null ? null : SecurityUtils.userId());
        caseMapper.insert(c);
        return c.getId();
    }
}
