package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;

public record SupplierDTO(@NotBlank(message = "供应商名称不能为空") String name,
                          String contact,
                          String phone,
                          String address) {
}
