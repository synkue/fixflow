package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record MaintenancePlanDTO(@NotNull(message = "合同不能为空") Long contractId,
                                 Long deviceId,
                                 @NotBlank(message = "保养任务名称不能为空") String title,
                                 @NotNull(message = "计划日期不能为空") LocalDate planDate,
                                 String cycle,
                                 String remark) {
}
