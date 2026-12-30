package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;

public record WarehouseDTO(@NotBlank(message = "仓库名称不能为空") String name,
                           @NotBlank(message = "仓库编码不能为空") String code,
                           String address,
                           String contact) {
}
