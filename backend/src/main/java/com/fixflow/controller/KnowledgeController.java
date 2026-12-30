package com.fixflow.controller;

import com.fixflow.annotation.OperationLog;
import com.fixflow.common.PageResult;
import com.fixflow.common.Result;
import com.fixflow.dto.ArticleDTO;
import com.fixflow.dto.FaultCaseDTO;
import com.fixflow.entity.KnwArticle;
import com.fixflow.entity.KnwFaultCase;
import com.fixflow.service.KnowledgeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/knowledge")
@RequiredArgsConstructor
public class KnowledgeController {
    private final KnowledgeService knowledgeService;

    @PreAuthorize("hasAnyAuthority('knw:article:list','knw:ai:use')")
    @GetMapping("/articles")
    public Result<PageResult<KnwArticle>> articles(@RequestParam(defaultValue = "1") long current,
                                                   @RequestParam(defaultValue = "10") long size,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) String category,
                                                   @RequestParam(required = false) String deviceType) {
        return Result.ok(knowledgeService.articles(current, size, keyword, category, deviceType));
    }

    @PreAuthorize("hasAnyAuthority('knw:article:list','knw:ai:use')")
    @GetMapping("/articles/{id}")
    public Result<KnwArticle> articleDetail(@PathVariable Long id) {
        return Result.ok(knowledgeService.articleDetail(id));
    }

    @PreAuthorize("hasAuthority('knw:article:manage')")
    @OperationLog(module = "AI 知识库", action = "新增知识条目")
    @PostMapping("/articles")
    public Result<Map<String, Object>> createArticle(@Valid @RequestBody ArticleDTO dto) {
        return Result.ok(Map.of("id", knowledgeService.createArticle(dto)));
    }

    @PreAuthorize("hasAuthority('knw:article:manage')")
    @OperationLog(module = "AI 知识库", action = "编辑知识条目")
    @PutMapping("/articles/{id}")
    public Result<Void> updateArticle(@PathVariable Long id, @Valid @RequestBody ArticleDTO dto) {
        knowledgeService.updateArticle(id, dto);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('knw:article:manage')")
    @OperationLog(module = "AI 知识库", action = "删除知识条目")
    @DeleteMapping("/articles/{id}")
    public Result<Void> deleteArticle(@PathVariable Long id) {
        knowledgeService.deleteArticle(id);
        return Result.ok();
    }

    @PreAuthorize("hasAnyAuthority('knw:article:list','knw:ai:use')")
    @GetMapping("/cases")
    public Result<PageResult<KnwFaultCase>> cases(@RequestParam(defaultValue = "1") long current,
                                                  @RequestParam(defaultValue = "10") long size,
                                                  @RequestParam(required = false) String keyword) {
        return Result.ok(knowledgeService.cases(current, size, keyword));
    }

    @PreAuthorize("hasAnyAuthority('knw:article:manage','knw:ai:use')")
    @OperationLog(module = "AI 知识库", action = "新增故障案例")
    @PostMapping("/cases")
    public Result<Map<String, Object>> createCase(@Valid @RequestBody FaultCaseDTO dto) {
        return Result.ok(Map.of("id", knowledgeService.createCase(dto)));
    }
}
