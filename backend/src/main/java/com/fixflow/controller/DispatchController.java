package com.fixflow.controller;

import com.fixflow.annotation.OperationLog;
import com.fixflow.common.Result;
import com.fixflow.dto.ScheduleDTO;
import com.fixflow.dto.TechnicianProfileDTO;
import com.fixflow.service.DispatchService;
import com.fixflow.vo.DispatchRecommendVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dispatch")
@RequiredArgsConstructor
public class DispatchController {
    private final DispatchService dispatchService;

    @PreAuthorize("hasAnyAuthority('dsp:dispatch:view','dsp:profile:manage')")
    @GetMapping("/profiles")
    public Result<List<Map<String, Object>>> profiles() {
        return Result.ok(dispatchService.profiles());
    }

    @PreAuthorize("hasAuthority('dsp:profile:manage')")
    @OperationLog(module = "派单调度", action = "保存技师档案")
    @PostMapping("/profiles")
    public Result<Map<String, Object>> saveProfile(@Valid @RequestBody TechnicianProfileDTO dto) {
        return Result.ok(Map.of("id", dispatchService.saveProfile(dto)));
    }

    @PreAuthorize("hasAnyAuthority('dsp:schedule:manage','dsp:dispatch:view')")
    @GetMapping("/schedules")
    public Result<List<Map<String, Object>>> schedules(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return Result.ok(dispatchService.schedules(start, end));
    }

    @PreAuthorize("hasAuthority('dsp:schedule:manage')")
    @OperationLog(module = "派单调度", action = "保存排班")
    @PostMapping("/schedules")
    public Result<Map<String, Object>> saveSchedule(@Valid @RequestBody ScheduleDTO dto) {
        return Result.ok(Map.of("id", dispatchService.saveSchedule(dto)));
    }

    @PreAuthorize("hasAuthority('dsp:schedule:manage')")
    @OperationLog(module = "派单调度", action = "删除排班")
    @DeleteMapping("/schedules/{id}")
    public Result<Void> deleteSchedule(@PathVariable Long id) {
        dispatchService.deleteSchedule(id);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('dsp:dispatch:view')")
    @GetMapping("/recommend/{orderId}")
    public Result<List<DispatchRecommendVO>> recommend(@PathVariable Long orderId) {
        return Result.ok(dispatchService.recommend(orderId));
    }
}
