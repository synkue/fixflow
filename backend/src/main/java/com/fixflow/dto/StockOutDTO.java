package com.fixflow.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record StockOutDTO(@NotNull(message = "请选择配件") Long materialId,
                          @NotNull(message = "请选择仓库") Long warehouseId,
                          @NotNull(message = "请输入数量") @Min(value = 1, message = "数量必须大于 0") Integer quantity,
                          Long orderId,
                          String refNo,
                          String remark) {
}
