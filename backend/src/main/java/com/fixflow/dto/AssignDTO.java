package com.fixflow.dto;

import jakarta.validation.constraints.NotNull;

public record AssignDTO(@NotNull(message = "请选择技术人员") Long technicianId,
                        String mode,
                        String reason) {
}
