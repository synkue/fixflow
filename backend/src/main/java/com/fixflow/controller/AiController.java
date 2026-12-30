package com.fixflow.controller;

import com.fixflow.common.PageResult;
import com.fixflow.common.Result;
import com.fixflow.dto.AiQaDTO;
import com.fixflow.dto.AiRecommendDTO;
import com.fixflow.entity.KnwAiRecord;
import com.fixflow.service.AiService;
import com.fixflow.vo.AiResultVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {
    private final AiService aiService;

    @GetMapping("/status")
    public Result<Map<String, Object>> status() {
        return Result.ok(aiService.status());
    }

    @PreAuthorize("hasAuthority('knw:ai:use')")
    @PostMapping("/recommend")
    public Result<AiResultVO> recommend(@Valid @RequestBody AiRecommendDTO dto) {
        return Result.ok(aiService.recommend(dto));
    }

    @PreAuthorize("hasAuthority('knw:ai:use')")
    @PostMapping("/qa")
    public Result<AiResultVO> qa(@Valid @RequestBody AiQaDTO dto) {
        return Result.ok(aiService.qa(dto));
    }

    @PreAuthorize("hasAnyAuthority('knw:ai:use','dsp:dispatch:view')")
    @GetMapping("/dispatch/{orderId}")
    public Result<AiResultVO> dispatchAdvice(@PathVariable Long orderId) {
        return Result.ok(aiService.dispatchAdvice(orderId));
    }

    @PreAuthorize("hasAuthority('knw:ai:use')")
    @PostMapping("/summary/{orderId}")
    public Result<AiResultVO> summarize(@PathVariable Long orderId) {
        return Result.ok(aiService.summarize(orderId));
    }

    @PreAuthorize("hasAnyAuthority('knw:ai:use','knw:article:list')")
    @GetMapping("/records")
    public Result<PageResult<KnwAiRecord>> records(@RequestParam(defaultValue = "1") long current,
                                                   @RequestParam(defaultValue = "10") long size,
                                                   @RequestParam(required = false) String scene) {
        return Result.ok(aiService.records(current, size, scene));
    }
}
