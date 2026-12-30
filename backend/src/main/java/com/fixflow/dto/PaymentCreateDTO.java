package com.fixflow.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record PaymentCreateDTO(@NotNull(message = "工单不能为空") Long orderId,
                               Long quoteId,
                               @NotNull(message = "收款金额不能为空") @DecimalMin(value = "0.01", message = "收款金额必须大于 0") BigDecimal amount,
                               @NotBlank(message = "收款方式不能为空") String method,
                               @NotBlank(message = "幂等键不能为空") String idempotencyKey,
                               String remark) {
}
