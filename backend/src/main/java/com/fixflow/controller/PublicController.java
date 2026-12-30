package com.fixflow.controller;

import com.fixflow.common.Result;
import com.fixflow.dto.PublicQueryDTO;
import com.fixflow.dto.PublicRepairDTO;
import com.fixflow.service.PublicService;
import com.fixflow.vo.PublicProgressVO;
import com.fixflow.vo.PublicRepairVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 客户匿名在线报修入口（按租户编码隔离，需验证码与频率限制）。
 */
@RestController
@RequestMapping("/api/public/{tenantCode}")
@RequiredArgsConstructor
public class PublicController {
    private final PublicService publicService;

    @GetMapping("/info")
    public Result<Map<String, Object>> info(@PathVariable String tenantCode) {
        return Result.ok(publicService.tenantInfo(tenantCode));
    }

    @GetMapping("/captcha")
    public Result<Map<String, Object>> captcha(@PathVariable String tenantCode) {
        return Result.ok(publicService.captcha());
    }

    @PostMapping("/repair")
    public Result<PublicRepairVO> repair(@PathVariable String tenantCode, @Valid @RequestBody PublicRepairDTO dto,
                                         HttpServletRequest request) {
        return Result.ok(publicService.submitRepair(tenantCode, dto, clientIp(request)));
    }

    @PostMapping("/query")
    public Result<PublicProgressVO> query(@PathVariable String tenantCode, @Valid @RequestBody PublicQueryDTO dto) {
        return Result.ok(publicService.queryProgress(tenantCode, dto));
    }

    @GetMapping("/devices/{deviceNo}")
    public Result<Map<String, Object>> device(@PathVariable String tenantCode, @PathVariable String deviceNo) {
        return Result.ok(publicService.deviceInfo(tenantCode, deviceNo));
    }

    @PostMapping("/upload")
    public Result<Map<String, Object>> upload(@PathVariable String tenantCode, @RequestParam("file") MultipartFile file,
                                              HttpServletRequest request) {
        return Result.ok(publicService.uploadImage(tenantCode, clientIp(request), file));
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
