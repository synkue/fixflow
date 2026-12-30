package com.fixflow.service;

import com.fixflow.common.PageResult;
import com.fixflow.dto.ArticleDTO;
import com.fixflow.dto.FaultCaseDTO;
import com.fixflow.entity.KnwArticle;
import com.fixflow.entity.KnwFaultCase;

public interface KnowledgeService {
    PageResult<KnwArticle> articles(long current, long size, String keyword, String category, String deviceType);

    KnwArticle articleDetail(Long id);

    Long createArticle(ArticleDTO dto);

    void updateArticle(Long id, ArticleDTO dto);

    void deleteArticle(Long id);

    PageResult<KnwFaultCase> cases(long current, long size, String keyword);

    Long createCase(FaultCaseDTO dto);
}
