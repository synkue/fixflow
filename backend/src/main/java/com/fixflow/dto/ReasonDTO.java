package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;

public record ReasonDTO(@NotBlank(message = "请填写原因说明") String reason) {
}
