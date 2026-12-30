package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;

public record AiRecommendDTO(String deviceType,
                             String deviceModel,
                             String faultCategory,
                             @NotBlank(message = "请填写故障描述") String faultDesc) {
}
