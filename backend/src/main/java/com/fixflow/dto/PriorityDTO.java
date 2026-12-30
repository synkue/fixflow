package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;

public record PriorityDTO(@NotBlank(message = "请选择优先级") String priority) {
}
