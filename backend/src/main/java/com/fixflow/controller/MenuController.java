package com.fixflow.controller;

import com.fixflow.annotation.OperationLog;
import com.fixflow.common.Result;
import com.fixflow.dto.MenuDTO;
import com.fixflow.service.SysMenuService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/system/menus")
@RequiredArgsConstructor
public class MenuController {
    private final SysMenuService menuService;

    @PreAuthorize("hasAuthority('sys:menu:list')")
    @GetMapping
    public Result<List<Map<String, Object>>> tree() {
        return Result.ok(menuService.tree());
    }

    @PreAuthorize("hasAuthority('sys:menu:manage')")
    @OperationLog(module = "菜单管理", action = "新增菜单")
    @PostMapping
    public Result<Map<String, Object>> create(@Valid @RequestBody MenuDTO dto) {
        return Result.ok(Map.of("id", menuService.create(dto)));
    }

    @PreAuthorize("hasAuthority('sys:menu:manage')")
    @OperationLog(module = "菜单管理", action = "编辑菜单")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody MenuDTO dto) {
        menuService.update(id, dto);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('sys:menu:manage')")
    @OperationLog(module = "菜单管理", action = "删除菜单")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        menuService.delete(id);
        return Result.ok();
    }
}
