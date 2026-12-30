package com.fixflow.controller;

import com.fixflow.annotation.OperationLog;
import com.fixflow.common.PageResult;
import com.fixflow.common.Result;
import com.fixflow.dto.DeviceCategoryDTO;
import com.fixflow.dto.DeviceDTO;
import com.fixflow.entity.AstDeviceCategory;
import com.fixflow.service.DeviceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/devices")
@RequiredArgsConstructor
public class DeviceController {
    private final DeviceService deviceService;

    @PreAuthorize("hasAuthority('ast:device:list')")
    @GetMapping
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long current,
                                                        @RequestParam(defaultValue = "10") long size,
                                                        @RequestParam(required = false) String keyword,
                                                        @RequestParam(required = false) Long customerId,
                                                        @RequestParam(required = false) Long categoryId,
                                                        @RequestParam(required = false) String status) {
        return Result.ok(deviceService.page(current, size, keyword, customerId, categoryId, status));
    }

    @PreAuthorize("hasAuthority('ast:device:list')")
    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(deviceService.detail(id));
    }

    @PreAuthorize("hasAuthority('ast:device:create')")
    @OperationLog(module = "设备资产", action = "新增设备")
    @PostMapping
    public Result<Map<String, Object>> create(@Valid @RequestBody DeviceDTO dto) {
        return Result.ok(Map.of("id", deviceService.create(dto)));
    }

    @PreAuthorize("hasAuthority('ast:device:edit')")
    @OperationLog(module = "设备资产", action = "编辑设备")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody DeviceDTO dto) {
        deviceService.update(id, dto);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('ast:device:delete')")
    @OperationLog(module = "设备资产", action = "删除设备")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        deviceService.delete(id);
        return Result.ok();
    }

    @GetMapping("/categories")
    public Result<List<AstDeviceCategory>> categories() {
        return Result.ok(deviceService.categories());
    }

    @PreAuthorize("hasAuthority('ast:device:create') or hasAuthority('ast:device:edit')")
    @OperationLog(module = "设备资产", action = "新增设备分类")
    @PostMapping("/categories")
    public Result<Map<String, Object>> createCategory(@Valid @RequestBody DeviceCategoryDTO dto) {
        return Result.ok(Map.of("id", deviceService.createCategory(dto)));
    }

    @PreAuthorize("hasAuthority('ast:device:create') or hasAuthority('ast:device:edit')")
    @OperationLog(module = "设备资产", action = "编辑设备分类")
    @PutMapping("/categories/{id}")
    public Result<Void> updateCategory(@PathVariable Long id, @Valid @RequestBody DeviceCategoryDTO dto) {
        deviceService.updateCategory(id, dto);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('ast:device:delete')")
    @OperationLog(module = "设备资产", action = "删除设备分类")
    @DeleteMapping("/categories/{id}")
    public Result<Void> deleteCategory(@PathVariable Long id) {
        deviceService.deleteCategory(id);
        return Result.ok();
    }
}
