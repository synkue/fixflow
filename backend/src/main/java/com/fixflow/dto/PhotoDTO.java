package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;

public record PhotoDTO(@NotBlank(message = "请指定照片阶段") String stage,
                       @NotBlank(message = "请提供照片地址") String url,
                       String fileName) {
}
