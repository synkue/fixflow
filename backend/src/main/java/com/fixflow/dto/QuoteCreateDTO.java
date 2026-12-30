package com.fixflow.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public record QuoteCreateDTO(@NotNull(message = "工单不能为空") Long orderId,
                             @NotEmpty(message = "报价项目不能为空") @Valid List<QuoteItemDTO> items,
                             BigDecimal discountAmount,
                             BigDecimal taxRate,
                             String remark) {
}
