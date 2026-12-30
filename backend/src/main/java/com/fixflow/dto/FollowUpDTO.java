package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;

public record FollowUpDTO(Long orderId,
                          Long customerId,
                          String method,
                          @NotBlank(message = "回访内容不能为空") String content,
                          Integer satisfaction) {
}
