package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record WorkOrderCreateDTO(Long customerId,
                                 String contactName,
                                 String contactPhone,
                                 Long deviceId,
                                 String serviceAddress,
                                 String faultCategory,
                                 @NotBlank(message = "故障描述不能为空") String faultDesc,
                                 String priority,
                                 String source,
                                 OffsetDateTime appointmentTime,
                                 BigDecimal estimatedAmount,
                                 Long technicianId) {
}
