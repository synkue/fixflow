package com.fixflow.controller;

import com.fixflow.annotation.OperationLog;
import com.fixflow.common.Result;
import com.fixflow.dto.PhotoDTO;
import com.fixflow.dto.ServiceRecordDTO;
import com.fixflow.dto.SignatureDTO;
import com.fixflow.entity.SrvRecord;
import com.fixflow.service.ServiceRecordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/service-records")
@RequiredArgsConstructor
public class ServiceRecordController {
    private final ServiceRecordService serviceRecordService;

    @PreAuthorize("hasAnyAuthority('srv:record:list','wko:order:list')")
    @GetMapping("/order/{orderId}")
    public Result<Map<String, Object>> getByOrder(@PathVariable Long orderId) {
        return Result.ok(serviceRecordService.getByOrder(orderId));
    }

    @PreAuthorize("hasAnyAuthority('srv:record:manage','wko:order:edit','wko:order:accept')")
    @OperationLog(module = "上门服务", action = "保存维修记录")
    @PutMapping("/order/{orderId}")
    public Result<SrvRecord> save(@PathVariable Long orderId, @Valid @RequestBody ServiceRecordDTO dto) {
        return Result.ok(serviceRecordService.saveRecord(orderId, dto));
    }

    @PreAuthorize("hasAnyAuthority('srv:record:manage','wko:order:edit','wko:order:accept')")
    @OperationLog(module = "上门服务", action = "上传维修照片")
    @PostMapping("/order/{orderId}/photos")
    public Result<Void> addPhoto(@PathVariable Long orderId, @Valid @RequestBody PhotoDTO dto) {
        serviceRecordService.addPhoto(orderId, dto);
        return Result.ok();
    }

    @PreAuthorize("hasAnyAuthority('srv:record:manage','wko:order:edit','wko:order:accept')")
    @OperationLog(module = "上门服务", action = "客户电子签名")
    @PostMapping("/order/{orderId}/signature")
    public Result<Void> sign(@PathVariable Long orderId, @Valid @RequestBody SignatureDTO dto) {
        serviceRecordService.saveSignature(orderId, dto);
        return Result.ok();
    }

    @PreAuthorize("hasAnyAuthority('srv:record:manage','wko:order:edit','wko:order:accept')")
    @OperationLog(module = "上门服务", action = "完成服务")
    @PostMapping("/order/{orderId}/finish")
    public Result<Void> finish(@PathVariable Long orderId) {
        serviceRecordService.finishService(orderId);
        return Result.ok();
    }
}
