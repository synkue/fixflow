package com.fixflow.controller;

import com.fixflow.common.PageResult;
import com.fixflow.common.Result;
import com.fixflow.entity.SysLoginLog;
import com.fixflow.entity.SysOperationLog;
import com.fixflow.service.SysLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/system/logs")
@RequiredArgsConstructor
public class LogController {
    private final SysLogService logService;

    @PreAuthorize("hasAuthority('sys:log:list')")
    @GetMapping("/login")
    public Result<PageResult<SysLoginLog>> loginLogs(@RequestParam(defaultValue = "1") long current,
                                                     @RequestParam(defaultValue = "10") long size,
                                                     @RequestParam(required = false) String username,
                                                     @RequestParam(required = false) Integer success) {
        return Result.ok(logService.loginLogs(current, size, username, success));
    }

    @PreAuthorize("hasAuthority('sys:log:list')")
    @GetMapping("/operation")
    public Result<PageResult<SysOperationLog>> operationLogs(@RequestParam(defaultValue = "1") long current,
                                                             @RequestParam(defaultValue = "10") long size,
                                                             @RequestParam(required = false) String keyword,
                                                             @RequestParam(required = false) String module) {
        return Result.ok(logService.operationLogs(current, size, keyword, module));
    }
}
