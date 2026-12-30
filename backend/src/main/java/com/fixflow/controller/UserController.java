package com.fixflow.controller;

import com.fixflow.annotation.OperationLog;
import com.fixflow.common.PageResult;
import com.fixflow.common.Result;
import com.fixflow.dto.UserDTO;
import com.fixflow.service.SysUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/system/users")
@RequiredArgsConstructor
public class UserController {
    private final SysUserService userService;

    @PreAuthorize("hasAuthority('sys:user:list')")
    @GetMapping
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long current,
                                                        @RequestParam(defaultValue = "10") long size,
                                                        @RequestParam(required = false) String keyword,
                                                        @RequestParam(required = false) Integer status,
                                                        @RequestParam(required = false) Long deptId) {
        return Result.ok(userService.page(current, size, keyword, status, deptId));
    }

    @PreAuthorize("hasAuthority('sys:user:list')")
    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(userService.detail(id));
    }

    @PreAuthorize("hasAuthority('sys:user:manage')")
    @OperationLog(module = "用户管理", action = "新增用户")
    @PostMapping
    public Result<Map<String, Object>> create(@Valid @RequestBody UserDTO dto) {
        return Result.ok(Map.of("id", userService.create(dto)));
    }

    @PreAuthorize("hasAuthority('sys:user:manage')")
    @OperationLog(module = "用户管理", action = "编辑用户")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody UserDTO dto) {
        userService.update(id, dto);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('sys:user:manage')")
    @OperationLog(module = "用户管理", action = "删除用户")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('sys:user:manage')")
    @OperationLog(module = "用户管理", action = "重置密码")
    @PostMapping("/{id}/reset-password")
    public Result<Void> resetPassword(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        String password = body == null ? null : body.get("password");
        userService.resetPassword(id, password == null ? "123456" : password);
        return Result.ok();
    }
}
