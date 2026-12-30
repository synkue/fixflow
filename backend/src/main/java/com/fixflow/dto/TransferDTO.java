package com.fixflow.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record TransferDTO(@NotNull(message = "请选择配件") Long materialId,
                          @NotNull(message = "请选择调出仓库") Long fromWarehouseId,
                          @NotNull(message = "请选择调入仓库") Long toWarehouseId,
                          @NotNull(message = "请输入数量") @Min(value = 1, message = "数量必须大于 0") Integer quantity,
                          String remark) {
}
