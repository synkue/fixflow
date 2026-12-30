package com.fixflow.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record StockCheckDTO(@NotNull(message = "请选择配件") Long materialId,
                            @NotNull(message = "请选择仓库") Long warehouseId,
                            @NotNull(message = "请输入实盘数量") @Min(value = 0, message = "实盘数量不能为负") Integer actualQuantity,
                            String remark) {
}
