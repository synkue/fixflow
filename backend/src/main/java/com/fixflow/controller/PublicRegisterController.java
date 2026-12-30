package com.fixflow.controller;

import com.fixflow.common.Result;
import com.fixflow.dto.TenantCreateDTO;
import com.fixflow.service.PlatformService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 租户自主注册入口（提交后需平台审核通过方可登录）。
 */
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicRegisterController {
    private final PlatformService platformService;

    @PostMapping("/register")
    public Result<Map<String, Object>> register(@Valid @RequestBody TenantCreateDTO dto, HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        String ip = forwarded != null && !forwarded.isBlank() ? forwarded.split(",")[0].trim() : request.getRemoteAddr();
        return Result.ok(platformService.registerTenant(dto, ip));
    }
}
