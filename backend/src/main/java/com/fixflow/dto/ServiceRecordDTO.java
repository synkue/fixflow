package com.fixflow.dto;

public record ServiceRecordDTO(Long orderId,
                               String faultDiagnosis,
                               String repairSteps,
                               String result) {
}
