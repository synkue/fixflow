package com.fixflow.dto;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record TechnicianProfileDTO(@NotNull(message = "请选择用户") Long userId,
                                   String skills,
                                   String skillLevel,
                                   String serviceAreas,
                                   String currentStatus,
                                   Integer maxOrders,
                                   BigDecimal lat,
                                   BigDecimal lng) {
}
