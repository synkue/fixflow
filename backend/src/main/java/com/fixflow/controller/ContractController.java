package com.fixflow.controller;

import com.fixflow.annotation.OperationLog;
import com.fixflow.common.PageResult;
import com.fixflow.common.Result;
import com.fixflow.dto.ContractDTO;
import com.fixflow.dto.MaintenancePlanDTO;
import com.fixflow.dto.ReasonDTO;
import com.fixflow.entity.CtrMaintenancePlan;
import com.fixflow.service.ContractService;
import com.fixflow.vo.WarrantyCheckVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/contracts")
@RequiredArgsConstructor
public class ContractController {
    private final ContractService contractService;

    @PreAuthorize("hasAuthority('ctr:contract:list')")
    @GetMapping
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long current,
                                                        @RequestParam(defaultValue = "10") long size,
                                                        @RequestParam(required = false) String keyword,
                                                        @RequestParam(required = false) String status,
                                                        @RequestParam(required = false) Long customerId) {
        return Result.ok(contractService.page(current, size, keyword, status, customerId));
    }

    @PreAuthorize("hasAuthority('ctr:contract:list')")
    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(contractService.detail(id));
    }

    @PreAuthorize("hasAuthority('ctr:contract:manage')")
    @OperationLog(module = "合同保修", action = "新增合同")
    @PostMapping
    public Result<Map<String, Object>> create(@Valid @RequestBody ContractDTO dto) {
        return Result.ok(Map.of("id", contractService.create(dto)));
    }

    @PreAuthorize("hasAuthority('ctr:contract:manage')")
    @OperationLog(module = "合同保修", action = "编辑合同")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody ContractDTO dto) {
        contractService.update(id, dto);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('ctr:contract:manage')")
    @OperationLog(module = "合同保修", action = "合同生效")
    @PostMapping("/{id}/activate")
    public Result<Void> activate(@PathVariable Long id) {
        contractService.activate(id);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('ctr:contract:manage')")
    @OperationLog(module = "合同保修", action = "终止合同")
    @PostMapping("/{id}/terminate")
    public Result<Void> terminate(@PathVariable Long id, @RequestBody(required = false) ReasonDTO dto) {
        contractService.terminate(id, dto == null ? null : dto.reason());
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('ctr:contract:manage')")
    @OperationLog(module = "合同保修", action = "删除合同")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        contractService.delete(id);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('ctr:contract:list')")
    @GetMapping("/{id}/plans")
    public Result<List<CtrMaintenancePlan>> plans(@PathVariable Long id) {
        return Result.ok(contractService.plans(id, null));
    }

    @PreAuthorize("hasAuthority('ctr:contract:list')")
    @GetMapping("/plans")
    public Result<List<CtrMaintenancePlan>> allPlans(@RequestParam(required = false) Long contractId,
                                                     @RequestParam(required = false) String status) {
        return Result.ok(contractService.plans(contractId, status));
    }

    @PreAuthorize("hasAuthority('ctr:plan:manage')")
    @OperationLog(module = "合同保修", action = "新增保养计划")
    @PostMapping("/plans")
    public Result<Map<String, Object>> createPlan(@Valid @RequestBody MaintenancePlanDTO dto) {
        return Result.ok(Map.of("id", contractService.createPlan(dto)));
    }

    @PreAuthorize("hasAuthority('ctr:plan:manage')")
    @OperationLog(module = "合同保修", action = "完成保养计划")
    @PostMapping("/plans/{id}/complete")
    public Result<Void> completePlan(@PathVariable Long id) {
        contractService.completePlan(id);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('ctr:plan:manage')")
    @OperationLog(module = "合同保修", action = "取消保养计划")
    @PostMapping("/plans/{id}/cancel")
    public Result<Void> cancelPlan(@PathVariable Long id) {
        contractService.cancelPlan(id);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('ctr:plan:manage')")
    @OperationLog(module = "合同保修", action = "保养计划生成工单")
    @PostMapping("/plans/{id}/generate-order")
    public Result<Map<String, Object>> generateOrder(@PathVariable Long id) {
        return Result.ok(Map.of("orderId", contractService.generateOrderForPlan(id)));
    }

    @PreAuthorize("hasAnyAuthority('ctr:contract:list','wko:order:list','fin:quote:list')")
    @GetMapping("/warranty-check")
    public Result<WarrantyCheckVO> warrantyCheck(@RequestParam Long deviceId,
                                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return Result.ok(contractService.warrantyCheck(deviceId, date));
    }
}
