package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;

public record CustomerDTO(@NotBlank(message = "客户名称不能为空") String name,
                          String type,
                          String contactName,
                          String phone,
                          String phoneAlt,
                          String address,
                          String tags,
                          String level,
                          String source,
                          String remark) {
}
