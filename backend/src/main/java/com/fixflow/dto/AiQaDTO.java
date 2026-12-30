package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;

public record AiQaDTO(@NotBlank(message = "请输入问题") String question) {
}
