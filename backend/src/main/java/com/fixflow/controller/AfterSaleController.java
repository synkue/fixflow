package com.fixflow.controller;

import com.fixflow.annotation.OperationLog;
import com.fixflow.common.PageResult;
import com.fixflow.common.Result;
import com.fixflow.dto.ComplaintDTO;
import com.fixflow.dto.ComplaintHandleDTO;
import com.fixflow.dto.FollowUpDTO;
import com.fixflow.dto.ReviewDTO;
import com.fixflow.entity.AftComplaint;
import com.fixflow.entity.AftFollowUp;
import com.fixflow.entity.AftReview;
import com.fixflow.service.AfterSaleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/after-sales")
@RequiredArgsConstructor
public class AfterSaleController {
    private final AfterSaleService afterSaleService;

    @PreAuthorize("hasAuthority('aft:review:list')")
    @GetMapping("/reviews")
    public Result<PageResult<Map<String, Object>>> reviews(@RequestParam(defaultValue = "1") long current,
                                                           @RequestParam(defaultValue = "10") long size,
                                                           @RequestParam(required = false) Long technicianId,
                                                           @RequestParam(required = false) Integer minRating,
                                                           @RequestParam(required = false) Long orderId) {
        return Result.ok(afterSaleService.reviews(current, size, technicianId, minRating, orderId));
    }

    @PreAuthorize("hasAuthority('aft:review:list')")
    @GetMapping("/reviews/stats")
    public Result<Map<String, Object>> reviewStats() {
        return Result.ok(afterSaleService.reviewStats());
    }

    @PreAuthorize("hasAuthority('aft:review:create')")
    @OperationLog(module = "售后评价", action = "提交评价")
    @PostMapping("/reviews")
    public Result<AftReview> createReview(@Valid @RequestBody ReviewDTO dto) {
        return Result.ok(afterSaleService.createReview(dto));
    }

    @PreAuthorize("hasAuthority('aft:review:list')")
    @GetMapping("/complaints")
    public Result<PageResult<AftComplaint>> complaints(@RequestParam(defaultValue = "1") long current,
                                                       @RequestParam(defaultValue = "10") long size,
                                                       @RequestParam(required = false) String status,
                                                       @RequestParam(required = false) String keyword) {
        return Result.ok(afterSaleService.complaints(current, size, status, keyword));
    }

    @PreAuthorize("hasAnyAuthority('aft:review:create','aft:complaint:manage')")
    @OperationLog(module = "售后评价", action = "登记投诉")
    @PostMapping("/complaints")
    public Result<AftComplaint> createComplaint(@Valid @RequestBody ComplaintDTO dto) {
        return Result.ok(afterSaleService.createComplaint(dto));
    }

    @PreAuthorize("hasAuthority('aft:complaint:manage')")
    @OperationLog(module = "售后评价", action = "处理投诉")
    @PostMapping("/complaints/{id}/handle")
    public Result<Void> handleComplaint(@PathVariable Long id, @Valid @RequestBody ComplaintHandleDTO dto) {
        afterSaleService.handleComplaint(id, dto);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('aft:review:list')")
    @GetMapping("/follow-ups")
    public Result<PageResult<AftFollowUp>> followUps(@RequestParam(defaultValue = "1") long current,
                                                     @RequestParam(defaultValue = "10") long size,
                                                     @RequestParam(required = false) Long orderId) {
        return Result.ok(afterSaleService.followUps(current, size, orderId));
    }

    @PreAuthorize("hasAuthority('aft:followup:create')")
    @OperationLog(module = "售后评价", action = "登记回访")
    @PostMapping("/follow-ups")
    public Result<AftFollowUp> createFollowUp(@Valid @RequestBody FollowUpDTO dto) {
        return Result.ok(afterSaleService.createFollowUp(dto));
    }
}
