package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;

public record ComplaintHandleDTO(@NotBlank(message = "处理状态不能为空") String status,
                                 @NotBlank(message = "处理结果不能为空") String handleResult) {
}
