package com.fixflow.controller;

import com.fixflow.annotation.OperationLog;
import com.fixflow.common.PageResult;
import com.fixflow.common.Result;
import com.fixflow.dto.*;
import com.fixflow.entity.FinPayment;
import com.fixflow.entity.FinQuote;
import com.fixflow.entity.FinRefund;
import com.fixflow.service.FinanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/finance")
@RequiredArgsConstructor
public class FinanceController {
    private final FinanceService financeService;

    @PreAuthorize("hasAuthority('fin:quote:list')")
    @GetMapping("/quotes")
    public Result<PageResult<Map<String, Object>>> quotes(@RequestParam(defaultValue = "1") long current,
                                                          @RequestParam(defaultValue = "10") long size,
                                                          @RequestParam(required = false) String status,
                                                          @RequestParam(required = false) Long orderId,
                                                          @RequestParam(required = false) String keyword) {
        return Result.ok(financeService.quotes(current, size, status, orderId, keyword));
    }

    @PreAuthorize("hasAuthority('fin:quote:list')")
    @GetMapping("/quotes/{id}")
    public Result<Map<String, Object>> quoteDetail(@PathVariable Long id) {
        return Result.ok(financeService.quoteDetail(id));
    }

    @PreAuthorize("hasAuthority('fin:quote:manage')")
    @OperationLog(module = "财务结算", action = "创建报价单")
    @PostMapping("/quotes")
    public Result<FinQuote> createQuote(@Valid @RequestBody QuoteCreateDTO dto) {
        return Result.ok(financeService.createQuote(dto));
    }

    @PreAuthorize("hasAuthority('fin:quote:manage')")
    @OperationLog(module = "财务结算", action = "提交报价审批")
    @PostMapping("/quotes/{id}/submit")
    public Result<Void> submitQuote(@PathVariable Long id) {
        financeService.submitQuote(id);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('fin:quote:approve')")
    @OperationLog(module = "财务结算", action = "审批报价单")
    @PostMapping("/quotes/{id}/approve")
    public Result<Void> approveQuote(@PathVariable Long id) {
        financeService.approveQuote(id);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('fin:quote:manage')")
    @OperationLog(module = "财务结算", action = "发送报价单")
    @PostMapping("/quotes/{id}/send")
    public Result<Void> sendQuote(@PathVariable Long id) {
        financeService.sendQuote(id);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('fin:quote:confirm')")
    @OperationLog(module = "财务结算", action = "确认报价单")
    @PostMapping("/quotes/{id}/confirm")
    public Result<Void> confirmQuote(@PathVariable Long id) {
        financeService.confirmQuote(id);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('fin:quote:confirm')")
    @OperationLog(module = "财务结算", action = "拒绝报价单")
    @PostMapping("/quotes/{id}/reject")
    public Result<Void> rejectQuote(@PathVariable Long id, @RequestBody(required = false) ReasonDTO dto) {
        financeService.rejectQuote(id, dto == null ? null : dto.reason());
        return Result.ok();
    }

    @PreAuthorize("hasAnyAuthority('fin:quote:list','wko:order:list')")
    @GetMapping("/orders/{orderId}")
    public Result<Map<String, Object>> orderFinance(@PathVariable Long orderId) {
        return Result.ok(financeService.orderFinance(orderId));
    }

    @PreAuthorize("hasAuthority('fin:quote:list')")
    @GetMapping("/payments")
    public Result<PageResult<FinPayment>> payments(@RequestParam(defaultValue = "1") long current,
                                                   @RequestParam(defaultValue = "10") long size,
                                                   @RequestParam(required = false) Long orderId,
                                                   @RequestParam(required = false) String method) {
        return Result.ok(financeService.payments(current, size, orderId, method));
    }

    @PreAuthorize("hasAuthority('fin:payment:create')")
    @OperationLog(module = "财务结算", action = "登记收款")
    @PostMapping("/payments")
    public Result<FinPayment> createPayment(@Valid @RequestBody PaymentCreateDTO dto) {
        return Result.ok(financeService.createPayment(dto));
    }

    @PreAuthorize("hasAuthority('fin:quote:list')")
    @GetMapping("/refunds")
    public Result<PageResult<FinRefund>> refunds(@RequestParam(defaultValue = "1") long current,
                                                 @RequestParam(defaultValue = "10") long size,
                                                 @RequestParam(required = false) Long orderId) {
        return Result.ok(financeService.refunds(current, size, orderId));
    }

    @PreAuthorize("hasAuthority('fin:refund:create')")
    @OperationLog(module = "财务结算", action = "登记退款")
    @PostMapping("/refunds")
    public Result<FinRefund> createRefund(@Valid @RequestBody RefundCreateDTO dto) {
        return Result.ok(financeService.createRefund(dto));
    }

    @PreAuthorize("hasAuthority('fin:quote:list')")
    @GetMapping("/reconciliation")
    public Result<List<Map<String, Object>>> reconciliation(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime end) {
        return Result.ok(financeService.reconciliation(start, end));
    }

    @GetMapping("/payment-channels")
    public Result<List<Map<String, Object>>> paymentChannels() {
        return Result.ok(financeService.paymentChannels());
    }
}
