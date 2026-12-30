package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

public record QuoteItemDTO(@NotBlank(message = "费用类型不能为空") String feeType,
                           @NotBlank(message = "费用名称不能为空") String name,
                           Long materialId,
                           BigDecimal quantity,
                           BigDecimal unitPrice,
                           String remark) {
}
