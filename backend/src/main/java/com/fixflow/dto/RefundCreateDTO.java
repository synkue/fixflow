package com.fixflow.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record RefundCreateDTO(@NotNull(message = "收款记录不能为空") Long paymentId,
                              @NotNull(message = "退款金额不能为空") @DecimalMin(value = "0.01", message = "退款金额必须大于 0") BigDecimal amount,
                              String reason,
                              @NotBlank(message = "幂等键不能为空") String idempotencyKey) {
}
