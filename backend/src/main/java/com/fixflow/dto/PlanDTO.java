package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record PlanDTO(@NotBlank(message = "套餐编码不能为空") String code,
                      @NotBlank(message = "套餐名称不能为空") String name,
                      @NotNull(message = "价格不能为空") BigDecimal price,
                      String periodUnit,
                      Integer userLimit,
                      Integer storageLimitMb,
                      String features,
                      String description,
                      Integer status,
                      Integer sort) {
}
