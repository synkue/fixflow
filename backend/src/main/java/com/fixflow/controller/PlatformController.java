package com.fixflow.controller;

import com.fixflow.annotation.OperationLog;
import com.fixflow.common.PageResult;
import com.fixflow.common.Result;
import com.fixflow.dto.PlanDTO;
import com.fixflow.dto.ReasonDTO;
import com.fixflow.dto.RenewDTO;
import com.fixflow.dto.TenantCreateDTO;
import com.fixflow.entity.TntOrder;
import com.fixflow.entity.TntPlan;
import com.fixflow.service.PlatformService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/platform")
@RequiredArgsConstructor
public class PlatformController {
    private final PlatformService platformService;

    @PreAuthorize("hasAuthority('platform:tenant:manage')")
    @GetMapping("/tenants")
    public Result<PageResult<Map<String, Object>>> tenants(@RequestParam(defaultValue = "1") long current,
                                                           @RequestParam(defaultValue = "10") long size,
                                                           @RequestParam(required = false) String keyword,
                                                           @RequestParam(required = false) String status) {
        return Result.ok(platformService.tenants(current, size, keyword, status));
    }

    @PreAuthorize("hasAuthority('platform:tenant:manage')")
    @GetMapping("/tenants/{id}")
    public Result<Map<String, Object>> tenantDetail(@PathVariable Long id) {
        return Result.ok(platformService.tenantDetail(id));
    }

    @PreAuthorize("hasAuthority('platform:tenant:manage')")
    @OperationLog(module = "平台管理", action = "创建租户")
    @PostMapping("/tenants")
    public Result<Map<String, Object>> createTenant(@Valid @RequestBody TenantCreateDTO dto) {
        return Result.ok(Map.of("id", platformService.createTenant(dto)));
    }

    @PreAuthorize("hasAuthority('platform:tenant:manage')")
    @OperationLog(module = "平台管理", action = "审核通过租户")
    @PostMapping("/tenants/{id}/approve")
    public Result<Void> approve(@PathVariable Long id) {
        platformService.approveTenant(id);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('platform:tenant:manage')")
    @OperationLog(module = "平台管理", action = "驳回租户")
    @PostMapping("/tenants/{id}/reject")
    public Result<Void> reject(@PathVariable Long id) {
        platformService.rejectTenant(id);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('platform:tenant:manage')")
    @OperationLog(module = "平台管理", action = "变更租户状态")
    @PostMapping("/tenants/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        platformService.updateTenantStatus(id, body.get("status"));
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('platform:tenant:manage')")
    @OperationLog(module = "平台管理", action = "注销租户")
    @PostMapping("/tenants/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id, @Valid @RequestBody ReasonDTO dto) {
        platformService.cancelTenant(id, dto.reason());
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('platform:order:manage')")
    @OperationLog(module = "平台管理", action = "创建续费订单")
    @PostMapping("/tenants/{id}/renew")
    public Result<Map<String, Object>> renew(@PathVariable Long id, @Valid @RequestBody RenewDTO dto) {
        return Result.ok(Map.of("orderId", platformService.createRenewOrder(id, dto)));
    }

    @PreAuthorize("hasAuthority('platform:order:manage')")
    @GetMapping("/orders")
    public Result<PageResult<Map<String, Object>>> orders(@RequestParam(defaultValue = "1") long current,
                                                          @RequestParam(defaultValue = "10") long size,
                                                          @RequestParam(required = false) String status,
                                                          @RequestParam(required = false) Long tenantId,
                                                          @RequestParam(required = false) String keyword) {
        return Result.ok(platformService.orders(current, size, status, tenantId, keyword));
    }

    @PreAuthorize("hasAuthority('platform:order:manage')")
    @OperationLog(module = "平台管理", action = "确认订单收款")
    @PostMapping("/orders/{id}/pay")
    public Result<TntOrder> payOrder(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        String channel = body == null ? null : body.get("channel");
        return Result.ok(platformService.payOrder(id, channel));
    }

    @PreAuthorize("hasAuthority('platform:plan:manage')")
    @GetMapping("/plans")
    public Result<List<TntPlan>> plans() {
        return Result.ok(platformService.plans());
    }

    @PreAuthorize("hasAuthority('platform:plan:manage')")
    @OperationLog(module = "平台管理", action = "保存套餐")
    @PostMapping("/plans")
    public Result<Map<String, Object>> createPlan(@Valid @RequestBody PlanDTO dto) {
        return Result.ok(Map.of("id", platformService.savePlan(null, dto)));
    }

    @PreAuthorize("hasAuthority('platform:plan:manage')")
    @OperationLog(module = "平台管理", action = "编辑套餐")
    @PutMapping("/plans/{id}")
    public Result<Void> updatePlan(@PathVariable Long id, @Valid @RequestBody PlanDTO dto) {
        platformService.savePlan(id, dto);
        return Result.ok();
    }

    @PreAuthorize("hasAnyAuthority('platform:tenant:manage','platform:order:manage')")
    @GetMapping("/stats")
    public Result<Map<String, Object>> stats() {
        return Result.ok(platformService.stats());
    }
}
