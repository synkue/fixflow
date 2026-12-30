package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;

public record FaultCaseDTO(Long articleId,
                           String deviceType,
                           String brand,
                           String model,
                           @NotBlank(message = "故障现象不能为空") String faultPhenomenon,
                           String diagnosis,
                           String solution,
                           String partsUsed,
                           Integer repairMinutes,
                           Long orderId) {
}
