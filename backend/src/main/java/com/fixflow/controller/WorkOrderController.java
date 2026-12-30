package com.fixflow.controller;

import com.fixflow.annotation.OperationLog;
import com.fixflow.common.PageResult;
import com.fixflow.common.Result;
import com.fixflow.dto.*;
import com.fixflow.entity.WkoOrder;
import com.fixflow.service.WorkOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/work-orders")
@RequiredArgsConstructor
public class WorkOrderController {
    private final WorkOrderService workOrderService;

    @PreAuthorize("hasAuthority('wko:order:list')")
    @GetMapping
    public Result<PageResult<Map<String, Object>>> page(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) Long technicianId,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime end,
            @RequestParam(required = false) Boolean mine) {
        return Result.ok(workOrderService.page(current, size, keyword, status, priority, technicianId, customerId, source, start, end, mine));
    }

    @PreAuthorize("hasAnyAuthority('wko:order:list','srv:record:list')")
    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(workOrderService.detail(id));
    }

    @PreAuthorize("hasAuthority('wko:order:create')")
    @OperationLog(module = "工单管理", action = "创建工单")
    @PostMapping
    public Result<Map<String, Object>> create(@Valid @RequestBody WorkOrderCreateDTO dto) {
        return Result.ok(Map.of("id", workOrderService.create(dto)));
    }

    @PreAuthorize("hasAuthority('wko:order:edit')")
    @OperationLog(module = "工单管理", action = "编辑工单")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody WorkOrderCreateDTO dto) {
        workOrderService.updateInfo(id, dto);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('wko:order:edit')")
    @OperationLog(module = "工单管理", action = "审核工单")
    @PostMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id) {
        workOrderService.audit(id);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('wko:order:assign')")
    @OperationLog(module = "工单管理", action = "派单")
    @PostMapping("/{id}/assign")
    public Result<Void> assign(@PathVariable Long id, @Valid @RequestBody AssignDTO dto) {
        workOrderService.assign(id, dto);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('wko:order:assign')")
    @OperationLog(module = "工单管理", action = "转派工单")
    @PostMapping("/{id}/reassign")
    public Result<Void> reassign(@PathVariable Long id, @Valid @RequestBody AssignDTO dto) {
        workOrderService.reassign(id, dto);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('wko:order:accept')")
    @OperationLog(module = "工单管理", action = "接单")
    @PostMapping("/{id}/accept")
    public Result<Void> accept(@PathVariable Long id) {
        workOrderService.accept(id);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('wko:order:reject')")
    @OperationLog(module = "工单管理", action = "拒单")
    @PostMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable Long id, @Valid @RequestBody ReasonDTO dto) {
        workOrderService.reject(id, dto);
        return Result.ok();
    }

    @PreAuthorize("hasAnyAuthority('wko:order:accept','srv:record:manage')")
    @OperationLog(module = "工单管理", action = "出发上门")
    @PostMapping("/{id}/depart")
    public Result<Void> depart(@PathVariable Long id) {
        workOrderService.depart(id);
        return Result.ok();
    }

    @PreAuthorize("hasAnyAuthority('wko:order:accept','srv:record:manage')")
    @OperationLog(module = "工单管理", action = "到达签到")
    @PostMapping("/{id}/arrive")
    public Result<Void> arrive(@PathVariable Long id) {
        workOrderService.arrive(id);
        return Result.ok();
    }

    @PreAuthorize("hasAnyAuthority('srv:record:manage','fin:quote:manage','wko:order:edit')")
    @OperationLog(module = "工单管理", action = "发起报价")
    @PostMapping("/{id}/request-quote")
    public Result<Void> requestQuote(@PathVariable Long id) {
        workOrderService.requestQuote(id);
        return Result.ok();
    }

    @PreAuthorize("hasAnyAuthority('srv:record:manage','wko:order:edit')")
    @OperationLog(module = "工单管理", action = "提交复核")
    @PostMapping("/{id}/submit-review")
    public Result<Void> submitReview(@PathVariable Long id) {
        workOrderService.submitReview(id);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('wko:order:edit')")
    @OperationLog(module = "工单管理", action = "复核通过")
    @PostMapping("/{id}/approve-review")
    public Result<Void> approveReview(@PathVariable Long id) {
        workOrderService.approveReview(id);
        return Result.ok();
    }

    @PreAuthorize("hasAnyAuthority('wko:order:edit','fin:payment:create')")
    @OperationLog(module = "工单管理", action = "完成工单")
    @PostMapping("/{id}/complete")
    public Result<Void> complete(@PathVariable Long id) {
        workOrderService.complete(id);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('wko:order:close')")
    @OperationLog(module = "工单管理", action = "关闭工单")
    @PostMapping("/{id}/close")
    public Result<Void> close(@PathVariable Long id) {
        workOrderService.close(id);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('wko:order:cancel')")
    @OperationLog(module = "工单管理", action = "撤销工单")
    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id, @Valid @RequestBody ReasonDTO dto) {
        workOrderService.cancel(id, dto);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('wko:order:reopen')")
    @OperationLog(module = "工单管理", action = "重开工单")
    @PostMapping("/{id}/reopen")
    public Result<Void> reopen(@PathVariable Long id, @Valid @RequestBody ReasonDTO dto) {
        workOrderService.reopen(id, dto);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('wko:order:edit')")
    @OperationLog(module = "工单管理", action = "调整优先级")
    @PostMapping("/{id}/priority")
    public Result<Void> priority(@PathVariable Long id, @Valid @RequestBody PriorityDTO dto) {
        workOrderService.updatePriority(id, dto);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('wko:order:list')")
    @GetMapping("/{id}/raw")
    public Result<WkoOrder> raw(@PathVariable Long id) {
        return Result.ok(workOrderService.requireVisible(id));
    }
}
