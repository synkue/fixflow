package com.fixflow.controller;

import com.fixflow.annotation.OperationLog;
import com.fixflow.common.Result;
import com.fixflow.dto.RoleDTO;
import com.fixflow.service.SysRoleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/system/roles")
@RequiredArgsConstructor
public class RoleController {
    private final SysRoleService roleService;

    @PreAuthorize("hasAuthority('sys:role:list')")
    @GetMapping
    public Result<List<Map<String, Object>>> list(@RequestParam(required = false) String keyword) {
        return Result.ok(roleService.list(keyword));
    }

    @PreAuthorize("hasAuthority('sys:role:list')")
    @GetMapping("/menu-tree")
    public Result<List<Map<String, Object>>> menuTree() {
        return Result.ok(roleService.menuTree());
    }

    @PreAuthorize("hasAuthority('sys:role:manage')")
    @OperationLog(module = "角色管理", action = "新增角色")
    @PostMapping
    public Result<Map<String, Object>> create(@Valid @RequestBody RoleDTO dto) {
        return Result.ok(Map.of("id", roleService.create(dto)));
    }

    @PreAuthorize("hasAuthority('sys:role:manage')")
    @OperationLog(module = "角色管理", action = "编辑角色")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody RoleDTO dto) {
        roleService.update(id, dto);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('sys:role:manage')")
    @OperationLog(module = "角色管理", action = "删除角色")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        roleService.delete(id);
        return Result.ok();
    }
}
