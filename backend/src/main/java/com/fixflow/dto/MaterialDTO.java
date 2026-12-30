package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record MaterialDTO(@NotBlank(message = "配件编号不能为空") String materialNo,
                          @NotBlank(message = "配件名称不能为空") String name,
                          Long categoryId,
                          String brand,
                          String model,
                          String spec,
                          String unit,
                          BigDecimal purchasePrice,
                          BigDecimal salePrice,
                          @NotNull(message = "安全库存不能为空") Integer safetyStock,
                          Long supplierId,
                          Integer status) {
}
