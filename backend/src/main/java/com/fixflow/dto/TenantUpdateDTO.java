package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;

public record TenantUpdateDTO(@NotBlank(message = "企业名称不能为空") String name,
                              String logo,
                              String contactName,
                              String contactPhone,
                              String address,
                              String remark) {
}
