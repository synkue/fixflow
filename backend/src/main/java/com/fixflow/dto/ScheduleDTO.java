package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record ScheduleDTO(@NotNull(message = "请选择技术人员") Long technicianId,
                          @NotNull(message = "请选择排班日期") LocalDate workDate,
                          @NotBlank(message = "请选择班次") String shift,
                          String area,
                          String remark) {
}
