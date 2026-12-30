package com.fixflow.dto;

import jakarta.validation.constraints.NotNull;

public record MergeDTO(@NotNull(message = "源客户不能为空") Long sourceId,
                       @NotNull(message = "目标客户不能为空") Long targetId) {
}
