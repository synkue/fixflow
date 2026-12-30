package com.fixflow.controller;

import com.fixflow.annotation.OperationLog;
import com.fixflow.common.Result;
import com.fixflow.dto.DeptDTO;
import com.fixflow.service.SysDeptService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/system/depts")
@RequiredArgsConstructor
public class DeptController {
    private final SysDeptService deptService;

    @PreAuthorize("hasAuthority('sys:dept:list')")
    @GetMapping
    public Result<List<Map<String, Object>>> tree() {
        return Result.ok(deptService.tree());
    }

    @PreAuthorize("hasAuthority('sys:dept:manage')")
    @OperationLog(module = "部门管理", action = "新增部门")
    @PostMapping
    public Result<Map<String, Object>> create(@Valid @RequestBody DeptDTO dto) {
        return Result.ok(Map.of("id", deptService.create(dto)));
    }

    @PreAuthorize("hasAuthority('sys:dept:manage')")
    @OperationLog(module = "部门管理", action = "编辑部门")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody DeptDTO dto) {
        deptService.update(id, dto);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('sys:dept:manage')")
    @OperationLog(module = "部门管理", action = "删除部门")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        deptService.delete(id);
        return Result.ok();
    }
}
