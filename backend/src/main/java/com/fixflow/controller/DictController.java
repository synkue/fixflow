package com.fixflow.controller;

import com.fixflow.annotation.OperationLog;
import com.fixflow.common.Result;
import com.fixflow.entity.SysDictData;
import com.fixflow.entity.SysDictType;
import com.fixflow.service.SysDictService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/system/dicts")
@RequiredArgsConstructor
public class DictController {
    private final SysDictService dictService;

    @PreAuthorize("hasAuthority('sys:dict:list')")
    @GetMapping("/types")
    public Result<List<Map<String, Object>>> types() {
        return Result.ok(dictService.listTypes());
    }

    @PreAuthorize("hasAuthority('sys:dict:list')")
    @GetMapping("/all")
    public Result<List<Map<String, Object>>> all() {
        return Result.ok(dictService.allData());
    }

    @GetMapping("/data/{dictType}")
    public Result<List<SysDictData>> data(@PathVariable String dictType) {
        return Result.ok(dictService.listData(dictType));
    }

    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @OperationLog(module = "字典管理", action = "新增字典类型")
    @PostMapping("/types")
    public Result<Map<String, Object>> createType(@RequestBody SysDictType type) {
        return Result.ok(Map.of("id", dictService.createType(type)));
    }

    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @OperationLog(module = "字典管理", action = "编辑字典类型")
    @PutMapping("/types/{id}")
    public Result<Void> updateType(@PathVariable Long id, @RequestBody SysDictType type) {
        dictService.updateType(id, type);
        return Result.ok();
    }

    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @OperationLog(module = "字典管理", action = "删除字典类型")
    @DeleteMapping("/types/{id}")
    public Result<Void> deleteType(@PathVariable Long id) {
        dictService.deleteType(id);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('sys:dict:manage') or hasRole('SUPER_ADMIN')")
    @OperationLog(module = "字典管理", action = "新增字典项")
    @PostMapping("/data")
    public Result<Map<String, Object>> createData(@RequestBody SysDictData data) {
        return Result.ok(Map.of("id", dictService.createData(data)));
    }

    @PreAuthorize("hasAuthority('sys:dict:manage') or hasRole('SUPER_ADMIN')")
    @OperationLog(module = "字典管理", action = "编辑字典项")
    @PutMapping("/data/{id}")
    public Result<Void> updateData(@PathVariable Long id, @RequestBody SysDictData data) {
        dictService.updateData(id, data);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('sys:dict:manage') or hasRole('SUPER_ADMIN')")
    @OperationLog(module = "字典管理", action = "删除字典项")
    @DeleteMapping("/data/{id}")
    public Result<Void> deleteData(@PathVariable Long id) {
        dictService.deleteData(id);
        return Result.ok();
    }
}
