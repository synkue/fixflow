package com.fixflow.controller;

import com.fixflow.annotation.OperationLog;
import com.fixflow.common.Result;
import com.fixflow.dto.TenantUpdateDTO;
import com.fixflow.service.TenantService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@RestController
@RequestMapping("/api/tenant")
@RequiredArgsConstructor
public class TenantController {
    private final TenantService tenantService;

    @PreAuthorize("hasAuthority('sys:tenant:manage')")
    @GetMapping
    public Result<Map<String, Object>> current() {
        return Result.ok(tenantService.current());
    }

    @PreAuthorize("hasAuthority('sys:tenant:manage')")
    @OperationLog(module = "企业设置", action = "更新企业信息")
    @PutMapping
    public Result<Void> update(@Valid @RequestBody TenantUpdateDTO dto) {
        tenantService.updateSelf(dto);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('sys:tenant:manage')")
    @OperationLog(module = "企业设置", action = "导出企业数据")
    @GetMapping("/export")
    public void export(HttpServletResponse response) throws IOException {
        response.setContentType("application/zip");
        String fileName = "fixflow-tenant-data-" + DateTimeFormatter.ofPattern("yyyyMMdd").format(LocalDate.now()) + ".zip";
        response.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");
        tenantService.exportData(response.getOutputStream());
    }
}
