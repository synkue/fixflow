package com.fixflow.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record RenewDTO(@NotNull(message = "套餐不能为空") Long planId,
                       @NotNull(message = "订阅月数不能为空") @Min(value = 1, message = "订阅月数至少为 1") Integer periodMonths,
                       String idempotencyKey,
                       String remark) {
}
