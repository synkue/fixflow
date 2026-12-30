package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record TenantCreateDTO(@NotBlank(message = "企业名称不能为空") String name,
                              @NotBlank(message = "企业编码不能为空")
                              @Pattern(regexp = "^[a-z0-9-]{3,32}$", message = "企业编码须为 3-32 位小写字母、数字或短横线") String code,
                              String contactName,
                              String contactPhone,
                              String address,
                              Long planId,
                              Integer trialDays,
                              @NotBlank(message = "管理员用户名不能为空") String adminUsername,
                              String adminPassword,
                              String remark) {
}
