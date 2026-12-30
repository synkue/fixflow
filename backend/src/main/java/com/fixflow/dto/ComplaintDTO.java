package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;

public record ComplaintDTO(Long orderId,
                           Long customerId,
                           @NotBlank(message = "投诉标题不能为空") String title,
                           @NotBlank(message = "投诉内容不能为空") String content) {
}
